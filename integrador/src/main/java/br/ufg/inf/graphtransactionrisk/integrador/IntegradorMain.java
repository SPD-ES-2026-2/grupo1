package br.ufg.inf.graphtransactionrisk.integrador;

import br.ufg.inf.graphtransactionrisk.common.evento.Canais;
import br.ufg.inf.graphtransactionrisk.integrador.entrada.EscutaRedis;
import br.ufg.inf.graphtransactionrisk.integrador.idempotencia.RepositorioEventosProcessadosJdbc;
import br.ufg.inf.graphtransactionrisk.integrador.mapeamento.MapeadorIdsJdbc;
import br.ufg.inf.graphtransactionrisk.integrador.massa.ConfiguracaoMassa;
import br.ufg.inf.graphtransactionrisk.integrador.neo4j.EscritorNeo4j;
import br.ufg.inf.graphtransactionrisk.integrador.roteamento.RotaRoteamento;
import br.ufg.inf.graphtransactionrisk.integrador.traducao.Tradutores;
import io.lettuce.core.RedisURI;
import java.util.List;
import org.apache.camel.CamelContext;
import org.apache.camel.RoutesBuilder;
import org.apache.camel.impl.DefaultCamelContext;

/**
 * Ponto de partida do integrador: confere PostgreSQL e Neo4j, sobe o Camel com a
 * {@link RotaRoteamento} e assina os canais de eventos do Redis ({@code REDIS_URI}, padrão
 * {@value #URI_PADRAO}).
 *
 * <p>Conexões: as mesmas variáveis da carga de demonstração ({@link ConfiguracaoMassa}), lidas do
 * ambiente ou do {@code .env}: {@code POSTGRES_HOST/PORT/DB/USER/PASSWORD} e
 * {@code NEO4J_HOST/BOLT_PORT/USER/PASSWORD}; as senhas são obrigatórias.
 *
 * <p>Uso: {@code mvn -pl integrador exec:java@integrador}. Encerra com Ctrl+C; se faltar variável
 * ou algum serviço não estiver acessível na partida, registra o erro e sai com código 1.
 */
public final class IntegradorMain {

    public static final String URI_PADRAO = "redis://localhost:6379";

    static final List<String> CANAIS = List.of(Canais.PG_EVENTS, Canais.NEO_EVENTS);

    private static final System.Logger LOG = System.getLogger(IntegradorMain.class.getName());

    private IntegradorMain() {
    }

    /**
     * O que o integrador monta a partir da configuração; {@link #escritor}, {@link #mapeador} e
     * {@link #processados} precisam ser fechados.
     */
    record Componentes(EscritorNeo4j escritor, MapeadorIdsJdbc mapeador,
                       RepositorioEventosProcessadosJdbc processados, RotaRoteamento rotas) {
    }

    public static void main(String[] args) throws InterruptedException {
        CamelContext camel = new DefaultCamelContext();
        EscutaRedis escuta = null;
        Componentes componentes = null;
        try {
            componentes = montar(ConfiguracaoMassa.carregar());
            escuta = new EscutaRedis(RedisURI.create(uriRedis(System.getenv("REDIS_URI"))), camel, CANAIS);
            iniciar(camel, componentes.rotas(), escuta);
        } catch (Exception e) {
            LOG.log(System.Logger.Level.ERROR, "Falha ao iniciar o integrador: " + e.getMessage(), e);
            encerrar(escuta, camel, componentes == null ? null : componentes.escritor(),
                    componentes == null ? null : componentes.mapeador(),
                    componentes == null ? null : componentes.processados());
            System.exit(1);
        }

        EscutaRedis iniciada = escuta;
        EscritorNeo4j escritor = componentes.escritor();
        MapeadorIdsJdbc mapeador = componentes.mapeador();
        RepositorioEventosProcessadosJdbc processados = componentes.processados();
        Runtime.getRuntime().addShutdownHook(new Thread(
                () -> encerrar(iniciada, camel, escritor, mapeador, processados), "integrador-encerramento"));
        LOG.log(System.Logger.Level.INFO, "Integrador no ar. Ctrl+C para encerrar.");
        Thread.currentThread().join();
    }

    /**
     * Conecta ao Neo4j (criando as restrições) e ao PostgreSQL (criando o schema {@code integracao},
     * com {@code id_mapping} e {@code processed_event}), e monta tradutores, receptor idempotente e
     * rotas. Se algo falhar, fecha o que já abriu e propaga a exceção.
     */
    static Componentes montar(ConfiguracaoMassa config) {
        EscritorNeo4j escritor = new EscritorNeo4j(config.neo4jUri(), config.neo4jUsuario(), config.neo4jSenha());
        MapeadorIdsJdbc mapeador = null;
        try {
            escritor.preparar();
            mapeador = MapeadorIdsJdbc.comDriverManager(config.pgUrl(), config.pgUsuario(), config.pgSenha());
            mapeador.garantirEsquema();
            // conexão própria, aberta na primeira consulta (não falha aqui)
            RepositorioEventosProcessadosJdbc processados = RepositorioEventosProcessadosJdbc.comDriverManager(
                    config.pgUrl(), config.pgUsuario(), config.pgSenha());
            return new Componentes(escritor, mapeador, processados,
                    new RotaRoteamento(Tradutores.doDesktop(), mapeador, escritor, processados));
        } catch (RuntimeException e) {
            if (mapeador != null) {
                mapeador.close();
            }
            escritor.close();
            throw e;
        }
    }

    /** Adiciona as rotas, inicia o Camel e só então começa a ouvir o Redis. */
    static void iniciar(CamelContext camel, RoutesBuilder rotas, EscutaRedis escuta) throws Exception {
        camel.addRoutes(rotas);
        camel.start();
        escuta.start();
    }

    /**
     * Fecha a escuta (para de receber e esvazia a fila), depois o Camel e por fim o Neo4j e as conexões
     * do mapeador e do repositório de eventos processados com o PostgreSQL. Falhas ao fechar são
     * registradas e não interrompem as demais.
     */
    static void encerrar(EscutaRedis escuta, CamelContext camel, EscritorNeo4j escritor, MapeadorIdsJdbc mapeador,
                         RepositorioEventosProcessadosJdbc processados) {
        if (escuta != null) {
            try {
                escuta.close();
            } catch (RuntimeException e) {
                LOG.log(System.Logger.Level.WARNING, "Falha ao fechar a escuta do Redis", e);
            }
        }
        try {
            camel.close();
        } catch (Exception e) {
            LOG.log(System.Logger.Level.WARNING, "Falha ao fechar o Camel", e);
        }
        if (escritor != null) {
            try {
                escritor.close();
            } catch (RuntimeException e) {
                LOG.log(System.Logger.Level.WARNING, "Falha ao fechar o driver do Neo4j", e);
            }
        }
        if (mapeador != null) {
            try {
                mapeador.close();
            } catch (RuntimeException e) {
                LOG.log(System.Logger.Level.WARNING, "Falha ao fechar a conexão do mapeador de IDs", e);
            }
        }
        if (processados != null) {
            try {
                processados.close();
            } catch (RuntimeException e) {
                LOG.log(System.Logger.Level.WARNING, "Falha ao fechar a conexão dos eventos processados", e);
            }
        }
    }

    static String uriRedis(String valorAmbiente) {
        return valorAmbiente == null || valorAmbiente.isBlank() ? URI_PADRAO : valorAmbiente;
    }
}
