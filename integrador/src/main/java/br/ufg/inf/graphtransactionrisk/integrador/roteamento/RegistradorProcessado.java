package br.ufg.inf.graphtransactionrisk.integrador.roteamento;

import br.ufg.inf.graphtransactionrisk.integrador.idempotencia.RepositorioEventosProcessados;
import java.util.Objects;
import java.util.UUID;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;

/**
 * Saída do receptor idempotente: último passo de {@value RotaRoteamento#ID_PG_PARA_NEO}. Grava o
 * {@code eventId} em {@code processed_event} depois que o {@link AplicadorEscrita} terminou sem erro
 * (resultado {@code APLICADO} ou {@code OBSOLETO}: os dois contam como tratados).
 *
 * <p>Evento que falhou (inválido, tradução, Neo4j fora do ar) não chega aqui: a {@code onException}
 * com {@code handled(true)} interrompe a rota antes deste passo, então ele não é registrado e pode
 * ser reprocessado. Por isso não se usa o EIP {@code idempotentConsumer} do Camel, que confirmaria o
 * evento no repositório mesmo depois de uma falha tratada.
 */
final class RegistradorProcessado implements Processor {

    private static final System.Logger LOG = System.getLogger(RegistradorProcessado.class.getName());

    private final RepositorioEventosProcessados processados;

    RegistradorProcessado(RepositorioEventosProcessados processados) {
        this.processados = Objects.requireNonNull(processados, "processados");
    }

    @Override
    public void process(Exchange troca) {
        UUID eventId = VerificadorDuplicata.eventId(troca);
        if (processados.registrar(eventId)) {
            LOG.log(System.Logger.Level.DEBUG, "Evento {0} registrado em processed_event ({1})",
                    eventId, troca.getMessage().getHeader(AplicadorEscrita.HEADER_RESULTADO));
        } else {
            // só ocorre se outro integrador tratou o mesmo evento ao mesmo tempo: sem erro
            LOG.log(System.Logger.Level.INFO, "Evento {0} já estava em processed_event; registro ignorado", eventId);
        }
    }
}
