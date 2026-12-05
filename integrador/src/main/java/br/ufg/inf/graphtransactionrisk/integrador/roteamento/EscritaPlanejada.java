package br.ufg.inf.graphtransactionrisk.integrador.roteamento;

import br.ufg.inf.graphtransactionrisk.integrador.neo4j.ComandoNeo4j;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * O que um evento traduzido vai gravar no Neo4j. {@code pgId} nulo (AccountDevice) significa
 * escrita sem o controle de ordem por {@code last_occurred_at}.
 */
public record EscritaPlanejada(UUID eventId, String eventType, String entityType, Long pgId,
                               Instant occurredAt, List<ComandoNeo4j> comandos) {

    public EscritaPlanejada {
        comandos = List.copyOf(comandos);
    }
}
