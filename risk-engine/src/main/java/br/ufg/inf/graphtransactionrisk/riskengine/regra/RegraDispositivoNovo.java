package br.ufg.inf.graphtransactionrisk.riskengine.regra;

import br.ufg.inf.graphtransactionrisk.riskengine.ConsultasGrafo;
import br.ufg.inf.graphtransactionrisk.riskengine.Regra;
import br.ufg.inf.graphtransactionrisk.riskengine.Transacao;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public class RegraDispositivoNovo implements Regra {

    public static final String CODIGO = "DISPOSITIVO_NOVO";
    public static final int PESO = 20;
    public static final Duration JANELA_PADRAO = Duration.ofHours(24);

    private final ConsultasGrafo consultas;
    private final Duration janela;

    public RegraDispositivoNovo(ConsultasGrafo consultas) {
        this(consultas, JANELA_PADRAO);
    }

    public RegraDispositivoNovo(ConsultasGrafo consultas, Duration janela) {
        this.consultas = Objects.requireNonNull(consultas, "consultas");
        this.janela = Objects.requireNonNull(janela, "janela");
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
        if (transacao.dispositivoId() == null) {
            return false;
        }
        Optional<Instant> primeiroUso = consultas.primeiroUsoDispositivo(
                transacao.contaOrigemId(), transacao.dispositivoId());
        return primeiroUso
                .map(uso -> uso.isAfter(transacao.momento().minus(janela)))
                .orElse(true);
    }
}
