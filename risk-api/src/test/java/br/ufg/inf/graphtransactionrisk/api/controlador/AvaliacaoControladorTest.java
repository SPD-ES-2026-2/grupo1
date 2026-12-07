package br.ufg.inf.graphtransactionrisk.api.controlador;

import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ufg.inf.graphtransactionrisk.api.repositorio.TransacaoRepositorio;
import br.ufg.inf.graphtransactionrisk.riskengine.AvaliacaoRisco;
import br.ufg.inf.graphtransactionrisk.riskengine.Decisao;
import br.ufg.inf.graphtransactionrisk.riskengine.MotorRisco;
import br.ufg.inf.graphtransactionrisk.riskengine.Transacao;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AvaliacaoControlador.class)
@org.springframework.context.annotation.Import(br.ufg.inf.graphtransactionrisk.api.servico.AvaliacaoServico.class)
class AvaliacaoControladorTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private MotorRisco motor;

    @MockitoBean
    private TransacaoRepositorio transacoes;

    @Test
    void devolveDecisaoScoreERegrasAcionadas() throws Exception {
        when(motor.avaliar(org.mockito.ArgumentMatchers.any(Transacao.class)))
                .thenReturn(new AvaliacaoRisco("tx-1", 55, Decisao.REVISAR,
                        List.of("VALOR_ALTO", "VELOCIDADE"), true));

        mvc.perform(post("/transactions/evaluate").contentType(MediaType.APPLICATION_JSON).content("""
                        {"id":"tx-1","contaOrigemId":"a","contaDestinoId":"b","valor":9000.50}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transacaoId").value("tx-1"))
                .andExpect(jsonPath("$.score").value(55))
                .andExpect(jsonPath("$.decisao").value("REVISAR"))
                .andExpect(jsonPath("$.regras[0]").value("VALOR_ALTO"))
                .andExpect(jsonPath("$.completa").value(true))
                .andExpect(header().string("Server-Timing",
                        matchesPattern("motor;dur=\\d+\\.\\d{3}, gravacao;dur=\\d+\\.\\d{3}")));

        verify(transacoes).gravarDecisao(eq("tx-1"), eq(55), eq("REVISAR"));
    }

    @Test
    void serverTimingEmMilissegundosComTresCasas() {
        assertEquals("motor;dur=12.346, gravacao;dur=0.500",
                AvaliacaoControlador.serverTiming(Duration.ofNanos(12_345_678), Duration.ofNanos(500_000)));
    }

    @Test
    void geraIdQuandoNaoInformado() throws Exception {
        when(motor.avaliar(org.mockito.ArgumentMatchers.any(Transacao.class)))
                .thenAnswer(i -> new AvaliacaoRisco(((Transacao) i.getArgument(0)).id(), 0,
                        Decisao.APROVAR, List.of(), true));

        mvc.perform(post("/transactions/evaluate").contentType(MediaType.APPLICATION_JSON).content("""
                        {"contaOrigemId":"a","contaDestinoId":"b","valor":10}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transacaoId").isNotEmpty())
                .andExpect(jsonPath("$.decisao").value("APROVAR"));
    }

    @Test
    void rejeitaRequisicaoInvalida() throws Exception {
        mvc.perform(post("/transactions/evaluate").contentType(MediaType.APPLICATION_JSON).content("""
                        {"contaOrigemId":"","contaDestinoId":"b","valor":-1}"""))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(motor, transacoes);
    }
}
