package br.ufg.inf.graphtransactionrisk.common.evento;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CrudOperationTest {

    private static final UUID EVENT_ID = UUID.fromString("7c9e6679-7425-40de-944b-e07fc1f90ae7");
    private static final Instant AGORA = Instant.parse("2026-11-27T14:03:22Z");

    private static CrudOperation contaCriada() {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("customerPgId", 7L);
        dados.put("number", "0001-23456-7");
        dados.put("status", "ATIVA");
        return CrudOperation.doDesktop(EVENT_ID, AGORA, "account.created", "Account", 42L, dados);
    }

    @Test
    void json_segue_o_envelope_do_esquema_de_eventos() {
        JsonObject json = JsonParser.parseString(JsonEventos.paraJson(contaCriada())).getAsJsonObject();

        assertEquals("7c9e6679-7425-40de-944b-e07fc1f90ae7", json.get("eventId").getAsString());
        assertEquals("account.created", json.get("eventType").getAsString());
        assertEquals("Account", json.get("entityType").getAsString());
        assertEquals(1, json.get("schemaVersion").getAsInt());
        assertEquals("2026-11-27T14:03:22Z", json.get("occurredAt").getAsString());
        assertEquals("desktop", json.get("source").getAsString());
        assertTrue(json.has("correlationId"));

        JsonObject payload = json.getAsJsonObject("payload");
        assertEquals(42, payload.get("pgId").getAsLong());
        assertFalse(payload.has("canonicalId"));
        assertEquals(7, payload.getAsJsonObject("data").get("customerPgId").getAsLong());
        assertEquals("0001-23456-7", payload.getAsJsonObject("data").get("number").getAsString());
    }

    @Test
    void serializa_e_desserializa_sem_perder_dados() {
        CrudOperation original = contaCriada();

        CrudOperation lido = JsonEventos.deJson(JsonEventos.paraJson(original));

        assertEquals(original, lido);
    }

    @Test
    void evento_sem_pgId_omite_o_campo() {
        CrudOperation vinculo = CrudOperation.doDesktop("account_device.unlinked", "AccountDevice", null,
                Map.of("accountPgId", 42L, "devicePgId", 9L));

        JsonObject payload = JsonParser.parseString(JsonEventos.paraJson(vinculo))
                .getAsJsonObject().getAsJsonObject("payload");

        assertFalse(payload.has("pgId"));
    }

    @Test
    void evento_de_exclusao_sem_dados_tem_data_vazio() {
        CrudOperation exclusao = CrudOperation.doDesktop("customer.deleted", "Customer", 7L, null);

        assertTrue(exclusao.payload().data().isEmpty());
    }

    @Test
    void evento_da_api_usa_canonicalId() {
        UUID correlacao = UUID.randomUUID();
        CrudOperation decisao = CrudOperation.daApi("transaction.decided", "RiskDecision",
                "9b2f5c1e-6a3d-4e8b-a1c7-2d4f8e0b1a33", correlacao,
                Map.of("score", 87L, "decision", "BLOQUEAR"));

        JsonObject json = JsonParser.parseString(JsonEventos.paraJson(decisao)).getAsJsonObject();

        assertEquals("api", json.get("source").getAsString());
        assertEquals(correlacao.toString(), json.get("correlationId").getAsString());
        assertEquals("9b2f5c1e-6a3d-4e8b-a1c7-2d4f8e0b1a33",
                json.getAsJsonObject("payload").get("canonicalId").getAsString());
        assertFalse(json.getAsJsonObject("payload").has("pgId"));
    }

    @Test
    void rejeita_evento_sem_tipo() {
        assertThrows(IllegalArgumentException.class,
                () -> CrudOperation.doDesktop(" ", "Account", 1L, Map.of()));
    }
}