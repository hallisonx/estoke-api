package br.com.estoke.estoke_api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "spring.datasource.url=jdbc:sqlite:file:estoke-usuarios-test?mode=memory&cache=shared",
        "spring.datasource.hikari.maximum-pool-size=3",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class UsuarioIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void crudDeUsuariosComPapeis() throws Exception {
        mockMvc.perform(post("/usuarios").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\" \",\"login\":\"admin\",\"senha\":\"senha-admin\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/usuarios").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Administrador\",\"login\":\"admin\",\"senha\":\"senha-admin\",\"papel\":\"VENDEDOR\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.papel").value("ADMIN"));
        String token = login("admin", "senha-admin");

        String criado = mockMvc.perform(post("/usuarios").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\" Maria \",\"login\":\"maria\",\"senha\":\"senha-maria\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Maria"))
                .andExpect(jsonPath("$.papel").value("VENDEDOR"))
                .andExpect(jsonPath("$.ativo").value(true))
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(criado, "$.id");
        String tokenVendedor = login("maria", "senha-maria");
        mockMvc.perform(get("/auth/session").header("Authorization", tokenVendedor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.papel").value("VENDEDOR"));
        mockMvc.perform(get("/usuarios").header("Authorization", tokenVendedor))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/usuarios/" + id).header("Authorization", tokenVendedor))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/usuarios").header("Authorization", tokenVendedor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Intruso\",\"login\":\"intruso\",\"senha\":\"senha\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/usuarios/" + id).header("Authorization", tokenVendedor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Maria\",\"login\":\"maria\",\"papel\":\"ADMIN\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/usuarios/" + id).header("Authorization", tokenVendedor))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/usuarios").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Outra\",\"login\":\"maria\",\"senha\":\"x\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/usuarios").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Sem senha\",\"login\":\"sem-senha\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/usuarios").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("senha"))));

        // Senha em branco na edição mantém a senha atual.
        mockMvc.perform(put("/usuarios/" + id).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Maria Souza\",\"login\":\"maria\",\"senha\":\"\",\"papel\":\"ADMIN\",\"ativo\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Maria Souza"))
                .andExpect(jsonPath("$.papel").value("ADMIN"));
        mockMvc.perform(get("/usuarios").header("Authorization", tokenVendedor))
                .andExpect(status().isOk());
        mockMvc.perform(get("/auth/session").header("Authorization", tokenVendedor))
                .andExpect(jsonPath("$.papel").value("ADMIN"));
        login("maria", "senha-maria");

        mockMvc.perform(put("/usuarios/" + id).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Maria Souza\",\"login\":\"maria\",\"papel\":\"ADMIN\",\"ativo\":false}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/usuarios").header("Authorization", tokenVendedor))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/usuarios").header("Authorization", tokenVendedor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Intruso\",\"login\":\"intruso\",\"senha\":\"senha\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/auth/session").header("Authorization", tokenVendedor))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(put("/usuarios/" + id).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Maria Souza\",\"login\":\"maria\",\"senha\":\"nova-senha\",\"papel\":\"VENDEDOR\",\"ativo\":true}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/usuarios").header("Authorization", tokenVendedor))
                .andExpect(status().isForbidden());
        login("maria", "nova-senha");

        mockMvc.perform(delete("/usuarios/" + id).header("Authorization", token))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/usuarios/" + id).header("Authorization", token))
                .andExpect(jsonPath("$.ativo").value(false));
        mockMvc.perform(get("/auth/session").header("Authorization", tokenVendedor))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/usuarios").header("Authorization", tokenVendedor))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"maria\",\"senha\":\"nova-senha\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(put("/usuarios/9999").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"X\",\"login\":\"x\"}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/usuarios")).andExpect(status().isUnauthorized());

        String lista = mockMvc.perform(get("/usuarios").header("Authorization", token))
                .andReturn().getResponse().getContentAsString();
        int adminId = JsonPath.<java.util.List<Integer>>read(lista, "$[?(@.login=='admin')].id").get(0);
        mockMvc.perform(delete("/usuarios/" + adminId).header("Authorization", token))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/usuarios/" + adminId).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Administrador\",\"login\":\"admin\",\"papel\":\"VENDEDOR\",\"ativo\":true}"))
                .andExpect(status().isBadRequest());
    }

    private String login(String login, String senha) throws Exception {
        String resposta = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"" + login + "\",\"senha\":\"" + senha + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.<String>read(resposta, "$.accessToken");
    }
}
