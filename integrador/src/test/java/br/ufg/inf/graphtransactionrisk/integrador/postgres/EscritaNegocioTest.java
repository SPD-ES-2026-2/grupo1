package br.ufg.inf.graphtransactionrisk.integrador.postgres;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.ufg.inf.graphtransactionrisk.integrador.mapeamento.MapeadorIds.ResultadoAplicacao;
import br.ufg.inf.graphtransactionrisk.integrador.postgres.EscritaNegocio.Acao;
import br.ufg.inf.graphtransactionrisk.integrador.postgres.EscritaNegocio.Referencia;
import java.sql.SQLException;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EscritaNegocioTest {

    private static final Instant T = Instant.parse("2026-11-27T15:10:00Z");
    private static final UUID ID = UUID.randomUUID();

    @Test
    void copia_os_mapas_aceita_valores_nulos_e_mapas_nulos() {
        Map<String, Object> campos = new HashMap<>();
        campos.put("os", null);
        EscritaNegocio e = new EscritaNegocio("Device", Acao.ATUALIZAR, ID, T, campos, null, null);
        campos.put("fingerprint", "x");

        assertEquals(1, e.campos().size(), "cópia defensiva");
        assertNull(e.campos().get("os"));
        assertTrue(e.chaves().isEmpty());
        assertNull(e.endereco());
        assertThrows(UnsupportedOperationException.class, () -> e.campos().put("a", 1));
    }

    @Test
    void valida_obrigatorios_e_nomes_de_coluna() {
        assertThrows(NullPointerException.class, () -> new EscritaNegocio(null, Acao.INSERIR, ID, T, null, null, null));
        assertThrows(NullPointerException.class, () -> new EscritaNegocio("Device", null, ID, T, null, null, null));
        assertThrows(NullPointerException.class, () -> new EscritaNegocio("Device", Acao.INSERIR, ID, null, null, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> new EscritaNegocio("Device", Acao.INSERIR, null, T, null, null, null));
        assertDoesNotThrow(() -> new EscritaNegocio("AccountDevice", Acao.INSERIR, null, T, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> new EscritaNegocio("Device", Acao.INSERIR, ID, T,
                Map.of("os; DROP TABLE device", "x"), null, null));
        assertThrows(IllegalArgumentException.class, () -> new EscritaNegocio("Customer", Acao.INSERIR, ID, T,
                null, null, Map.of("Street", "x")));
        assertThrows(NullPointerException.class, () -> new Referencia(null, ID));
        assertThrows(NullPointerException.class, () -> new Referencia("Account", null));
    }

    @Test
    void resultado_e_excecoes() {
        assertThrows(NullPointerException.class, () -> new EscritorNegocio.Resultado(null, 1L));
        assertNull(new EscritorNegocio.Resultado(ResultadoAplicacao.OBSOLETO, null).pgId());

        EntidadeNaoSincronizadaException pai = new EntidadeNaoSincronizadaException("Customer", ID, "pai de Account");
        assertEquals("Customer", pai.entityType());
        assertEquals(ID, pai.id());
        assertTrue(pai.getMessage().contains("ainda não foi sincronizado"), pai.getMessage());

        RestricaoNegocioException restricao = new RestricaoNegocioException("duplicado",
                new SQLException("duplicate key", "23505"));
        assertEquals("23505", restricao.sqlState());
        assertEquals("x", new NegocioException("x").getMessage());
    }
}
