package br.ufg.inf.graphtransactionrisk.integrador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import br.ufg.inf.graphtransactionrisk.common.evento.Canais;
import br.ufg.inf.graphtransactionrisk.common.evento.CrudOperation;
import br.ufg.inf.graphtransactionrisk.common.publicador.PublicadorRedis;
import br.ufg.inf.graphtransactionrisk.integrador.entrada.EscutaRedis;
import br.ufg.inf.graphtransactionrisk.integrador.massa.ConfiguracaoMassa;
import io.lettuce.core.RedisURI;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.apache.camel.CamelContext;
import org.apache.camel.impl.DefaultCamelContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.Driver;
import org.neo4j.driver.GraphDatabase;
import org.neo4j.driver.Record;
import org.neo4j.driver.Session;

/**
 * Ponta a ponta com os serviços do docker compose: PublicadorRedis → Redis → EscutaRedis → Camel
 * (validação, receptor idempotente, roteamento, tradução, id_mapping) → Neo4j. Só roda com
 * {@code INTEGRADOR_E2E=true};
 * conexões como na carga de demonstração ({@code .env}) e {@code REDIS_URI} (padrão localhost).
 *
 * <p>Segurança: usa pgIds numa faixa alta (a partir de 9.000.000, sorteada por execução), confere
 * antes que a faixa está livre e, no fim, remove só os nós e as linhas de id_mapping que criou, e as
 * linhas de processed_event dos eventIds (novos, aleatórios) que publicou.
 */
@EnabledIfEnvironmentVariable(named = "INTEGRADOR_E2E", matches = "true")
class IntegradorPontaAPontaTest {

    private static final long ESPERA_MS = 10_000;

    private final long base = 9_000_000L + ThreadLocalRandom.current().nextLong(0, 90_000) * 10;
    private final long cliente = base + 1;
    private final long contaA = base + 2;
    private final long contaB = base + 3;
    private final long dispositivo = base + 4;
    private final long transacao = base + 5;
    private final List<Object[]> criados = List.of(
            new Object[] {"Customer", cliente}, new Object[] {"Account", contaA}, new Object[] {"Account", contaB},
            new Object[] {"Device", dispositivo}, new Object[] {"Transaction", transacao});

    private ConfiguracaoMassa config;
    private IntegradorMain.Componentes componentes;
    private CamelContext camel;
    private EscutaRedis escuta;
    private PublicadorRedis desktop;
    private Driver neo4j;
    private boolean faixaLivre;
    private final List<UUID> publicados = new CopyOnWriteArrayList<>();
    private final List<String> logReceptor = new CopyOnWriteArrayList<>();
    private final Logger julReceptor = Logger.getLogger(VERIFICADOR);
    private final Handler capturaReceptor = new Handler() {
        @Override
        public void publish(LogRecord r) {
            if (r.getParameters() != null) {
                logReceptor.add(java.text.MessageFormat.format(r.getMessage(), r.getParameters()));
            }
        }

        @Override
        public void flush() {
        }

        @Override
        public void close() {
        }
    };

    /** Logger (JUL, via System.Logger) do VerificadorDuplicata, que é interno ao pacote roteamento. */
    private static final String VERIFICADOR = "br.ufg.inf.graphtransactionrisk.integrador.roteamento.VerificadorDuplicata";

    @BeforeEach
    void subir() throws Exception {
        config = ConfiguracaoMassa.carregar();
        String redis = IntegradorMain.uriRedis(System.getenv("REDIS_URI"));
        neo4j = GraphDatabase.driver(config.neo4jUri(), AuthTokens.basic(config.neo4jUsuario(), config.neo4jSenha()));

        componentes = IntegradorMain.montar(config); // aplica schema-integracao.sql e as restrições
        assertEquals(0, linhasNaFaixa(), "faixa de pgIds do teste já está em uso: abortando sem tocar em nada");
        faixaLivre = true;
        julReceptor.addHandler(capturaReceptor);

        camel = new DefaultCamelContext();
        escuta = new EscutaRedis(RedisURI.create(redis), camel, IntegradorMain.CANAIS);
        IntegradorMain.iniciar(camel, componentes.rotas(), escuta);
        desktop = new PublicadorRedis(redis, Canais.PG_EVENTS);
    }

    @AfterEach
    void limpar() throws Exception {
        julReceptor.removeHandler(capturaReceptor);
        if (desktop != null) {
            desktop.close();
        }
        if (componentes != null) {
            IntegradorMain.encerrar(escuta, camel == null ? new DefaultCamelContext() : camel, componentes.escritor(),
                    componentes.mapeador(), componentes.processados());
        }
        if (!faixaLivre) {
            if (neo4j != null) {
                neo4j.close();
            }
            return; // nada foi criado por este teste (ou a faixa já tinha dados): não apaga nada
        }
        // remove exatamente o que o teste criou: nós pelos UUIDs do mapeamento e as linhas do mapeamento
        List<String> ids = new ArrayList<>();
        try (Connection pg = conectar()) {
            for (Object[] par : criados) {
                try (PreparedStatement ps = pg.prepareStatement(
                        "SELECT canonical_id FROM integracao.id_mapping WHERE entity_type = ? AND pg_id = ?")) {
                    ps.setString(1, (String) par[0]);
                    ps.setLong(2, (Long) par[1]);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            ids.add(rs.getString(1));
                        }
                    }
                }
            }
            try (Session s = neo4j.session()) {
                s.executeWrite(tx -> tx.run("MATCH (n) WHERE n.id IN $ids DETACH DELETE n", Map.of("ids", ids)).consume());
            }
            for (Object[] par : criados) {
                try (PreparedStatement ps = pg.prepareStatement(
                        "DELETE FROM integracao.id_mapping WHERE entity_type = ? AND pg_id = ?")) {
                    ps.setString(1, (String) par[0]);
                    ps.setLong(2, (Long) par[1]);
                    ps.executeUpdate();
                }
            }
            for (UUID eventId : publicados) {
                try (PreparedStatement ps = pg.prepareStatement(
                        "DELETE FROM integracao.processed_event WHERE event_id = ?")) {
                    ps.setObject(1, eventId);
                    ps.executeUpdate();
                }
            }
        } finally {
            neo4j.close();
        }
    }

    @Test
    void eventos_do_desktop_aparecem_no_neo4j_e_atualizacao_e_exclusao_sao_aplicadas() throws Exception {
        String agora = Instant.now().toString();
        publicar("customer.created", "Customer", cliente,
                dados("name", "E2E Cliente", "document", "e2e-" + base, "createdAt", agora));
        publicar("account.created", "Account", contaA,
                dados("customerPgId", cliente, "number", "E2E-" + base + "A", "status", "ATIVA", "openedAt", agora));
        publicar("account.created", "Account", contaB,
                dados("customerPgId", cliente, "number", "E2E-" + base + "B", "status", "BLOQUEADA", "openedAt", agora));
        publicar("device.created", "Device", dispositivo,
                dados("fingerprint", "e2e-fp-" + base, "os", "Android 15", "firstSeenAt", agora));
        publicar("account_device.linked", "AccountDevice", null,
                dados("accountPgId", contaA, "devicePgId", dispositivo, "firstSeen", agora, "lastSeen", agora));
        publicar("transaction.created", "Transaction", transacao,
                dados("originAccountPgId", contaA, "destinationAccountPgId", contaB, "devicePgId", dispositivo,
                        "amount", "123.45", "currency", "BRL", "timestamp", agora, "channel", "app"));

        esperar("cliente com duas contas",
                "MATCH (c:Customer {pgId: $c})-[:OWNS]->(a:Account) RETURN c.name AS nome, count(a) AS contas",
                Map.of("c", cliente), r -> r.get("contas").asLong() == 2 && "E2E Cliente".equals(r.get("nome").asString()));
        esperar("conta A usa o dispositivo",
                "MATCH (a:Account {pgId: $a})-[u:USES_DEVICE]->(d:Device {pgId: $d}) "
                        + "RETURN d.fingerprint AS fp, u.firstSeen IS NOT NULL AND u.lastSeen IS NOT NULL AS datas",
                Map.of("a", contaA, "d", dispositivo),
                r -> ("e2e-fp-" + base).equals(r.get("fp").asString()) && r.get("datas").asBoolean());
        esperar("transferência A → B",
                "MATCH (o:Account {pgId: $a})-[:SENT]->(t:Transaction {pgId: $t})-[:RECEIVED_BY]->(d:Account {pgId: $b}) "
                        + "RETURN t.amount AS valor, t.currency AS moeda, d.status AS status",
                Map.of("a", contaA, "b", contaB, "t", transacao),
                r -> r.get("valor").asDouble() == 123.45 && "BRL".equals(r.get("moeda").asString())
                        && "BLOQUEADA".equals(r.get("status").asString()));
        esperar("UUIDs do grafo são os do id_mapping",
                "MATCH (c:Customer {pgId: $c}) RETURN c.id AS id", Map.of("c", cliente),
                r -> r.get("id").asString().equals(uuidMapeado("Customer", cliente)));

        publicar("customer.updated", "Customer", cliente,
                dados("name", "E2E Cliente Atualizado", "document", "e2e-" + base, "createdAt", agora));
        esperar("nome atualizado",
                "MATCH (c:Customer {pgId: $c}) RETURN c.name AS nome", Map.of("c", cliente),
                r -> "E2E Cliente Atualizado".equals(r.get("nome").asString()));

        publicar("customer.deleted", "Customer", cliente, Map.of());
        esperar("cliente removido com DETACH DELETE; contas continuam, sem OWNS",
                "OPTIONAL MATCH (c:Customer {pgId: $c}) WITH count(c) AS clientes "
                        + "MATCH (a:Account) WHERE a.pgId IN [$a, $b] "
                        + "RETURN clientes, count(a) AS contas, sum(count { (a)<-[:OWNS]-() }) AS donos",
                Map.of("c", cliente, "a", contaA, "b", contaB),
                r -> r.get("clientes").asLong() == 0 && r.get("contas").asLong() == 2 && r.get("donos").asLong() == 0);
    }

    private CrudOperation publicar(String tipo, String entidade, Long pgId, Map<String, Object> dados) throws Exception {
        CrudOperation evento = CrudOperation.doDesktop(tipo, entidade, pgId, dados);
        republicar(evento);
        return evento;
    }

    /** Publica o evento tal como está (mesmo eventId), como um reenvio do desktop. */
    private void republicar(CrudOperation evento) throws Exception {
        publicados.add(evento.eventId()); // antes de publicar: a limpeza apaga mesmo se a espera falhar
        assertTrue(desktop.publicar(evento).get(5, TimeUnit.SECONDS) >= 1, "ninguém assinou " + Canais.PG_EVENTS);
    }

    private void esperarDuplicataNoLog(UUID eventId) throws InterruptedException {
        long limite = System.currentTimeMillis() + ESPERA_MS;
        while (System.currentTimeMillis() < limite) {
            if (logReceptor.stream().anyMatch(t -> t.contains(eventId.toString()) && t.contains("duplicado"))) {
                return;
            }
            Thread.sleep(100);
        }
        fail("Em " + ESPERA_MS + " ms o receptor não registrou a duplicata de " + eventId + ". Log: " + logReceptor);
    }

    private long linhasProcessadas(UUID eventId) throws Exception {
        try (Connection pg = conectar();
             PreparedStatement ps = pg.prepareStatement(
                     "SELECT count(*) FROM integracao.processed_event WHERE event_id = ?")) {
            ps.setObject(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private long contar(String cypher, Map<String, Object> params) {
        try (Session s = neo4j.session()) {
            return s.run(cypher, params).single().get(0).asLong();
        }
    }

    @Test
    void reenvio_do_mesmo_evento_nao_duplica_nos_nem_relacionamentos_e_e_registrado_uma_vez() throws Exception {
        String agora = Instant.now().toString();
        CrudOperation clienteCriado = publicar("customer.created", "Customer", cliente,
                dados("name", "E2E Reenvio", "document", "e2e-" + base, "createdAt", agora));
        republicar(clienteCriado);
        publicar("account.created", "Account", contaA,
                dados("customerPgId", cliente, "number", "E2E-" + base + "A", "status", "ATIVA", "openedAt", agora));
        publicar("account.created", "Account", contaB,
                dados("customerPgId", cliente, "number", "E2E-" + base + "B", "status", "ATIVA", "openedAt", agora));
        CrudOperation transacaoCriada = publicar("transaction.created", "Transaction", transacao,
                dados("originAccountPgId", contaA, "destinationAccountPgId", contaB,
                        "amount", "10.00", "currency", "BRL", "timestamp", agora, "channel", "app"));
        republicar(transacaoCriada);

        // a segunda entrega de cada um foi reconhecida como duplicata (e não como OBSOLETO, que viria
        // do controle de ordem se o receptor não existisse)
        esperarDuplicataNoLog(clienteCriado.eventId());
        esperarDuplicataNoLog(transacaoCriada.eventId());
        esperar("transferência A → B gravada",
                "MATCH (:Account {pgId: $a})-[:SENT]->(t:Transaction {pgId: $t})-[:RECEIVED_BY]->(:Account {pgId: $b}) "
                        + "RETURN count(t) AS n",
                Map.of("a", contaA, "b", contaB, "t", transacao), r -> r.get("n").asLong() == 1);

        Map<String, Object> p = Map.of("c", cliente, "a", contaA, "b", contaB, "t", transacao);
        assertEquals(1, contar("MATCH (c:Customer {pgId: $c}) RETURN count(c)", p), "nós Customer");
        assertEquals(1, contar("MATCH (t:Transaction {pgId: $t}) RETURN count(t)", p), "nós Transaction");
        assertEquals(2, contar("MATCH (:Customer {pgId: $c})-[o:OWNS]->(:Account) RETURN count(o)", p), "OWNS");
        assertEquals(1, contar("MATCH (:Account {pgId: $a})-[s:SENT]->(:Transaction {pgId: $t}) RETURN count(s)", p),
                "SENT");
        assertEquals(1, contar("MATCH (:Transaction {pgId: $t})-[r:RECEIVED_BY]->(:Account {pgId: $b}) RETURN count(r)",
                p), "RECEIVED_BY");
        assertEquals(1, linhasProcessadas(clienteCriado.eventId()), "processed_event do customer.created");
        assertEquals(1, linhasProcessadas(transacaoCriada.eventId()), "processed_event do transaction.created");

        // um evento novo da mesma entidade continua sendo aplicado
        CrudOperation atualizado = publicar("customer.updated", "Customer", cliente,
                dados("name", "E2E Reenvio Atualizado", "document", "e2e-" + base, "createdAt", agora));
        esperar("nome atualizado depois do reenvio",
                "MATCH (c:Customer {pgId: $c}) RETURN c.name AS nome", Map.of("c", cliente),
                r -> "E2E Reenvio Atualizado".equals(r.get("nome").asString()));
        long limite = System.currentTimeMillis() + ESPERA_MS;
        while (linhasProcessadas(atualizado.eventId()) == 0 && System.currentTimeMillis() < limite) {
            Thread.sleep(100);
        }
        assertEquals(1, linhasProcessadas(atualizado.eventId()), "processed_event do customer.updated");
    }

    private void esperar(String descricao, String cypher, Map<String, Object> params, Predicate<Record> condicao)
            throws InterruptedException {
        long limite = System.currentTimeMillis() + ESPERA_MS;
        String ultimo = "nenhum resultado";
        while (System.currentTimeMillis() < limite) {
            try (Session s = neo4j.session()) {
                List<Record> linhas = s.run(cypher, params).list();
                if (!linhas.isEmpty()) {
                    ultimo = linhas.get(0).asMap().toString();
                    if (condicao.test(linhas.get(0))) {
                        return;
                    }
                }
            }
            Thread.sleep(100);
        }
        fail("Em " + ESPERA_MS + " ms não ocorreu: " + descricao + ". Último resultado: " + ultimo);
    }

    private Connection conectar() throws Exception {
        return DriverManager.getConnection(config.pgUrl(), config.pgUsuario(), config.pgSenha());
    }

    private long linhasNaFaixa() throws Exception {
        try (Connection pg = conectar();
             PreparedStatement ps = pg.prepareStatement(
                     "SELECT count(*) FROM integracao.id_mapping WHERE pg_id BETWEEN ? AND ?")) {
            ps.setLong(1, base);
            ps.setLong(2, base + 9);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private String uuidMapeado(String entidade, long pgId) {
        return componentes.mapeador().buscar(entidade, pgId).orElseThrow().toString();
    }

    private static Map<String, Object> dados(Object... paresChaveValor) {
        Map<String, Object> mapa = new LinkedHashMap<>();
        for (int i = 0; i < paresChaveValor.length; i += 2) {
            mapa.put((String) paresChaveValor[i], paresChaveValor[i + 1]);
        }
        return mapa;
    }
}
