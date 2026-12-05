package br.ufg.inf.graphtransactionrisk.api.dto;

import br.ufg.inf.graphtransactionrisk.api.modelo.Decisao;
import br.ufg.inf.graphtransactionrisk.api.modelo.Transacao;
import java.time.Instant;

public final class TransacaoDto {

    private TransacaoDto() { }

    public record Resposta(String id, Long pgId, Double amount, String currency, Instant timestamp,
            String channel, Integer score, Decisao decision, Instant evaluatedAt,
            String contaOrigemId, String contaDestinoId) {
        public static Resposta de(Transacao t) {
            return new Resposta(t.getId(), t.getPgId(), t.getAmount(), t.getCurrency(), t.getTimestamp(),
                    t.getChannel(), t.getScore(), t.getDecision(), t.getEvaluatedAt(),
                    t.getOrigem() == null ? null : t.getOrigem().getId(),
                    t.getDestino() == null ? null : t.getDestino().getId());
        }
    }
}
