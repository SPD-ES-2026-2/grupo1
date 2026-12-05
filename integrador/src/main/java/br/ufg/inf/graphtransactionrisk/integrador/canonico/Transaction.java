package br.ufg.inf.graphtransactionrisk.integrador.canonico;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Transação no modelo canônico (docs/modelo-canonico.md). {@code amount} é decimal exato (no JSON
 * e no Cypher, texto); {@code deviceId} é opcional.
 */
public record Transaction(UUID id, UUID originAccountId, UUID destinationAccountId, BigDecimal amount,
                          String currency, Instant timestamp, String channel, UUID deviceId) {
}
