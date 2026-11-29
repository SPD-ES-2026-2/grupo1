package br.ufg.inf.graphtransactionrisk.riskengine;

public enum Decisao {
    APROVAR,
    REVISAR,
    BLOQUEAR;

    public static Decisao paraScore(int score, int limiteRevisar, int limiteBloquear) {
        if (score >= limiteBloquear) {
            return BLOQUEAR;
        }
        if (score >= limiteRevisar) {
            return REVISAR;
        }
        return APROVAR;
    }
}
