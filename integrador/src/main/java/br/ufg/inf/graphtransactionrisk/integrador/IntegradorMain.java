package br.ufg.inf.graphtransactionrisk.integrador;

import br.ufg.inf.graphtransactionrisk.common.evento.Canais;
import br.ufg.inf.graphtransactionrisk.integrador.entrada.EscutaRedis;
import br.ufg.inf.graphtransactionrisk.integrador.entrada.RotaEntrada;
import io.lettuce.core.RedisURI;
import java.util.List;
import org.apache.camel.CamelContext;
import org.apache.camel.impl.DefaultCamelContext;

/**
 * Ponto de partida do integrador: sobe o Camel com a {@link RotaEntrada} e assina os canais de
 * eventos do Redis ({@code REDIS_URI}, padrão {@value #URI_PADRAO}).
 *
 * <p>Uso: {@code mvn -pl integrador exec:java@integrador}. Encerra com Ctrl+C; se o Redis não
 * estiver acessível na partida, registra o erro e sai com código 1.
 */
public final class IntegradorMain {

    public static final String URI_PADRAO = "redis://localhost:6379";

    static final List<String> CANAIS = List.of(Canais.PG_EVENTS, Canais.NEO_EVENTS);

    private static final System.Logger LOG = System.getLogger(IntegradorMain.class.getName());

    private IntegradorMain() {
    }

    public static void main(String[] args) throws InterruptedException {
        CamelContext camel = new DefaultCamelContext();
        EscutaRedis escuta = null;
        try {
            escuta = new EscutaRedis(RedisURI.create(uriRedis(System.getenv("REDIS_URI"))), camel, CANAIS);
            iniciar(camel, escuta);
        } catch (Exception e) {
            LOG.log(System.Logger.Level.ERROR, "Falha ao iniciar o integrador: " + e.getMessage(), e);
            encerrar(escuta, camel);
            System.exit(1);
        }

        EscutaRedis iniciada = escuta;
        Runtime.getRuntime().addShutdownHook(
                new Thread(() -> encerrar(iniciada, camel), "integrador-encerramento"));
        LOG.log(System.Logger.Level.INFO, "Integrador no ar. Ctrl+C para encerrar.");
        Thread.currentThread().join();
    }

    /** Adiciona a rota de entrada, inicia o Camel e só então começa a ouvir o Redis. */
    static void iniciar(CamelContext camel, EscutaRedis escuta) throws Exception {
        camel.addRoutes(new RotaEntrada());
        camel.start();
        escuta.start();
    }

    /** Fecha primeiro a escuta (para de receber e esvazia a fila) e depois o Camel. */
    static void encerrar(EscutaRedis escuta, CamelContext camel) {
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
    }

    static String uriRedis(String valorAmbiente) {
        return valorAmbiente == null || valorAmbiente.isBlank() ? URI_PADRAO : valorAmbiente;
    }
}
