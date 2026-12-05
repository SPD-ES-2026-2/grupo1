package br.ufg.inf.graphtransactionrisk.api.dto;

import br.ufg.inf.graphtransactionrisk.api.modelo.Decisao;
import br.ufg.inf.graphtransactionrisk.riskengine.AvaliacaoRisco;
import java.util.List;

/** Decisão, score e códigos das regras acionadas. {@code completa=false} indica tempo esgotado. */
public record AvaliacaoResposta(
        String transacaoId,
        int score,
        Decisao decisao,
        List<String> regras,
        boolean completa) {

    public static AvaliacaoResposta de(AvaliacaoRisco avaliacao) {
        return new AvaliacaoResposta(avaliacao.transacaoId(), avaliacao.score(),
                Decisao.valueOf(avaliacao.decisao().name()), avaliacao.regras(), avaliacao.completa());
    }
}
