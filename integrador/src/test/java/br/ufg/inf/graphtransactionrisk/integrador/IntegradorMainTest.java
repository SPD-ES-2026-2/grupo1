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
import br.ufg.inf.graphtransactionrisk.integrador.idempotencia.RepositorioEventosProcessados;
import br.ufg.inf.graphtransactionrisk.integrador.idempotencia.RepositorioEventosProcessadosJdbc;
import br.ufg.inf.graphtransactionrisk.integrador.mapeamento.MapeadorIds;
import br.ufg.inf.graphtransactionrisk.integrador.mapeamento.MapeadorIdsJdbc;
import br.ufg.inf.graphtransactionrisk.integrador.massa.ConfiguracaoMassa;
import br.ufg.inf.graphtransactionrisk.integrador.neo4j.EscritorNeo4j;
import br.ufg.inf.graphtransactionrisk.integrador.roteamento.RotaRoteamento;
import br.ufg.inf.graphtransactionrisk.integrador.traducao.Tradutores;
import java.util.List;
import org.apache.camel.CamelContext;
import org.apache.camel.impl.DefaultCamelContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.neo4j.driver.exceptions.ServiceUnavailableException;

class IntegradorMainTest {

    private final CamelContext camel = new DefaultCamelContext();
    private final EscutaRedis escuta = mock(EscutaRedis.class);
    private final EscritorNeo4j escritor = mock(EscritorNeo4j.class);
    private final MapeadorIdsJdbc mapeador = mock(MapeadorIdsJdbc.class);
    private final RepositorioEventosProcessadosJdbc processados = mock(RepositorioEventosProcessadosJdbc.class);
    private final RotaRoteamento rotas = new RotaRoteamento(Tradutores.doDesktop(), mock(MapeadorIds.class), escritor,
            mock(RepositorioEventosProcessados.class));

    @AfterEach
    void fechar() throws Exception {
        camel.close();
    }

    @Test
    void iniciar_sobe_as_rotas_e_depois_a_escuta() throws Exception {
        IntegradorMain.iniciar(camel, rotas, escuta);

        assertTrue(camel.isStarted());
        assertTrue(camel.getRouteController().getRouteStatus(RotaRoteamento.ID_ENTRADA).isStarted());
        assertTrue(camel.getRouteController().getRouteStatus(RotaRoteamento.ID_PG_PARA_NEO).isStarted());
        verify(escuta).start();
    }

    @Test
    void falha_no_start_da_escuta_e_propagada() {
        IllegalStateException falha = new IllegalStateException("Redis fora do ar");
        doThrow(falha).when(escuta).start();

        assertSame(falha, assertThrows(IllegalStateException.class, () -> IntegradorMain.iniciar(camel, rotas, escuta)));
    }

    @Test
    void encerrar_fecha_a_escuta_o_camel_o_neo4j_o_mapeador_e_os_processados_mesmo_se_a_escuta_falhar()
            throws Exception {
        IntegradorMain.iniciar(camel, rotas, escuta);
        doThrow(new IllegalStateException("falha ao fechar")).when(escuta).close();

        assertDoesNotThrow(() -> IntegradorMain.encerrar(escuta, camel, escritor, mapeador, processados));

        verify(escuta).close();
        assertTrue(camel.isStopped());
        verify(escritor).close();
        verify(mapeador).close();
        verify(processados).close();
    }

    @Test
    void encerrar_registra_falha_ao_fechar_o_neo4j_sem_propagar() throws Exception {
        camel.start();
        doThrow(new IllegalStateException("driver já fechado")).when(escritor).close();

        assertDoesNotThrow(() -> IntegradorMain.encerrar(null, camel, escritor, mapeador, processados));
        assertTrue(camel.isStopped());
        verify(mapeador).close();
        verify(processados).close();
    }

    @Test
    void encerrar_registra_falha_ao_fechar_o_mapeador_sem_propagar() throws Exception {
        camel.start();
        doThrow(new IllegalStateException("falha ao fechar")).when(mapeador).close();

        assertDoesNotThrow(() -> IntegradorMain.encerrar(null, camel, escritor, mapeador, processados));
        assertTrue(camel.isStopped());
        verify(escritor).close();
        verify(processados).close();
    }

    @Test
    void encerrar_registra_falha_ao_fechar_os_processados_sem_propagar() throws Exception {
        camel.start();
        doThrow(new IllegalStateException("falha ao fechar")).when(processados).close();

        assertDoesNotThrow(() -> IntegradorMain.encerrar(null, camel, escritor, mapeador, processados));
        assertTrue(camel.isStopped());
        verify(escritor).close();
        verify(mapeador).close();
    }

    @Test
    void encerrar_sem_escuta_escritor_nem_mapeador_fecha_so_o_camel() throws Exception {
        camel.start();

        IntegradorMain.encerrar(null, camel, null, null, null);

        assertTrue(camel.isStopped());
    }

    @Test
    void montar_falha_cedo_quando_o_neo4j_nao_responde() {
        // portas 1 em localhost: conexão recusada, sem depender de serviço externo
        ConfiguracaoMassa semServicos = new ConfiguracaoMassa("jdbc:postgresql://127.0.0.1:1/risco", "risco", "x",
                "bolt://127.0.0.1:1", "neo4j", "x");

        assertThrows(ServiceUnavailableException.class, () -> IntegradorMain.montar(semServicos));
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
