package br.ufg.inf.graphtransactionrisk.riskengine.regra;

import br.ufg.inf.graphtransactionrisk.riskengine.ConsultasGrafoFake;
import br.ufg.inf.graphtransactionrisk.riskengine.Transacoes;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegraDispositivoCompartilhadoTest {

    private final ConsultasGrafoFake consultas = new ConsultasGrafoFake();
    private final RegraDispositivoCompartilhado regra = new RegraDispositivoCompartilhado(consultas);

    @Test
    void disparaComDuasOutrasContas() {
        consultas.outrasContasNoDispositivo = 2;

        assertTrue(regra.dispara(Transacoes.padrao()));
        assertEquals("conta-a", consultas.ultimaConta);
    }

    @Test
    void naoDisparaComUmaOutraConta() {
        consultas.outrasContasNoDispositivo = 1;

        assertFalse(regra.dispara(Transacoes.padrao()));
    }

    @Test
    void naoDisparaSemDispositivo() {
        consultas.outrasContasNoDispositivo = 10;

        assertFalse(regra.dispara(Transacoes.semDispositivo()));
    }

    @Test
    void temCodigoEPesoDoCatalogo() {
        assertEquals("DISPOSITIVO_COMPARTILHADO", regra.codigo());
        assertEquals(25, regra.peso());
    }
}
