package br.ufg.inf.graphtransactionrisk.riskengine;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MotorRiscoTest {

    private static final Transacao TRANSACAO = Transacoes.padrao();

    @Test
    void aprovaQuandoNenhumaRegraDispara() {
        MotorRisco motor = new MotorRisco(List.of(regra("A", 30, false), regra("B", 40, false)));

        AvaliacaoRisco avaliacao = motor.avaliar(TRANSACAO);

        assertEquals("tx-1", avaliacao.transacaoId());
        assertEquals(0, avaliacao.score());
        assertEquals(Decisao.APROVAR, avaliacao.decisao());
        assertEquals(List.of(), avaliacao.regras());
        assertTrue(avaliacao.completa());
    }

    @Test
    void somaOsPesosDasRegrasQueDisparam() {
        MotorRisco motor = new MotorRisco(List.of(
                regra("A", 30, true), regra("B", 25, false), regra("C", 20, true)));

        AvaliacaoRisco avaliacao = motor.avaliar(TRANSACAO);

        assertEquals(50, avaliacao.score());
        assertEquals(Decisao.REVISAR, avaliacao.decisao());
        assertEquals(List.of("A", "C"), avaliacao.regras());
    }

    @Test
    void bloqueiaQuandoScoreAtingeOLimite() {
        MotorRisco motor = new MotorRisco(List.of(regra("A", 40, true), regra("B", 30, true)));

        AvaliacaoRisco avaliacao = motor.avaliar(TRANSACAO);

        assertEquals(70, avaliacao.score());
        assertEquals(Decisao.BLOQUEAR, avaliacao.decisao());
    }

    @Test
    void limitaScoreEmCem() {
        MotorRisco motor = new MotorRisco(List.of(
                regra("A", 40, true), regra("B", 40, true), regra("C", 40, true)));

        assertEquals(100, motor.avaliar(TRANSACAO).score());
    }

    @Test
    void revisaQuandoRegraNaoTerminaNoTempoLimite() {
        CountDownLatch liberar = new CountDownLatch(1);
        MotorRisco motor = new MotorRisco(
                List.of(regra("A", 30, true), regraBloqueada("LENTA", 40, liberar)),
                Duration.ofMillis(100), 40, 70, Executors.newVirtualThreadPerTaskExecutor());

        long inicio = System.nanoTime();
        AvaliacaoRisco avaliacao = motor.avaliar(TRANSACAO);
        long decorridoMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - inicio);
        liberar.countDown();

        assertTrue(decorridoMs < 1000, "avaliação levou " + decorridoMs + " ms");
        assertEquals(30, avaliacao.score());
        assertEquals(Decisao.REVISAR, avaliacao.decisao());
        assertEquals(List.of("A", MotorRisco.TEMPO_ESGOTADO), avaliacao.regras());
        assertFalse(avaliacao.completa());
    }

    @Test
    void mantemBloqueioQuandoScoreParcialJaBloqueia() {
        CountDownLatch liberar = new CountDownLatch(1);
        MotorRisco motor = new MotorRisco(
                List.of(regra("A", 40, true), regra("B", 30, true), regraBloqueada("LENTA", 20, liberar)),
                Duration.ofMillis(100), 40, 70, Executors.newVirtualThreadPerTaskExecutor());

        AvaliacaoRisco avaliacao = motor.avaliar(TRANSACAO);
        liberar.countDown();

        assertEquals(70, avaliacao.score());
        assertEquals(Decisao.BLOQUEAR, avaliacao.decisao());
        assertFalse(avaliacao.completa());
    }

    @Test
    void revisaQuandoRegraFalha() {
        Regra comErro = new RegraFixa("ERRO", 10, () -> {
            throw new IllegalStateException("neo4j indisponível");
        });
        MotorRisco motor = new MotorRisco(List.of(comErro));

        AvaliacaoRisco avaliacao = motor.avaliar(TRANSACAO);

        assertEquals(0, avaliacao.score());
        assertEquals(Decisao.REVISAR, avaliacao.decisao());
        assertEquals(List.of(MotorRisco.TEMPO_ESGOTADO), avaliacao.regras());
        assertFalse(avaliacao.completa());
    }

    @Test
    void padraoUsaAsCincoRegrasDoCatalogo() {
        MotorRisco motor = MotorRisco.padrao(new ConsultasGrafoFake());

        List<String> codigos = motor.regras().stream().map(Regra::codigo).toList();

        assertEquals(List.of("VELOCIDADE", "VALOR_ALTO", "DISPOSITIVO_NOVO", "DISPOSITIVO_COMPARTILHADO", "CICLO"),
                codigos);
    }

    @Test
    void padraoAvaliaTransacaoDeAltoRiscoComoBloqueio() {
        ConsultasGrafoFake consultas = new ConsultasGrafoFake();
        consultas.existeCaminho = true;
        MotorRisco motor = MotorRisco.padrao(consultas);
        consultas.primeiroUsoDispositivo = Transacoes.MOMENTO.minus(Duration.ofDays(30));

        AvaliacaoRisco avaliacao = motor.avaliar(Transacoes.comValor("8000.00"));

        assertEquals(70, avaliacao.score());
        assertEquals(Decisao.BLOQUEAR, avaliacao.decisao());
        assertEquals(List.of("VALOR_ALTO", "CICLO"), avaliacao.regras());
        assertTrue(avaliacao.completa());
    }

    @Test
    void rejeitaLimitesInvalidos() {
        List<Regra> regras = List.of();
        assertThrows(IllegalArgumentException.class,
                () -> new MotorRisco(regras, Duration.ofMillis(300), 80, 70, Runnable::run));
        assertThrows(IllegalArgumentException.class,
                () -> new MotorRisco(regras, Duration.ZERO, 40, 70, Runnable::run));
    }

    private static Regra regra(String codigo, int peso, boolean dispara) {
        return new RegraFixa(codigo, peso, () -> dispara);
    }

    private static Regra regraBloqueada(String codigo, int peso, CountDownLatch liberar) {
        return new RegraFixa(codigo, peso, () -> {
            try {
                liberar.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return true;
        });
    }

    private interface Resultado {
        boolean obter();
    }

    private record RegraFixa(String codigo, int peso, Resultado resultado) implements Regra {

        @Override
        public boolean dispara(Transacao transacao) {
            return resultado.obter();
        }
    }
}
