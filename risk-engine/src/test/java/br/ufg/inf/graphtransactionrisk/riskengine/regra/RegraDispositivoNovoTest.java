package br.ufg.inf.graphtransactionrisk.riskengine.regra;

import br.ufg.inf.graphtransactionrisk.riskengine.ConsultasGrafoFake;
import br.ufg.inf.graphtransactionrisk.riskengine.Transacoes;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegraDispositivoNovoTest {

    private final ConsultasGrafoFake consultas = new ConsultasGrafoFake();
    private final RegraDispositivoNovo regra = new RegraDispositivoNovo(consultas);

    @Test
    void disparaQuandoContaNuncaUsouODispositivo() {
        consultas.primeiroUsoDispositivo = null;

        assertTrue(regra.dispara(Transacoes.padrao()));
        assertEquals("conta-a", consultas.ultimaConta);
    }

    @Test
    void disparaQuandoPrimeiroUsoFoiNasUltimas24Horas() {
        consultas.primeiroUsoDispositivo = Transacoes.MOMENTO.minus(Duration.ofHours(2));

        assertTrue(regra.dispara(Transacoes.padrao()));
    }

    @Test
    void naoDisparaParaDispositivoAntigo() {
        consultas.primeiroUsoDispositivo = Transacoes.MOMENTO.minus(Duration.ofDays(2));

        assertFalse(regra.dispara(Transacoes.padrao()));
    }

    @Test
    void naoDisparaSemDispositivo() {
        assertFalse(regra.dispara(Transacoes.semDispositivo()));
    }

    @Test
    void temCodigoEPesoDoCatalogo() {
        assertEquals("DISPOSITIVO_NOVO", regra.codigo());
        assertEquals(20, regra.peso());
    }
}
