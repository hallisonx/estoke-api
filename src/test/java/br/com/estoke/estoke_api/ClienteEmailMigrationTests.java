package br.com.estoke.estoke_api;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@SpringBootTest(properties = {
        "app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "spring.datasource.hikari.maximum-pool-size=2",
        "spring.jpa.hibernate.ddl-auto=update"
})
class ClienteEmailMigrationTests {
    private static final String URL = "jdbc:sqlite:file:clientes-email-" + UUID.randomUUID()
            + "?mode=memory&cache=shared";
    private static final Connection bancoLegado = criarBancoLegado();

    @Autowired
    private JdbcTemplate jdbc;

    @DynamicPropertySource
    static void configurarBanco(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> URL);
    }

    @AfterAll
    static void fecharBanco() throws SQLException {
        bancoLegado.close();
    }

    @Test
    void adicionaEmailSemPerderClienteExistente() {
        var cliente = jdbc.queryForMap("select nome, email from clientes where id = 1");
        assertEquals("Maria", cliente.get("nome"));
        assertNull(cliente.get("email"));

        jdbc.update("update clientes set email = ? where id = 1", "maria@example.com");
        assertEquals("maria@example.com",
                jdbc.queryForObject("select email from clientes where id = 1", String.class));
    }

    private static Connection criarBancoLegado() {
        try {
            Connection connection = DriverManager.getConnection(URL);
            try (var statement = connection.createStatement()) {
                statement.execute("""
                        create table clientes (
                            id integer primary key autoincrement,
                            nome varchar(150) not null,
                            cpf varchar(11) not null unique,
                            data_nascimento date,
                            endereco_residencial varchar(500),
                            endereco_trabalho varchar(500),
                            telefone varchar(20),
                            ativo boolean not null,
                            data_cadastro timestamp not null
                        )
                        """);
                statement.execute("""
                        insert into clientes (id, nome, cpf, ativo, data_cadastro)
                        values (1, 'Maria', '12345678900', 1, '2026-01-01 00:00:00')
                        """);
            }
            return connection;
        } catch (SQLException exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }
}
