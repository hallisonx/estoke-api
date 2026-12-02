package br.com.estoke.estoke_api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "spring.datasource.url=jdbc:sqlite:file:estoke-configuracao-test?mode=memory&cache=shared",
        "spring.datasource.hikari.maximum-pool-size=3",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class ConfiguracaoIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void crudDeConfiguracoes() throws Exception {
        mockMvc.perform(get("/configuracoes")).andExpect(status().isUnauthorized());
        String login = "config-" + UUID.randomUUID();
        String usuario = """
                {"nome":"Config","login":"%s","senha":"senha-segura"}
                """.formatted(login);
        mockMvc.perform(post("/usuarios").contentType(MediaType.APPLICATION_JSON).content(usuario))
                .andExpect(status().isCreated());
        String loginResponse = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(usuario))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String token = "Bearer " + JsonPath.<String>read(loginResponse, "$.accessToken");

        String body = """
                {"chave":"  tema  ","valor":"escuro","descricao":"Tema da aplicação"}
                """;
        String criado = mockMvc.perform(post("/configuracoes").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.chave").value("tema"))
                .andExpect(jsonPath("$.valor").value("escuro"))
                .andExpect(jsonPath("$.ativo").value(true))
                .andExpect(jsonPath("$.criadoEm").exists())
                .andExpect(jsonPath("$.atualizadoEm").exists())
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(criado, "$.id");
        String criadoEm = JsonPath.read(criado, "$.criadoEm");
        String atualizadoEm = JsonPath.read(criado, "$.atualizadoEm");
        assertEquals(criadoEm, atualizadoEm);

        mockMvc.perform(post("/configuracoes").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/configuracoes").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"chave\":\" \",\"valor\":\"x\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/configuracoes").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"chave\":\"outra\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/configuracoes").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chave\":\"" + "a".repeat(256) + "\",\"valor\":\"x\"}"))
                .andExpect(status().isBadRequest());

        String outra = mockMvc.perform(post("/configuracoes").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chave\":\"outra\",\"valor\":\"\",\"ativo\":false}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ativo").value(false))
                .andReturn().getResponse().getContentAsString();
        int outroId = JsonPath.read(outra, "$.id");

        mockMvc.perform(get("/configuracoes").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(get("/configuracoes/{id}", id).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.descricao").value("Tema da aplicação"))
                .andExpect(jsonPath("$.criadoEm").value(criadoEm))
                .andExpect(jsonPath("$.atualizadoEm").value(atualizadoEm));
        mockMvc.perform(put("/configuracoes/{id}", outroId).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"chave\":\"tema\",\"valor\":\"x\"}"))
                .andExpect(status().isBadRequest());

        String atualizado = mockMvc.perform(put("/configuracoes/{id}", id).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chave\":\"tema\",\"valor\":\"claro\",\"ativo\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valor").value("claro"))
                .andExpect(jsonPath("$.ativo").value(false))
                .andExpect(jsonPath("$.criadoEm").value(criadoEm))
                .andReturn().getResponse().getContentAsString();
        assertTrue(LocalDateTime.parse(JsonPath.read(atualizado, "$.atualizadoEm"))
                .isAfter(LocalDateTime.parse(atualizadoEm)));
        mockMvc.perform(get("/configuracoes/{id}", id).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.atualizadoEm").value(JsonPath.<String>read(atualizado, "$.atualizadoEm")));

        mockMvc.perform(put("/configuracoes/{id}", id).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chave\":\"tema\",\"valor\":\"claro\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ativo").value(false));
        mockMvc.perform(put("/configuracoes/{id}", id).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chave\":\"tema\",\"valor\":\"claro\",\"ativo\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ativo").value(true));
        mockMvc.perform(delete("/configuracoes/{id}", id).header("Authorization", token))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/configuracoes/{id}", id).header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ativo").value(false));
        mockMvc.perform(get("/configuracoes/{id}", 999999).header("Authorization", token))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/configuracoes/{id}", 999999).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/configuracoes/{id}", 999999).header("Authorization", token))
                .andExpect(status().isNotFound());
    }
}
