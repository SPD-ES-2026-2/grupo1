package br.ufg.inf.graphtransactionrisk.integrador;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import br.ufg.inf.graphtransactionrisk.integrador.entrada.EscutaRedis;
import br.ufg.inf.graphtransactionrisk.integrador.entrada.RotaEntrada;
import java.util.List;
import org.apache.camel.CamelContext;
import org.apache.camel.impl.DefaultCamelContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class IntegradorMainTest {

    private final CamelContext camel = new DefaultCamelContext();
    private final EscutaRedis escuta = mock(EscutaRedis.class);

    @AfterEach
    void fechar() throws Exception {
        camel.close();
    }

    @Test
    void iniciar_sobe_a_rota_de_entrada_e_depois_a_escuta() throws Exception {
        IntegradorMain.iniciar(camel, escuta);

        assertTrue(camel.isStarted());
        assertTrue(camel.getRouteController().getRouteStatus(RotaEntrada.ID_ROTA).isStarted());
        verify(escuta).start();
    }

    @Test
    void falha_no_start_da_escuta_e_propagada() {
        IllegalStateException falha = new IllegalStateException("Redis fora do ar");
        doThrow(falha).when(escuta).start();

        assertSame(falha, assertThrows(IllegalStateException.class, () -> IntegradorMain.iniciar(camel, escuta)));
    }

    @Test
    void encerrar_fecha_a_escuta_e_o_camel_mesmo_se_a_escuta_falhar() throws Exception {
        IntegradorMain.iniciar(camel, escuta);
        doThrow(new IllegalStateException("falha ao fechar")).when(escuta).close();

        assertDoesNotThrow(() -> IntegradorMain.encerrar(escuta, camel));

        verify(escuta).close();
        assertTrue(camel.isStopped());
    }

    @Test
    void encerrar_sem_escuta_fecha_so_o_camel() throws Exception {
        camel.start();

        IntegradorMain.encerrar(null, camel);

        assertTrue(camel.isStopped());
    }

    @Test
    void uri_do_redis_usa_o_padrao_quando_a_variavel_nao_existe() {
        assertEquals("redis://localhost:6379", IntegradorMain.uriRedis(null));
        assertEquals("redis://localhost:6379", IntegradorMain.uriRedis("  "));
        assertEquals("redis://redis:6379", IntegradorMain.uriRedis("redis://redis:6379"));
    }

    @Test
    void assina_os_canais_do_desktop_e_da_api() {
        assertEquals(List.of("spd.pg.events", "spd.neo.events"), IntegradorMain.CANAIS);
    }
}
