package br.ufg.inf.graphtransactionrisk.common.evento;

import com.google.gson.annotations.SerializedName;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Evento de operação CRUD: o envelope descrito em docs/esquema-eventos.md.
 *
 * <p>Eventos do desktop ({@link Source#DESKTOP}) trazem o ID do PostgreSQL em {@code payload.pgId};
 * eventos da API ({@link Source#API}) trazem o UUID canônico em {@code payload.canonicalId}.
 */
public record CrudOperation(
        UUID eventId,
        String eventType,
        String entityType,
        int schemaVersion,
        Instant occurredAt,
        Source source,
        UUID correlationId,
        Payload payload) {

    public static final int SCHEMA_VERSION = 1;

    /** Origem do evento; serializada em minúsculas ({@code "desktop"}, {@code "api"}). */
    public enum Source {
        @SerializedName("desktop") DESKTOP,
        @SerializedName("api") API
    }

    /**
     * Conteúdo do evento.
     *
     * @param pgId        ID no PostgreSQL (eventos do desktop; ausente em {@code account_device.*})
     * @param canonicalId UUID canônico (eventos da API)
     * @param data        campos da entidade; vazio em eventos de exclusão
     */
    public record Payload(Long pgId, String canonicalId, Map<String, Object> data) {
        public Payload {
            data = data == null ? Map.of() : data;
        }
    }

    public CrudOperation {
        exigir(eventId != null, "eventId");
        exigir(eventType != null && !eventType.isBlank(), "eventType");
        exigir(entityType != null && !entityType.isBlank(), "entityType");
        exigir(occurredAt != null, "occurredAt");
        exigir(source != null, "source");
        exigir(correlationId != null, "correlationId");
        exigir(payload != null, "payload");
    }

    /** Evento do desktop com eventId, data e correlationId novos. */
    public static CrudOperation doDesktop(String eventType, String entityType, Number pgId,
                                          Map<String, Object> data) {
        return doDesktop(UUID.randomUUID(), Instant.now(), eventType, entityType, pgId, data);
    }

    /** Evento do desktop preservando eventId e data já gerados (ex.: pelo repositório genérico). */
    public static CrudOperation doDesktop(UUID eventId, Instant occurredAt, String eventType,
                                          String entityType, Number pgId, Map<String, Object> data) {
        return new CrudOperation(eventId, eventType, entityType, SCHEMA_VERSION, occurredAt,
                Source.DESKTOP, UUID.randomUUID(),
                new Payload(pgId == null ? null : pgId.longValue(), null, data));
    }

    /** Evento da API (por exemplo, {@code transaction.decided}); o UUID canônico identifica a entidade. */
    public static CrudOperation daApi(String eventType, String entityType, String canonicalId,
                                      UUID correlationId, Map<String, Object> data) {
        return new CrudOperation(UUID.randomUUID(), eventType, entityType, SCHEMA_VERSION,
                Instant.now(), Source.API, correlationId, new Payload(null, canonicalId, data));
    }

    private static void exigir(boolean condicao, String campo) {
        if (!condicao) {
            throw new IllegalArgumentException("Campo obrigatório ausente ou inválido: " + campo);
        }
    }
}