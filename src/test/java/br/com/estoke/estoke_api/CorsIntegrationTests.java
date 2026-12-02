package br.com.estoke.estoke_api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "spring.datasource.url=jdbc:sqlite:file:estoke-cors-test?mode=memory&cache=shared",
        "spring.datasource.hikari.maximum-pool-size=3",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.cors.allowed-origins=http://localhost:4200,http://192.168.1.10:4200"
})
@AutoConfigureMockMvc
class CorsIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void permiteOrigensConfiguradasSemDispensarAutenticacao() throws Exception {
        for (String origem : new String[]{"http://localhost:4200", "http://192.168.1.10:4200"}) {
            mockMvc.perform(options("/configuracoes")
                            .header("Origin", origem)
                            .header("Access-Control-Request-Method", "PATCH")
                            .header("Access-Control-Request-Headers", "authorization,content-type"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Access-Control-Allow-Origin", origem));
            mockMvc.perform(get("/configuracoes").header("Origin", origem))
                    .andExpect(status().isUnauthorized())
                    .andExpect(header().string("Access-Control-Allow-Origin", origem));
        }
    }

    @Test
    void rejeitaOrigemNaoConfigurada() throws Exception {
        mockMvc.perform(options("/configuracoes")
                        .header("Origin", "http://192.168.1.20:4200")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
