package br.ufg.inf.graphtransactionrisk.integrador.canonico;

import java.time.Instant;
import java.util.UUID;

/**
 * Conta no modelo canônico (docs/modelo-canonico.md). {@code status} é {@code ATIVA},
 * {@code BLOQUEADA} ou {@code ENCERRADA}. Em remoções, só {@code id} vem preenchido.
 */
public record Account(UUID id, UUID customerId, String number, String status, Instant openedAt) {
}
