package br.ufg.inf.graphtransactionrisk.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;

/** Corpo de {@code POST /transactions/evaluate}. {@code id} e {@code momento} são opcionais. */
public record AvaliacaoRequisicao(
        String id,
        @NotBlank String contaOrigemId,
        @NotBlank String contaDestinoId,
        @NotNull @DecimalMin(value = "0.00", inclusive = false) BigDecimal valor,
        String moeda,
        Instant momento,
        String canal,
        String dispositivoId) {
}
