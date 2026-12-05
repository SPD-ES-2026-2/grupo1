package br.ufg.inf.graphtransactionrisk.api.dto;

import br.ufg.inf.graphtransactionrisk.api.modelo.Conta;
import br.ufg.inf.graphtransactionrisk.api.modelo.StatusConta;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

public final class ContaDto {

    private ContaDto() { }

    /** {@code id} e {@code clienteId} são opcionais; sem {@code status}, a conta nasce ATIVA. */
    public record Requisicao(String id, @NotBlank String number, StatusConta status, String clienteId) { }

    public record AtualizarStatus(@jakarta.validation.constraints.NotNull StatusConta status) { }

    public record UsoDispositivoRequisicao(@NotBlank String dispositivoId) { }

    public record Resposta(String id, Long pgId, String number, StatusConta status, Instant openedAt) {
        public static Resposta de(Conta c) {
            return new Resposta(c.getId(), c.getPgId(), c.getNumber(), c.getStatus(), c.getOpenedAt());
        }
    }
}
