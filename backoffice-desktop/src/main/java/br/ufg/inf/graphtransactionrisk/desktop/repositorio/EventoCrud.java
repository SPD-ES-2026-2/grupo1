package br.ufg.inf.graphtransactionrisk.desktop.repositorio;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record EventoCrud(UUID eventId, Instant occurredAt, String tipoEvento, String entidade, Object pgId,
                         Map<String, Object> dados) {

    public static EventoCrud novo(String tipoEvento, String entidade, Object pgId, Map<String, Object> dados) {
        return new EventoCrud(UUID.randomUUID(), Instant.now(), tipoEvento, entidade, pgId, dados);
    }
}
