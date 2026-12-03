package br.ufg.inf.graphtransactionrisk.integrador.entrada;

import org.apache.camel.Exchange;
import org.apache.camel.builder.RouteBuilder;

/**
 * Rota de entrada: recebe em {@value EscutaRedis#DESTINO} as mensagens que a {@link EscutaRedis}
 * tira do Redis e apenas registra em log o canal e o início do corpo.
 *
 * <p>É o ponto de partida do pipeline: a issue #37 troca este log pelo receptor idempotente,
 * roteador e tradutores. Usa {@link System.Logger} (e não o EIP {@code log()}, que depende de um
 * binding SLF4J que o projeto não declara).
 */
public class RotaEntrada extends RouteBuilder {

    public static final String ID_ROTA = "crud-entrada";

    private static final System.Logger LOG = System.getLogger(RotaEntrada.class.getName());

    @Override
    public void configure() {
        from(EscutaRedis.DESTINO)
                .routeId(ID_ROTA)
                .process(RotaEntrada::registrar);
    }

    static void registrar(Exchange troca) {
        String canal = troca.getMessage().getHeader(EscutaRedis.HEADER_CANAL, String.class);
        String corpo = troca.getMessage().getBody(String.class);
        LOG.log(System.Logger.Level.INFO, "[{0}] mensagem do canal {1}: {2}",
                ID_ROTA, canal, EscutaRedis.inicio(corpo));
    }
}
