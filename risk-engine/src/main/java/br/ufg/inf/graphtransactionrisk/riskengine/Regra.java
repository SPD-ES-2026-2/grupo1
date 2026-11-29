package br.ufg.inf.graphtransactionrisk.riskengine;

public interface Regra {

    String codigo();

    int peso();

    boolean dispara(Transacao transacao);
}
