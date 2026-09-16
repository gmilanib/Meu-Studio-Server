package com.example.meustudio.financeiro.despesa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class DespesaMigrationTest {

    @Test
    void criaTabelaEProtegeCoerenciaDoPagamento() throws Exception {
        String url = System.getenv().getOrDefault("TEST_DATABASE_URL",
                "jdbc:postgresql://127.0.0.1:55439/meu_studio_procedimentos_test");
        String user = System.getenv().getOrDefault("TEST_DATABASE_USER", "gmb");
        String password = System.getenv().getOrDefault("TEST_DATABASE_PASSWORD", "");
        String schema = "despesa_migration_" + UUID.randomUUID().toString().replace("-", "");

        try (var connection = DriverManager.getConnection(url, user, password);
                var statement = connection.createStatement()) {
            statement.execute("CREATE SCHEMA " + schema);
            try {
                Flyway.configure().dataSource(url, user, password)
                        .schemas(schema).defaultSchema(schema).load().migrate();
                statement.execute("SET search_path TO " + schema);

                statement.execute("""
                        INSERT INTO despesas
                        (id, descricao, categoria, tipo, situacao, valor_previsto, vencimento)
                        VALUES ('00000000-0000-0000-0000-000000000011', 'Energia',
                        'Utilidades', 'FIXA', 'PENDENTE', 245.90, DATE '2026-09-10')
                        """);
                try (var result = statement.executeQuery("SELECT COUNT(*) FROM despesas")) {
                    assertTrue(result.next());
                    assertEquals(1, result.getInt(1));
                }

                SQLException pagamentoIncompleto = assertThrows(SQLException.class, () -> statement.execute("""
                        INSERT INTO despesas
                        (id, descricao, categoria, tipo, situacao, valor_previsto, vencimento, valor_pago)
                        VALUES ('00000000-0000-0000-0000-000000000012', 'Aluguel',
                        'Estrutura', 'FIXA', 'PAGA', 1500, DATE '2026-09-10', 1500)
                        """));
                assertEquals("23514", pagamentoIncompleto.getSQLState());

                SQLException tipoInvalido = assertThrows(SQLException.class, () -> statement.execute("""
                        INSERT INTO despesas
                        (id, descricao, categoria, tipo, situacao, valor_previsto, vencimento)
                        VALUES ('00000000-0000-0000-0000-000000000013', 'Inválida',
                        'Teste', 'RECORRENTE', 'PENDENTE', 10, DATE '2026-09-10')
                        """));
                assertEquals("23514", tipoInvalido.getSQLState());
            } finally {
                statement.execute("DROP SCHEMA " + schema + " CASCADE");
            }
        }
    }
}
