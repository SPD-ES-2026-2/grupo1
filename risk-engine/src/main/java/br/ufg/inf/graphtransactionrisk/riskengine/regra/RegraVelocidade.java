package br.ufg.inf.graphtransactionrisk.riskengine.regra;

import br.ufg.inf.graphtransactionrisk.riskengine.ConsultasGrafo;
import br.ufg.inf.graphtransactionrisk.riskengine.Regra;
import br.ufg.inf.graphtransactionrisk.riskengine.Transacao;

import java.time.Duration;
import java.util.Objects;

public class RegraVelocidade implements Regra {

    public static final String CODIGO = "VELOCIDADE";
    public static final int PESO = 25;
    public static final Duration JANELA_PADRAO = Duration.ofHours(1);
    public static final long MINIMO_PADRAO = 5;

    private final ConsultasGrafo consultas;
    private final Duration janela;
    private final long minimo;

    public RegraVelocidade(ConsultasGrafo consultas) {
        this(consultas, JANELA_PADRAO, MINIMO_PADRAO);
    }

    public RegraVelocidade(ConsultasGrafo consultas, Duration janela, long minimo) {
        this.consultas = Objects.requireNonNull(consultas, "consultas");
        this.janela = Objects.requireNonNull(janela, "janela");
        this.minimo = minimo;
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
        long enviadas = consultas.transacoesEnviadas(
                transacao.contaOrigemId(), transacao.momento().minus(janela), transacao.momento());
        return enviadas >= minimo;
    }
}
