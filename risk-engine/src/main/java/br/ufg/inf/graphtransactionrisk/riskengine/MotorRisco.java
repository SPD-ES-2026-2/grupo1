package br.ufg.inf.graphtransactionrisk.riskengine;

import br.ufg.inf.graphtransactionrisk.riskengine.regra.RegraCiclo;
import br.ufg.inf.graphtransactionrisk.riskengine.regra.RegraDispositivoCompartilhado;
import br.ufg.inf.graphtransactionrisk.riskengine.regra.RegraDispositivoNovo;
import br.ufg.inf.graphtransactionrisk.riskengine.regra.RegraValorAlto;
import br.ufg.inf.graphtransactionrisk.riskengine.regra.RegraVelocidade;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class MotorRisco {

    public static final Duration TEMPO_LIMITE_PADRAO = Duration.ofMillis(300);
    public static final int LIMITE_REVISAR_PADRAO = 40;
    public static final int LIMITE_BLOQUEAR_PADRAO = 70;
    public static final int SCORE_MAXIMO = 100;
    public static final String TEMPO_ESGOTADO = "TEMPO_ESGOTADO";

    private static final Executor EXECUTOR_PADRAO = Executors.newVirtualThreadPerTaskExecutor();

    private final List<Regra> regras;
    private final Duration tempoLimite;
    private final int limiteRevisar;
    private final int limiteBloquear;
    private final Executor executor;

    public MotorRisco(List<Regra> regras) {
        this(regras, TEMPO_LIMITE_PADRAO, LIMITE_REVISAR_PADRAO, LIMITE_BLOQUEAR_PADRAO, EXECUTOR_PADRAO);
    }

    public MotorRisco(List<Regra> regras, Duration tempoLimite, int limiteRevisar, int limiteBloquear,
            Executor executor) {
        this.regras = List.copyOf(regras);
        this.tempoLimite = Objects.requireNonNull(tempoLimite, "tempoLimite");
        this.executor = Objects.requireNonNull(executor, "executor");
        if (tempoLimite.isNegative() || tempoLimite.isZero()) {
            throw new IllegalArgumentException("tempoLimite deve ser positivo");
        }
        if (limiteRevisar < 0 || limiteRevisar > limiteBloquear || limiteBloquear > SCORE_MAXIMO) {
            throw new IllegalArgumentException("limites devem respeitar 0 <= revisar <= bloquear <= 100");
        }
        this.limiteRevisar = limiteRevisar;
        this.limiteBloquear = limiteBloquear;
    }

    public static MotorRisco padrao(ConsultasGrafo consultas) {
        return new MotorRisco(List.of(
                new RegraVelocidade(consultas),
                new RegraValorAlto(),
                new RegraDispositivoNovo(consultas),
                new RegraDispositivoCompartilhado(consultas),
                new RegraCiclo(consultas)));
    }

    public List<Regra> regras() {
        return regras;
    }

    public AvaliacaoRisco avaliar(Transacao transacao) {
        Objects.requireNonNull(transacao, "transacao");

        List<CompletableFuture<Resultado>> futuros = regras.stream()
                .map(regra -> executar(regra, transacao))
                .toList();
        CompletableFuture.allOf(futuros.toArray(CompletableFuture[]::new)).join();

        int score = 0;
        boolean completa = true;
        List<String> disparadas = new ArrayList<>();
        for (int i = 0; i < regras.size(); i++) {
            switch (futuros.get(i).join()) {
                case DISPAROU -> {
                    Regra regra = regras.get(i);
                    score += regra.peso();
                    disparadas.add(regra.codigo());
                }
                case NAO_CONCLUIDA -> completa = false;
                case NAO_DISPAROU -> {
                }
            }
        }
        score = Math.min(score, SCORE_MAXIMO);

        Decisao decisao = Decisao.paraScore(score, limiteRevisar, limiteBloquear);
        if (!completa) {
            disparadas.add(TEMPO_ESGOTADO);
            if (decisao == Decisao.APROVAR) {
                decisao = Decisao.REVISAR;
            }
        }
        return new AvaliacaoRisco(transacao.id(), score, decisao, disparadas, completa);
    }

    private CompletableFuture<Resultado> executar(Regra regra, Transacao transacao) {
        return CompletableFuture
                .supplyAsync(() -> regra.dispara(transacao) ? Resultado.DISPAROU : Resultado.NAO_DISPAROU, executor)
                .exceptionally(erro -> Resultado.NAO_CONCLUIDA)
                .completeOnTimeout(Resultado.NAO_CONCLUIDA, tempoLimite.toNanos(), TimeUnit.NANOSECONDS);
    }

    private enum Resultado {
        DISPAROU,
        NAO_DISPAROU,
        NAO_CONCLUIDA
    }
}
