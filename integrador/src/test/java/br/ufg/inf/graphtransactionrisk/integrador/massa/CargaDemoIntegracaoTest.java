package br.ufg.inf.graphtransactionrisk.integrador.massa;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.Driver;
import org.neo4j.driver.GraphDatabase;
import org.neo4j.driver.Session;

/**
 * Teste de integração com os bancos reais. Só roda com {@code CARGA_DEMO_IT=true}, com PostgreSQL
 * (schema já criado pelo desktop) e Neo4j no ar: {@code docker compose up -d postgres neo4j}.
 */
@EnabledIfEnvironmentVariable(named = "CARGA_DEMO_IT", matches = "true")
class CargaDemoIntegracaoTest {

    @Test
    void carregar_duas_vezes_nao_duplica_dados() throws Exception {
        ConfiguracaoMassa config = ConfiguracaoMassa.carregar();
        DadosMassa dados = GeradorMassa.gerar(GeradorMassa.SEMENTE_PADRAO, Instant.now().truncatedTo(ChronoUnit.SECONDS));
        List<String> ids = dados.todosOsIds().stream().map(Object::toString).toList();

        CargaDemo.executar(config, dados);
        CargaDemo.executar(config, dados);

        try (Connection pg = DriverManager.getConnection(config.pgUrl(), config.pgUsuario(), config.pgSenha());
             Statement st = pg.createStatement()) {
            assertEquals(dados.contas().size(), contar(st, "SELECT count(*) FROM account WHERE number LIKE 'DEMO-%'"));
            assertEquals(dados.transacoes().size(), contar(st,
                    "SELECT count(*) FROM \"transaction\" t JOIN account a ON a.id = t.origin_account_id "
                            + "WHERE a.number LIKE 'DEMO-%'"));
            assertEquals(dados.transacoes().size(), contar(st,
                    "SELECT count(*) FROM risk_decision d JOIN \"transaction\" t ON t.id = d.transaction_id "
                            + "JOIN account a ON a.id = t.origin_account_id WHERE a.number LIKE 'DEMO-%'"));
        }

        try (Connection pg = DriverManager.getConnection(config.pgUrl(), config.pgUsuario(), config.pgSenha());
             PreparedStatement ps = pg.prepareStatement(
                     "SELECT count(*) FROM integracao.id_mapping WHERE canonical_id = ANY(?)")) {
            ps.setArray(1, pg.createArrayOf("uuid", dados.todosOsIds().toArray()));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                assertEquals(dados.todosOsIds().size(), rs.getLong(1));
            }
        }

        try (Driver driver = GraphDatabase.driver(config.neo4jUri(),
                AuthTokens.basic(config.neo4jUsuario(), config.neo4jSenha()));
             Session sessao = driver.session()) {
            assertEquals(dados.contas().size(), contarNeo4j(sessao, "MATCH (n:Account) WHERE n.id IN $ids RETURN count(n)", ids));
            assertEquals(dados.transacoes().size(), contarNeo4j(sessao, "MATCH (n:Transaction) WHERE n.id IN $ids RETURN count(n)", ids));
            assertEquals(dados.transacoes().size(), contarNeo4j(sessao,
                    "MATCH (:Account)-[r:SENT]->(t:Transaction) WHERE t.id IN $ids RETURN count(r)", ids));
            assertEquals(dados.usos().size(), contarNeo4j(sessao,
                    "MATCH (a:Account)-[r:USES_DEVICE]->(:Device) WHERE a.id IN $ids RETURN count(r)", ids));
        }
    }

    private static long contar(Statement st, String sql) throws Exception {
        try (ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private static long contarNeo4j(Session sessao, String cypher, List<String> ids) {
        return sessao.run(cypher, Map.of("ids", ids)).single().get(0).asLong();
    }
}
