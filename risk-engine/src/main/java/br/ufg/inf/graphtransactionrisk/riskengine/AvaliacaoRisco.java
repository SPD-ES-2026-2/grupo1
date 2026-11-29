package br.ufg.inf.graphtransactionrisk.riskengine;

import java.util.List;
import java.util.Objects;

public record AvaliacaoRisco(
        String transacaoId,
        int score,
        Decisao decisao,
        List<String> regras,
        boolean completa) {

    public AvaliacaoRisco {
        Objects.requireNonNull(transacaoId, "transacaoId");
        Objects.requireNonNull(decisao, "decisao");
        regras = List.copyOf(regras);
    }
}
