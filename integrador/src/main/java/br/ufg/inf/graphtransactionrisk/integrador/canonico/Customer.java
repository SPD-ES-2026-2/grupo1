package br.ufg.inf.graphtransactionrisk.integrador.canonico;

import java.time.Instant;
import java.util.UUID;

/** Cliente no modelo canônico (docs/modelo-canonico.md). Em remoções, só {@code id} vem preenchido. */
public record Customer(UUID id, String name, String document, Instant createdAt) {
}
