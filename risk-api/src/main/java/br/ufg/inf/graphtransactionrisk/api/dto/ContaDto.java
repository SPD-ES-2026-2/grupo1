package br.ufg.inf.graphtransactionrisk.api.dto;

import br.ufg.inf.graphtransactionrisk.api.modelo.Conta;
import br.ufg.inf.graphtransactionrisk.api.modelo.StatusConta;
import java.time.Instant;

public final class ContaDto {

    private ContaDto() { }

    public record Resposta(String id, Long pgId, String number, StatusConta status, Instant openedAt) {
        public static Resposta de(Conta c) {
            return new Resposta(c.getId(), c.getPgId(), c.getNumber(), c.getStatus(), c.getOpenedAt());
        }
    }
}
