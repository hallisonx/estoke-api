package br.com.estoke.estoke_api;

import br.com.estoke.estoke_api.entity.ConfiguracaoEntity;
import br.com.estoke.estoke_api.repository.ConfiguracaoRepository;
import br.com.estoke.estoke_api.repository.UsuarioRepository;
import com.jayway.jsonpath.JsonPath;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.Properties;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "spring.datasource.url=jdbc:sqlite:file:estoke-email-aniversario-test?mode=memory&cache=shared",
        "spring.datasource.hikari.maximum-pool-size=3",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.mail.username=loja@gmail.com",
        "app.mail.reply-to=respostas@example.com"
})
@AutoConfigureMockMvc
class EmailAniversarioIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JavaMailSender mailSender;

    @Autowired
    private ConfiguracaoRepository configuracoes;

    @BeforeEach
    void prepararEmail() {
        when(mailSender.createMimeMessage()).thenAnswer(
                invocation -> new MimeMessage(Session.getInstance(new Properties())));
    }

    @Test
    void enviaEmailSomenteParaAniversarianteComEmail() throws Exception {
        ConfiguracaoEntity nome = new ConfiguracaoEntity();
        nome.setChave("nome_empresa");
        nome.setValor("IZA SCRUBS");
        configuracoes.saveAndFlush(nome);
        String token = token();
        LocalDate hoje = LocalDate.now();
        int comEmail = criarCliente(token, hoje.minusYears(30), "cliente@example.com");
        int semEmail = criarCliente(token, hoje.minusYears(20), null);
        int outroDia = criarCliente(token, hoje.minusYears(25).plusDays(1), "outro@example.com");

        mockMvc.perform(post("/clientes/" + comEmail + "/email-aniversario").header("Authorization", token))
                .andExpect(status().isNoContent());
        ArgumentCaptor<MimeMessage> mensagem = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(mensagem.capture());
        MimeMessage enviada = mensagem.getValue();
        assertEquals("cliente@example.com", ((InternetAddress) enviada.getAllRecipients()[0]).getAddress());
        InternetAddress de = (InternetAddress) enviada.getFrom()[0];
        assertEquals("loja@gmail.com", de.getAddress());
        assertEquals("IZA SCRUBS", de.getPersonal());
        assertEquals("respostas@example.com", ((InternetAddress) enviada.getReplyTo()[0]).getAddress());
        assertEquals("Olá, Cliente! Hoje é seu aniversário e por isso você acabou de ganhar 15% de desconto na sua próxima compra",
                enviada.getContent());

        mockMvc.perform(post("/clientes/" + semEmail + "/email-aniversario").header("Authorization", token))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/clientes/" + outroDia + "/email-aniversario").header("Authorization", token))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/clientes/999999/email-aniversario").header("Authorization", token))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/clientes/" + comEmail + "/email-aniversario"))
                .andExpect(status().isUnauthorized());
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    void informaFalhaDoProvedorDeEmail() throws Exception {
        String token = token();
        int id = criarCliente(token, LocalDate.now().minusYears(40), "falha@example.com");
        doThrow(new MailSendException("smtp indisponível")).when(mailSender).send(any(MimeMessage.class));

        mockMvc.perform(post("/clientes/" + id + "/email-aniversario").header("Authorization", token))
                .andExpect(status().isBadGateway());
    }

    private static final String USUARIO = """
            {"nome":"Email","login":"email-%s","senha":"senha-segura"}
            """.formatted(UUID.randomUUID());

    @Autowired
    private UsuarioRepository usuarios;

    private String token() throws Exception {
        // Somente o primeiro usuário pode ser criado sem autenticação.
        if (usuarios.count() == 0) {
            mockMvc.perform(post("/usuarios").contentType(MediaType.APPLICATION_JSON).content(USUARIO))
                    .andExpect(status().isCreated());
        }
        String resposta = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(USUARIO))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.<String>read(resposta, "$.accessToken");
    }

    private int criarCliente(String token, LocalDate nascimento, String email) throws Exception {
        String cpf = String.format("%011d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 100000000000L);
        String corpo = """
                {"nome":"Cliente","cpf":"%s","dataNascimento":"%s","email":%s}
                """.formatted(cpf, nascimento, email == null ? "null" : "\"" + email + "\"");
        String resposta = mockMvc.perform(post("/clientes").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(resposta, "$.id");
    }
}
