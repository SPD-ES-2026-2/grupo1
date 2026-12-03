package br.ufg.inf.graphtransactionrisk.integrador.massa;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

/**
 * Carga dos dados de demonstração nos dois bancos (PostgreSQL e Neo4j).
 *
 * <p>Uso: {@code mvn -pl integrador exec:java@carga-demo}. É idempotente: rodar de novo apaga a carga
 * anterior (só os dados de demonstração) e recria tudo, com datas relativas a "agora".
 */
public final class CargaDemo {

    private CargaDemo() {
    }

    public static void main(String[] args) throws SQLException {
        ConfiguracaoMassa config = ConfiguracaoMassa.carregar();
        DadosMassa dados = GeradorMassa.gerar(GeradorMassa.SEMENTE_PADRAO, Instant.now().truncatedTo(ChronoUnit.SECONDS));

        executar(config, dados);

        System.out.printf("Carga concluída: %d clientes, %d contas, %d dispositivos, %d transações.%n",
                dados.clientes().size(), dados.contas().size(), dados.dispositivos().size(),
                dados.transacoes().size());
        System.out.println("Cenários de fraude injetados: dispositivo compartilhado, ciclo de 3 contas, "
                + "ciclo de 5 contas e conta-laranja (ver docs/gerador-de-massa.md).");
    }

    /** PostgreSQL primeiro (transação única); depois o Neo4j, com os IDs gerados pelo PostgreSQL. */
    public static void executar(ConfiguracaoMassa config, DadosMassa dados) throws SQLException {
        Map<String, Long> pgIds;
        try (Connection conexao = DriverManager.getConnection(config.pgUrl(), config.pgUsuario(), config.pgSenha())) {
            pgIds = CargaPostgres.carregar(conexao, dados);
        }
        try {
            CargaNeo4j.carregar(config, dados, pgIds);
        } catch (RuntimeException e) {
            throw new IllegalStateException(
                    "PostgreSQL carregado, mas o Neo4j falhou. Corrija e rode a carga de novo (é idempotente).", e);
        }
    }
}
