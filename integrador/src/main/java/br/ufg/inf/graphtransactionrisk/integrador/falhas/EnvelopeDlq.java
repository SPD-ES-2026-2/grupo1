package br.ufg.inf.graphtransactionrisk.integrador.falhas;

import com.google.gson.JsonObject;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Mensagem publicada em {@code spd.dlq} quando um evento entra na dead-letter. O {@code evento} vai
 * como <em>string</em> (o JSON original, sem reinterpretar), porque pode ser justamente um JSON
 * malformado. Campos desconhecidos ficam {@code null} no JSON.
 *
 * @param dlqId      id da linha em {@code integracao.dead_letter}; {@code null} se a gravação falhou
 * @param tentativas tentativas feitas antes de desistir (1 + retentativas)
 * @param falhouEm   momento em que o evento foi para a DLQ
 */
public record EnvelopeDlq(Long dlqId, String canal, UUID eventId, String eventType, String entityType,
                          StatusDeadLetter status, String erro, int tentativas, Instant falhouEm, String evento) {

    public EnvelopeDlq {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(falhouEm, "falhouEm");
    }

    /** JSON compacto, na ordem dos campos do record. */
    public String paraJson() {
        JsonObject json = new JsonObject();
        json.addProperty("dlqId", dlqId);
        json.addProperty("canal", canal);
        json.addProperty("eventId", eventId == null ? null : eventId.toString());
        json.addProperty("eventType", eventType);
        json.addProperty("entityType", entityType);
        json.addProperty("status", status.name());
        json.addProperty("erro", erro);
        json.addProperty("tentativas", tentativas);
        json.addProperty("falhouEm", falhouEm.toString());
        json.addProperty("evento", evento);
        return json.toString();
    }
}
