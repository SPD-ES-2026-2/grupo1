package br.ufg.inf.graphtransactionrisk.riskengine.regra;

import br.ufg.inf.graphtransactionrisk.riskengine.ConsultasGrafo;
import br.ufg.inf.graphtransactionrisk.riskengine.Regra;
import br.ufg.inf.graphtransactionrisk.riskengine.Transacao;

import java.time.Duration;
import java.util.Objects;

public class RegraCiclo implements Regra {

    public static final String CODIGO = "CICLO";
    public static final int PESO = 40;
    public static final Duration JANELA_PADRAO = Duration.ofDays(7);
    public static final int MIN_CONTAS_PADRAO = 3;
    public static final int MAX_CONTAS_PADRAO = 5;

    private final ConsultasGrafo consultas;
    private final Duration janela;
    private final int minContas;
    private final int maxContas;

    public RegraCiclo(ConsultasGrafo consultas) {
        this(consultas, JANELA_PADRAO, MIN_CONTAS_PADRAO, MAX_CONTAS_PADRAO);
    }

    public RegraCiclo(ConsultasGrafo consultas, Duration janela, int minContas, int maxContas) {
        this.consultas = Objects.requireNonNull(consultas, "consultas");
        this.janela = Objects.requireNonNull(janela, "janela");
        if (minContas < 2 || minContas > maxContas) {
            throw new IllegalArgumentException("deve valer 2 <= minContas <= maxContas");
        }
        this.minContas = minContas;
        this.maxContas = maxContas;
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
        if (transacao.contaOrigemId().equals(transacao.contaDestinoId())) {
            return false;
        }
        // A transação avaliada fecha o ciclo, então o caminho de volta tem uma transferência a menos que o número de contas.
        return consultas.existeCaminho(
                transacao.contaDestinoId(),
                transacao.contaOrigemId(),
                transacao.momento().minus(janela),
                minContas - 1,
                maxContas - 1);
    }
}
