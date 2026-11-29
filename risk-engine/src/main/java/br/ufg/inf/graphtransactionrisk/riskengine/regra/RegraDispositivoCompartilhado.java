package br.ufg.inf.graphtransactionrisk.riskengine.regra;

import br.ufg.inf.graphtransactionrisk.riskengine.ConsultasGrafo;
import br.ufg.inf.graphtransactionrisk.riskengine.Regra;
import br.ufg.inf.graphtransactionrisk.riskengine.Transacao;

import java.util.Objects;

public class RegraDispositivoCompartilhado implements Regra {

    public static final String CODIGO = "DISPOSITIVO_COMPARTILHADO";
    public static final int PESO = 25;
    public static final long MINIMO_OUTRAS_CONTAS_PADRAO = 2;

    private final ConsultasGrafo consultas;
    private final long minimoOutrasContas;

    public RegraDispositivoCompartilhado(ConsultasGrafo consultas) {
        this(consultas, MINIMO_OUTRAS_CONTAS_PADRAO);
    }

    public RegraDispositivoCompartilhado(ConsultasGrafo consultas, long minimoOutrasContas) {
        this.consultas = Objects.requireNonNull(consultas, "consultas");
        this.minimoOutrasContas = minimoOutrasContas;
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
        long outrasContas = consultas.outrasContasNoDispositivo(
                transacao.contaOrigemId(), transacao.dispositivoId());
        return outrasContas >= minimoOutrasContas;
    }
}
