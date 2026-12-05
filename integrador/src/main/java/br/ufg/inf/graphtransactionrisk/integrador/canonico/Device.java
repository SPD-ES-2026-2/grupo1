package br.ufg.inf.graphtransactionrisk.integrador.canonico;

import java.time.Instant;
import java.util.UUID;

/** Dispositivo no modelo canônico (docs/modelo-canonico.md); {@code os} é opcional. */
public record Device(UUID id, String fingerprint, String os, Instant firstSeenAt) {
}
