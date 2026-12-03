package br.com.estoke.estoke_api;

import br.com.estoke.estoke_api.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
		"spring.datasource.url=jdbc:sqlite:file:estoke-auth-test?mode=memory&cache=shared",
		"spring.datasource.hikari.maximum-pool-size=3",
		"spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class EstokeApiApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UsuarioRepository usuarios;

	@Test
	void loginSessionAndLogoutFlow() throws Exception {
		String login = "test-" + UUID.randomUUID();
		String senha = "senha-segura";
		String usuarioBody = """
				{"nome":"Teste","login":"%s","senha":"%s"}
				""".formatted(login, senha);

		mockMvc.perform(post("/usuarios")
						.contentType(MediaType.APPLICATION_JSON)
						.content(usuarioBody))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.papel").value("ADMIN"))
				.andExpect(jsonPath("$.senha").doesNotExist());

		mockMvc.perform(post("/usuarios")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"Outro","login":"outro-%s","senha":"senha"}
								""".formatted(login)))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/auth/session"))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/clientes"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(post("/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"login":"%s","senha":"errada"}
								""".formatted(login)))
				.andExpect(status().isUnauthorized());

		String loginResponse = mockMvc.perform(post("/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"login":"%s","senha":"%s"}
								""".formatted(login, senha)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tokenType").value("Bearer"))
				.andReturn()
				.getResponse()
				.getContentAsString();
		String token = com.jayway.jsonpath.JsonPath.read(loginResponse, "$.accessToken");

		mockMvc.perform(get("/auth/session")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.valida").value(true))
				.andExpect(jsonPath("$.login").value(login))
				.andExpect(jsonPath("$.nome").value("Teste"));

		var usuario = usuarios.findByLogin(login).orElseThrow();
		usuario.setNome("Nome atualizado");
		usuarios.saveAndFlush(usuario);
		mockMvc.perform(get("/auth/session").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value("Nome atualizado"));
		usuario.setNome(null);
		usuarios.saveAndFlush(usuario);
		mockMvc.perform(get("/auth/session").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value(login));

		mockMvc.perform(get("/usuarios")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(content().string(not(containsString("senha"))));

		mockMvc.perform(get("/tipos-tecido")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(content().json("""
						["Alfaiataria","Crepe","Gorgurão","Linho","Lycra","Malha","Outros","Tecnológico"]
						""", true));

		mockMvc.perform(get("/generos")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(content().json("""
						["Masculino","Feminino"]
						""", true));

		mockMvc.perform(get("/fabricantes"))
				.andExpect(status().isUnauthorized());

		String fabricanteNome = "Fabricante " + UUID.randomUUID();
		String fabricanteBody = """
				{
				  "nome":"%s",
				  "cnpj":"12345678000199",
				  "estado":"SP",
				  "cidade":"São Paulo",
				  "telefone":"1133334444"
				}
				""".formatted(fabricanteNome);
		String fabricanteResponse = mockMvc.perform(post("/fabricantes")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(fabricanteBody))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.nome").value(equalTo(fabricanteNome)))
				.andReturn()
				.getResponse()
				.getContentAsString();
		String fabricanteId = com.jayway.jsonpath.JsonPath.read(
				fabricanteResponse, "$.id").toString();

		mockMvc.perform(post("/fabricantes")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(fabricanteBody.replace("\"nome\":\"" + fabricanteNome + "\"",
								"\"nome\":\"  " + fabricanteNome + "  \"")))
				.andExpect(status().isBadRequest());

		mockMvc.perform(post("/fabricantes")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":" "}
								"""))
				.andExpect(status().isBadRequest());

		mockMvc.perform(get("/fabricantes")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].nome").value(equalTo(fabricanteNome)));

		mockMvc.perform(get("/produtos"))
				.andExpect(status().isUnauthorized());

		String produtoBody = """
				{
				  "nome":"Tecido Teste",
				  "cor":"Azul",
				  "tamanho":"M",
				  "genero":"Feminino",
				  "tipoTecido":"Linho",
				  "fabricanteId":%s,
				  "peso":0.500,
				  "gramatura":180,
				  "detalhes":"Produto para teste",
				  "valorCompra":25.50,
				  "valorVenda":49.90,
				  "valorPromocional":44.90,
				  "quantidadeEstoque":12,
				  "ativo":true
				}
				""".formatted(fabricanteId);
		String produtoResponse = mockMvc.perform(post("/produtos")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(produtoBody))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.ativo").value(true))
				.andExpect(jsonPath("$.fabricanteNome").value(fabricanteNome))
				.andExpect(jsonPath("$.genero").value("Feminino"))
				.andExpect(jsonPath("$.tipoTecido").value("Linho"))
				.andExpect(jsonPath("$.codigoBarras").value(matchesPattern("20\\d{11}")))
				.andExpect(jsonPath("$.qrCode").value(matchesPattern(
						"tecido-teste-azul-m-180-linho-0p5-49p9-\\d{8}-\\d+")))
				.andReturn()
				.getResponse()
				.getContentAsString();
		int produtoId = com.jayway.jsonpath.JsonPath.read(produtoResponse, "$.id");
		String codigoBarras = com.jayway.jsonpath.JsonPath.read(produtoResponse, "$.codigoBarras");
		String qrCode = com.jayway.jsonpath.JsonPath.read(produtoResponse, "$.qrCode");
		assertTrue(ean13Valido(codigoBarras));

		mockMvc.perform(get("/produtos")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].nome").value("Tecido Teste"));

		mockMvc.perform(get("/produtos/{id}", produtoId)
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.codigoBarras").value(codigoBarras))
				.andExpect(jsonPath("$.qrCode").value(qrCode));

		mockMvc.perform(put("/produtos/{id}", produtoId)
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(produtoBody.replace("Tecido Teste", "Tecido Atualizado")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value("Tecido Atualizado"))
				.andExpect(jsonPath("$.codigoBarras").value(codigoBarras))
				.andExpect(jsonPath("$.qrCode").value(qrCode))
				.andExpect(jsonPath("$.ativo").value(true));

		mockMvc.perform(delete("/produtos/{id}", produtoId)
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/produtos/{id}", produtoId)
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.ativo").value(false));

		String fabricanteAtualizado = fabricanteNome + " Atualizado";
		mockMvc.perform(put("/fabricantes/{id}", fabricanteId)
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(fabricanteBody.replace(fabricanteNome, fabricanteAtualizado)
								.replace("\"SP\"", "\"RJ\"")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value(fabricanteAtualizado))
				.andExpect(jsonPath("$.estado").value("RJ"));

		mockMvc.perform(put("/fabricantes/{id}", 999999)
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(fabricanteBody))
				.andExpect(status().isNotFound());

		mockMvc.perform(put("/fabricantes/{id}", fabricanteId)
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(fabricanteBody.replace(fabricanteNome, " ")))
				.andExpect(status().isBadRequest());

		mockMvc.perform(delete("/fabricantes/{id}", fabricanteId)
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isNoContent());
		mockMvc.perform(get("/fabricantes")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].ativo").value(false));

		String cpf = Long.toString(
				java.util.concurrent.ThreadLocalRandom.current().nextLong(10_000_000_000L, 99_999_999_999L));
		String clienteBody = """
				{
				  "nome":"Cliente Teste",
				  "cpf":"%s",
				  "dataNascimento":"1990-05-10",
				  "enderecoResidencial":"Rua A, 123",
				  "enderecoTrabalho":"Rua B, 456",
				  "telefone":"11999999999",
				  "email":" maria@example.com "
				}
				""".formatted(cpf);
		String cpfSemEmail = cpf.substring(0, 10) + (cpf.endsWith("0") ? "1" : "0");
		mockMvc.perform(post("/clientes")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(clienteBody.replace(cpf, cpfSemEmail)
								.replace(",\n  \"email\":\" maria@example.com \"", "")))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.email").doesNotExist());
		mockMvc.perform(post("/clientes")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(clienteBody.replace(" maria@example.com ", "invalido")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem").value("Informe um e-mail válido."));
		String clienteResponse = mockMvc.perform(post("/clientes")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(clienteBody))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.ativo").value(true))
				.andExpect(jsonPath("$.email").value("maria@example.com"))
				.andExpect(jsonPath("$.dataCadastro").exists())
				.andReturn()
				.getResponse()
				.getContentAsString();
		int clienteId = com.jayway.jsonpath.JsonPath.read(clienteResponse, "$.id");

		mockMvc.perform(get("/clientes/{id}", clienteId)
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.cpf").value(cpf))
				.andExpect(jsonPath("$.email").value("maria@example.com"));

		mockMvc.perform(put("/clientes/{id}", clienteId)
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(clienteBody.replace("Cliente Teste", "Cliente Atualizado")
								.replace(" maria@example.com ", "novo@example.com")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value("Cliente Atualizado"))
				.andExpect(jsonPath("$.email").value("novo@example.com"))
				.andExpect(jsonPath("$.ativo").value(true));

		mockMvc.perform(get("/clientes").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("novo@example.com")));
		mockMvc.perform(put("/clientes/{id}", clienteId)
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(clienteBody.replace(" maria@example.com ", " ")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").doesNotExist());
		mockMvc.perform(get("/clientes/{id}", clienteId)
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").doesNotExist());

		mockMvc.perform(delete("/clientes/{id}", clienteId)
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/clientes/{id}", clienteId)
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.ativo").value(false));

		mockMvc.perform(post("/auth/logout")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.sucesso").value(true));

		mockMvc.perform(get("/auth/session")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isUnauthorized());
	}

	private boolean ean13Valido(String codigo) {
		if (codigo == null || !codigo.matches("\\d{13}")) {
			return false;
		}
		int soma = 0;
		for (int i = 0; i < 13; i++) {
			int digito = Character.digit(codigo.charAt(i), 10);
			soma += digito * (i % 2 == 0 ? 1 : 3);
		}
		return soma % 10 == 0;
	}
}
