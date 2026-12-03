package br.ufg.inf.graphtransactionrisk.integrador.massa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.ufg.inf.graphtransactionrisk.integrador.massa.DadosMassa.Conta;
import br.ufg.inf.graphtransactionrisk.integrador.massa.DadosMassa.Transacao;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GeradorMassaTest {

    private static final Instant BASE = Instant.parse("2026-11-30T12:00:00Z");
    private static final Duration SETE_DIAS = Duration.ofDays(7);

    private final DadosMassa dados = GeradorMassa.gerar(GeradorMassa.SEMENTE_PADRAO, BASE);

    @Test
    void mesma_semente_e_mesma_base_geram_os_mesmos_dados() {
        assertEquals(dados, GeradorMassa.gerar(GeradorMassa.SEMENTE_PADRAO, BASE));
    }

    @Test
    void ids_canonicos_nao_dependem_do_instante_base() {
        DadosMassa outra = GeradorMassa.gerar(GeradorMassa.SEMENTE_PADRAO, BASE.plus(Duration.ofDays(3)));

        assertEquals(dados.todosOsIds(), outra.todosOsIds());
    }

    @Test
    void chaves_e_campos_unicos_do_banco_nao_se_repetem() {
        assertEquals(dados.clientes().size(), dados.clientes().stream().map(c -> c.documento()).distinct().count());
        assertEquals(dados.contas().size(), dados.contas().stream().map(Conta::numero).distinct().count());
        assertEquals(dados.dispositivos().size(),
                dados.dispositivos().stream().map(d -> d.fingerprint()).distinct().count());
        assertEquals(dados.todosOsIds().size(),
                dados.clientes().size() + dados.contas().size() + dados.dispositivos().size()
                        + dados.transacoes().size());
    }

    @Test
    void campos_cabem_nas_colunas_das_entidades_do_desktop() {
        dados.clientes().forEach(c -> {
            assertTrue(c.documento().length() <= 18);
            assertEquals(2, c.uf().length());
            assertEquals(9, c.cep().length());
            assertTrue(c.numero().length() <= 20);
        });
        dados.contas().forEach(c -> assertTrue(c.numero().length() <= 20));
        dados.dispositivos().forEach(d -> assertTrue(d.os().length() <= 50));
        dados.transacoes().forEach(t -> assertTrue(t.canal().length() <= 30));
    }

    @Test
    void transacoes_sao_validas_e_recentes() {
        Set<String> contas = new HashSet<>();
        dados.contas().forEach(c -> contas.add(c.chave()));

        for (Transacao t : dados.transacoes()) {
            assertTrue(contas.contains(t.origemChave()));
            assertTrue(contas.contains(t.destinoChave()));
            assertFalse(t.origemChave().equals(t.destinoChave()));
            assertTrue(t.valor().signum() > 0);
            assertTrue(t.momento().isBefore(BASE));
            assertTrue(t.momento().isAfter(BASE.minus(Duration.ofDays(10))));
        }
    }

    @Test
    void score_e_decisao_seguem_o_catalogo_de_regras() {
        Map<String, Integer> pesos = new HashMap<>();
        dados.regras().forEach(r -> pesos.put(r.codigo(), r.peso()));

        for (Transacao t : dados.transacoes()) {
            int esperado = Math.min(100, t.regras().stream().mapToInt(pesos::get).sum());
            assertEquals(esperado, t.score());
            String decisao = esperado >= 70 ? "BLOQUEAR" : esperado >= 40 ? "REVISAR" : "APROVAR";
            assertEquals(decisao, t.decisao());
        }
    }

    @Test
    void ha_transacoes_nas_tres_decisoes() {
        Set<String> decisoes = new HashSet<>();
        dados.transacoes().forEach(t -> decisoes.add(t.decisao()));

        assertEquals(Set.of("APROVAR", "REVISAR", "BLOQUEAR"), decisoes);
    }

    @Test
    void valor_alto_so_aparece_em_transacoes_a_partir_de_5000() {
        for (Transacao t : dados.transacoes()) {
            assertEquals(t.valor().compareTo(new BigDecimal("5000.00")) >= 0, t.regras().contains("VALOR_ALTO"));
        }
    }

    @Test
    void anel_de_dispositivo_compartilhado_tem_quatro_contas_no_mesmo_dispositivo() {
        List<String> grupo = dados.aneis().get(GeradorMassa.ANEL_DISPOSITIVO_COMPARTILHADO);
        Set<String> dispositivos = new HashSet<>();
        dados.usos().stream().filter(u -> grupo.contains(u.contaChave()))
                .forEach(u -> dispositivos.add(u.dispositivoChave()));

        assertEquals(4, grupo.size());
        assertEquals(1, dispositivos.size());
    }

    @Test
    void dispositivos_compartilhados_sao_so_os_dos_aneis() {
        Map<String, Set<String>> contasPorDispositivo = new HashMap<>();
        dados.usos().forEach(u ->
                contasPorDispositivo.computeIfAbsent(u.dispositivoChave(), k -> new HashSet<>()).add(u.contaChave()));

        long compartilhados = contasPorDispositivo.values().stream().filter(c -> c.size() >= 2).count();

        assertEquals(2, compartilhados);
    }

    @Test
    void ha_um_ciclo_de_tres_e_um_de_cinco_contas_na_janela_de_sete_dias() {
        assertTrue(temCiclo(grafo(dados.transacoes(), null), 3));
        assertTrue(temCiclo(grafo(dados.transacoes(), null), 5));
        assertFalse(temCiclo(grafo(dados.transacoes(), null), 4));
    }

    @Test
    void contas_normais_nao_formam_ciclos() {
        Set<String> normais = new HashSet<>(dados.aneis().get(GeradorMassa.ANEL_NORMAIS));
        Map<String, Set<String>> grafoNormais = grafo(dados.transacoes(), normais);

        for (int tamanho = 2; tamanho <= normais.size(); tamanho++) {
            assertFalse(temCiclo(grafoNormais, tamanho));
        }
    }

    @Test
    void so_a_conta_laranja_recebe_de_cinco_ou_mais_origens_e_repassa_quase_tudo() {
        Instant desde = BASE.minus(SETE_DIAS);
        Map<String, Set<String>> origens = new HashMap<>();
        Map<String, BigDecimal> entrada = new HashMap<>();
        Map<String, BigDecimal> saida = new HashMap<>();
        for (Transacao t : dados.transacoes()) {
            if (t.momento().isBefore(desde)) {
                continue;
            }
            origens.computeIfAbsent(t.destinoChave(), k -> new HashSet<>()).add(t.origemChave());
            entrada.merge(t.destinoChave(), t.valor(), BigDecimal::add);
            saida.merge(t.origemChave(), t.valor(), BigDecimal::add);
        }

        List<String> suspeitas = new ArrayList<>();
        origens.forEach((conta, de) -> {
            BigDecimal recebido = entrada.get(conta);
            BigDecimal enviado = saida.getOrDefault(conta, BigDecimal.ZERO);
            if (de.size() >= 5 && enviado.doubleValue() / recebido.doubleValue() >= 0.8) {
                suspeitas.add(conta);
            }
        });

        assertEquals(List.of(dados.aneis().get(GeradorMassa.ANEL_CONTA_LARANJA).get(0)), suspeitas);
        assertEquals(6, origens.get(suspeitas.get(0)).size());
    }

    @Test
    void nenhuma_conta_chega_ao_minimo_da_regra_de_velocidade() {
        Map<String, List<Instant>> porOrigem = new HashMap<>();
        dados.transacoes().forEach(t ->
                porOrigem.computeIfAbsent(t.origemChave(), k -> new ArrayList<>()).add(t.momento()));

        for (List<Instant> momentos : porOrigem.values()) {
            for (Instant inicio : momentos) {
                long naJanela = momentos.stream()
                        .filter(m -> !m.isBefore(inicio) && m.isBefore(inicio.plus(Duration.ofHours(1)))).count();
                assertTrue(naJanela < 5);
            }
        }
    }

    // --- auxiliares ---

    /** Arestas origem → destino das transações dos últimos 7 dias, opcionalmente restritas a um conjunto de contas. */
    private static Map<String, Set<String>> grafo(List<Transacao> transacoes, Set<String> somente) {
        Instant desde = BASE.minus(SETE_DIAS);
        Map<String, Set<String>> arestas = new HashMap<>();
        for (Transacao t : transacoes) {
            boolean dentro = somente == null || (somente.contains(t.origemChave()) && somente.contains(t.destinoChave()));
            if (dentro && !t.momento().isBefore(desde)) {
                arestas.computeIfAbsent(t.origemChave(), k -> new HashSet<>()).add(t.destinoChave());
            }
        }
        return arestas;
    }

    /** Existe ciclo simples com exatamente {@code tamanho} contas? */
    private static boolean temCiclo(Map<String, Set<String>> grafo, int tamanho) {
        for (String inicio : grafo.keySet()) {
            if (buscar(grafo, inicio, inicio, new ArrayList<>(List.of(inicio)), tamanho)) {
                return true;
            }
        }
        return false;
    }

    private static boolean buscar(Map<String, Set<String>> grafo, String inicio, String atual,
                                  List<String> caminho, int tamanho) {
        for (String proximo : grafo.getOrDefault(atual, Set.of())) {
            if (caminho.size() == tamanho) {
                if (proximo.equals(inicio)) {
                    return true;
                }
                continue;
            }
            if (!caminho.contains(proximo)) {
                caminho.add(proximo);
                boolean achou = buscar(grafo, inicio, proximo, caminho, tamanho);
                caminho.remove(caminho.size() - 1);
                if (achou) {
                    return true;
                }
            }
        }
        return false;
    }
}
