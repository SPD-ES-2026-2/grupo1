package br.ufg.inf.graphtransactionrisk.riskengine.regra;

import br.ufg.inf.graphtransactionrisk.riskengine.Regra;
import br.ufg.inf.graphtransactionrisk.riskengine.Transacao;

import java.math.BigDecimal;
import java.util.Objects;

public class RegraValorAlto implements Regra {

    public static final String CODIGO = "VALOR_ALTO";
    public static final int PESO = 30;
    public static final BigDecimal LIMITE_PADRAO = new BigDecimal("5000.00");

    private final BigDecimal limite;

    public RegraValorAlto() {
        this(LIMITE_PADRAO);
    }

    public RegraValorAlto(BigDecimal limite) {
        this.limite = Objects.requireNonNull(limite, "limite");
    }

    @Override
    public String codigo() {
        return CODIGO;
    }

    @Override
    public int peso() {
        return PESO;
    }

    @Override
    public boolean dispara(Transacao transacao) {
        return transacao.valor().compareTo(limite) >= 0;
    }
}
