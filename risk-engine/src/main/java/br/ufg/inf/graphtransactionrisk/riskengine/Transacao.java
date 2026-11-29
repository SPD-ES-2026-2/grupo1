package br.ufg.inf.graphtransactionrisk.riskengine;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

public record Transacao(
        String id,
        String contaOrigemId,
        String contaDestinoId,
        BigDecimal valor,
        String moeda,
        Instant momento,
        String canal,
        String dispositivoId) {

    public Transacao {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(contaOrigemId, "contaOrigemId");
        Objects.requireNonNull(contaDestinoId, "contaDestinoId");
        Objects.requireNonNull(valor, "valor");
        Objects.requireNonNull(momento, "momento");
    }
}
