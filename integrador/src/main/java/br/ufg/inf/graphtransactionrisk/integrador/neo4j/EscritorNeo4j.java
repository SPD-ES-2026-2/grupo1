package br.ufg.inf.graphtransactionrisk.integrador.neo4j;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.Config;
import org.neo4j.driver.Driver;
import org.neo4j.driver.GraphDatabase;
import org.neo4j.driver.Session;

/**
 * Executa os comandos de um evento no Neo4j em uma única transação ({@code executeWrite}): ou
 * todos são aplicados, ou nenhum. O driver faz novas tentativas só para erros transitórios do
 * próprio Neo4j; o retry do evento e a dead-letter ficam na rota (docs/06-tratamento-falhas.md).
 *
 * <p>O integrador usa {@link #configuracaoIntegrador(Duration, Duration)}: com os padrões do driver,
 * cada escrita com o Neo4j fora do ar insistiria por até 30 s ({@code maxTransactionRetryTime}),
 * multiplicando o tempo de retry da rota, que bloqueia a thread de entrega.
 */
public class EscritorNeo4j implements AutoCloseable {

    /** Restrições e índices de docs/modelo-grafo.md, seção 5 (as mesmas da carga de demonstração). */
    static final List<String> RESTRICOES = List.of(
            "CREATE CONSTRAINT customer_id IF NOT EXISTS FOR (n:Customer) REQUIRE n.id IS UNIQUE",
            "CREATE CONSTRAINT account_id IF NOT EXISTS FOR (n:Account) REQUIRE n.id IS UNIQUE",
            "CREATE CONSTRAINT device_id IF NOT EXISTS FOR (n:Device) REQUIRE n.id IS UNIQUE",
            "CREATE CONSTRAINT tx_id IF NOT EXISTS FOR (n:Transaction) REQUIRE n.id IS UNIQUE",
            "CREATE CONSTRAINT device_fingerprint IF NOT EXISTS FOR (n:Device) REQUIRE n.fingerprint IS UNIQUE",
            "CREATE INDEX tx_timestamp IF NOT EXISTS FOR (n:Transaction) ON (n.timestamp)",
            "CREATE INDEX account_pgid IF NOT EXISTS FOR (n:Account) ON (n.pgId)");

    private final Driver driver;

    public EscritorNeo4j(String uri, String usuario, String senha) {
        this(GraphDatabase.driver(uri, AuthTokens.basic(usuario, senha)));
    }

    /** Com configuração própria do driver, por exemplo {@link #configuracaoIntegrador(Duration, Duration)}. */
    public EscritorNeo4j(String uri, String usuario, String senha, Config config) {
        this(GraphDatabase.driver(uri, AuthTokens.basic(usuario, senha), Objects.requireNonNull(config, "config")));
    }

    /**
     * Configuração do driver para o integrador: tempo limite de conexão (inclui o handshake Bolt) e
     * de obtenção de conexão do pool, e tempo máximo das novas tentativas internas de
     * {@code executeWrite}. Assim uma escrita com o Neo4j fora do ar falha em poucos segundos e o
     * retry fica com a rota.
     */
    public static Config configuracaoIntegrador(Duration timeoutConexao, Duration retryInterno) {
        return Config.builder()
                .withConnectionTimeout(timeoutConexao.toMillis(), TimeUnit.MILLISECONDS)
                .withConnectionAcquisitionTimeout(timeoutConexao.toMillis() * 2, TimeUnit.MILLISECONDS)
                .withMaxTransactionRetryTime(retryInterno.toMillis(), TimeUnit.MILLISECONDS)
                .build();
    }

    /** Para testes: recebe o driver pronto (pode ser mock). */
    EscritorNeo4j(Driver driver) {
        this.driver = Objects.requireNonNull(driver, "driver");
    }

    /**
     * Confere a conexão e cria as restrições de unicidade que tornam os {@code MERGE} idempotentes.
     * Lança exceção se o Neo4j não estiver acessível.
     */
    public void preparar() {
        driver.verifyConnectivity();
        try (Session sessao = driver.session()) {
            RESTRICOES.forEach(c -> sessao.run(c).consume());
        }
    }

    /** Executa os comandos, na ordem, em uma transação. Lista vazia não abre sessão. */
    public void escrever(List<ComandoNeo4j> comandos) {
        Objects.requireNonNull(comandos, "comandos");
        if (comandos.isEmpty()) {
            return;
        }
        try (Session sessao = driver.session()) {
            sessao.executeWrite(tx -> {
                for (ComandoNeo4j comando : comandos) {
                    tx.run(comando.cypher(), comando.params()).consume();
                }
                return null;
            });
        }
    }

    /** Fecha o driver (e suas conexões). */
    @Override
    public void close() {
        driver.close();
    }
}
