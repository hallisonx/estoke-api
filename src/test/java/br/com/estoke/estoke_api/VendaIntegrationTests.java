package br.com.estoke.estoke_api;

import br.com.estoke.estoke_api.entity.ClienteEntity;
import br.com.estoke.estoke_api.entity.ProdutoEntity;
import br.com.estoke.estoke_api.repository.ClienteRepository;
import br.com.estoke.estoke_api.repository.ProdutoRepository;
import br.com.estoke.estoke_api.repository.UsuarioRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "spring.datasource.url=jdbc:sqlite:file:estoke-vendas-test?mode=memory&cache=shared",
        "spring.datasource.hikari.maximum-pool-size=3",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class VendaIntegrationTests {
    @Autowired private MockMvc mvc;
    @Autowired private ClienteRepository clientes;
    @Autowired private ProdutoRepository produtos;
    @Autowired private UsuarioRepository usuarios;

    @Test
    void vendaParcialPreservaHistoricoEMovimentaEstoque() throws Exception {
        mvc.perform(get("/vendas")).andExpect(status().isUnauthorized());
        mvc.perform(options("/vendas/1/finalizar")
                        .header("Origin", "http://localhost:4200")
                        .header("Access-Control-Request-Method", "PATCH"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Methods", containsString("PATCH")));
        String token = autenticar();
        ClienteEntity cliente = cliente();
        ProdutoEntity produto = produto("Camisa", "10.10", 5);
        String corpo = """
                {"clienteId":%d,"dataVenda":"2026-11-27","desconto":1.00,
                 "itens":[{"produtoId":%d,"quantidade":2,"desconto":0.20}],
                 "pagamentos":[{"formaPagamento":"PIX","valor":5.00,"status":"PAGO"}]}
                """.formatted(cliente.getId(), produto.getId());
        String criado = mvc.perform(post("/vendas").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.valorBruto").value(20.20))
                .andExpect(jsonPath("$.valorTotal").value(19.00))
                .andExpect(jsonPath("$.status").value("RASCUNHO"))
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(criado, "$.id");
        produto.setValorVenda(new BigDecimal("99.00"));
        produtos.saveAndFlush(produto);
        mvc.perform(put("/vendas/{id}", id).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens[0].valorUnitario").value(10.10));
        mvc.perform(get("/vendas/{id}", id).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens[0].valorUnitario").value(10.10))
                .andExpect(jsonPath("$.pagamentos[0].valor").value(5));
        mvc.perform(patch("/vendas/{id}/finalizar", id).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FINALIZADA"))
                .andExpect(jsonPath("$.itens[0].valorUnitario").value(10.10))
                .andExpect(jsonPath("$.historico.length()").value(2));
        assertEquals(3, produtos.findById(produto.getId()).orElseThrow().getQuantidadeEstoque());
        mvc.perform(put("/vendas/{id}", id).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isBadRequest());
        String comPagamento = mvc.perform(post("/vendas/{id}/pagamentos", id).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"formaPagamento\":\"DINHEIRO\",\"valor\":14,\"status\":\"PENDENTE\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.pagamentos.length()").value(2))
                .andReturn().getResponse().getContentAsString();
        int pagamentoId = JsonPath.read(comPagamento, "$.pagamentos[1].id");
        mvc.perform(patch("/vendas/{id}/pagamentos/{pagamentoId}/confirmar", id, pagamentoId)
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pagamentos[1].status").value("PAGO"));
        mvc.perform(post("/vendas/{id}/pagamentos", id).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"formaPagamento\":\"PIX\",\"valor\":0.01,\"status\":\"PAGO\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/vendas").header("Authorization", token)
                        .param("cliente", "Ana").param("inicio", "2026-11-27").param("fim", "2026-11-27"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(id));
        mvc.perform(patch("/vendas/{id}/cancelar", id).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADA"))
                .andExpect(jsonPath("$.pagamentos.length()").value(2))
                .andExpect(jsonPath("$.historico.length()").value(3));
        assertEquals(5, produtos.findById(produto.getId()).orElseThrow().getQuantidadeEstoque());
        mvc.perform(patch("/vendas/{id}/cancelar", id).header("Authorization", token))
                .andExpect(status().isBadRequest());
        assertEquals(5, produtos.findById(produto.getId()).orElseThrow().getQuantidadeEstoque());
    }

    @Test
    void validaDadosEReverteBaixaQuandoEstoqueInsuficiente() throws Exception {
        String token = autenticar();
        ClienteEntity cliente = cliente();
        ProdutoEntity primeiro = produto("Um", "5.00", 3);
        ProdutoEntity segundo = produto("Dois", "7.00", 0);
        String corpo = """
                {"clienteId":%d,"desconto":0,
                 "itens":[{"produtoId":%d,"quantidade":1,"desconto":0},
                          {"produtoId":%d,"quantidade":1,"desconto":0}],"pagamentos":[]}
                """.formatted(cliente.getId(), primeiro.getId(), segundo.getId());
        String resposta = mvc.perform(post("/vendas").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(resposta, "$.id");
        mvc.perform(patch("/vendas/{id}/finalizar", id).header("Authorization", token))
                .andExpect(status().isBadRequest());
        assertEquals(3, produtos.findById(primeiro.getId()).orElseThrow().getQuantidadeEstoque());
        mvc.perform(get("/vendas/{id}", id).header("Authorization", token))
                .andExpect(jsonPath("$.status").value("RASCUNHO"));
        mvc.perform(post("/vendas").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"itens\":[]}"))
                .andExpect(status().isBadRequest());
        String descontoExcessivo = """
                {"clienteId":%d,"desconto":0,"itens":[{"produtoId":%d,"quantidade":1,"desconto":6}]}
                """.formatted(cliente.getId(), primeiro.getId());
        mvc.perform(post("/vendas").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(descontoExcessivo))
                .andExpect(status().isBadRequest());
        String quantidadeInvalida = """
                {"clienteId":%d,"desconto":0,"itens":[{"produtoId":%d,"quantidade":0,"desconto":0}]}
                """.formatted(cliente.getId(), primeiro.getId());
        mvc.perform(post("/vendas").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(quantidadeInvalida))
                .andExpect(status().isBadRequest());
    }

    private static final String CREDENCIAIS =
            "{\"nome\":\"Vendas\",\"login\":\"venda-" + UUID.randomUUID() + "\",\"senha\":\"senha-segura\"}";

    private String autenticar() throws Exception {
        String credenciais = CREDENCIAIS;
        // Somente o primeiro usuário pode ser criado sem autenticação.
        if (usuarios.count() == 0) {
            mvc.perform(post("/usuarios").contentType(MediaType.APPLICATION_JSON).content(credenciais))
                    .andExpect(status().isCreated());
        }
        String resposta = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(credenciais))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.<String>read(resposta, "$.accessToken");
    }

    @Test
    void contasAReceberListaApenasVendasFinalizadasComSaldo() throws Exception {
        mvc.perform(get("/contas-a-receber")).andExpect(status().isUnauthorized());
        String token = autenticar();
        ClienteEntity cliente = cliente();
        ProdutoEntity produto = produto("Calca", "100.00", 20);
        int parcial = venda(token, cliente, produto, 4, 200, true);
        int quitada = venda(token, cliente, produto, 1, 100, true);
        int rascunho = venda(token, cliente, produto, 1, 0, false);
        String json = mvc.perform(get("/contas-a-receber").header("Authorization", token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        java.util.List<Integer> ids = JsonPath.read(json, "$[*].vendaId");
        org.junit.jupiter.api.Assertions.assertTrue(ids.contains(parcial));
        org.junit.jupiter.api.Assertions.assertFalse(ids.contains(quitada));
        org.junit.jupiter.api.Assertions.assertFalse(ids.contains(rascunho));
        mvc.perform(get("/contas-a-receber").header("Authorization", token))
                .andExpect(jsonPath("$[?(@.vendaId==" + parcial + ")].valorTotal").value(400))
                .andExpect(jsonPath("$[?(@.vendaId==" + parcial + ")].valorPago").value(200))
                .andExpect(jsonPath("$[?(@.vendaId==" + parcial + ")].valorPendente").value(200));
    }

    private int venda(String token, ClienteEntity cliente, ProdutoEntity produto, int qtd,
                      int pago, boolean finalizar) throws Exception {
        String pagamentos = pago > 0
                ? "[{\"formaPagamento\":\"PIX\",\"valor\":" + pago + ",\"status\":\"PAGO\"}]" : "[]";
        String corpo = "{\"clienteId\":" + cliente.getId() + ",\"dataVenda\":\"2026-11-27\",\"desconto\":0,"
                + "\"itens\":[{\"produtoId\":" + produto.getId() + ",\"quantidade\":" + qtd
                + ",\"desconto\":0}],\"pagamentos\":" + pagamentos + "}";
        String criado = mvc.perform(post("/vendas").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(criado, "$.id");
        if (finalizar) {
            mvc.perform(patch("/vendas/{id}/finalizar", id).header("Authorization", token))
                    .andExpect(status().isOk());
        }
        return id;
    }

    private ClienteEntity cliente() {
        ClienteEntity cliente = new ClienteEntity();
        cliente.setNome("Ana");
        cliente.setCpf(String.format("%011d", Math.abs(UUID.randomUUID().getLeastSignificantBits() % 100_000_000_000L)));
        return clientes.saveAndFlush(cliente);
    }

    private ProdutoEntity produto(String nome, String preco, int estoque) {
        ProdutoEntity produto = new ProdutoEntity();
        produto.setNome(nome);
        produto.setValorVenda(new BigDecimal(preco));
        produto.setQuantidadeEstoque(estoque);
        return produtos.saveAndFlush(produto);
    }
}
