package br.ufg.inf.graphtransactionrisk.api.controlador;

import br.ufg.inf.graphtransactionrisk.api.dto.AvaliacaoRequisicao;
import br.ufg.inf.graphtransactionrisk.api.dto.AvaliacaoResposta;
import br.ufg.inf.graphtransactionrisk.api.servico.AvaliacaoServico;
import jakarta.validation.Valid;
import java.time.Duration;
import java.util.Locale;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/transactions")
public class AvaliacaoControlador {

    private final AvaliacaoServico servico;

    public AvaliacaoControlador(AvaliacaoServico servico) {
        this.servico = servico;
    }

    /**
     * Avalia a transação. O cabeçalho {@code Server-Timing} informa, em milissegundos, o tempo do motor
     * de regras ({@code motor}) e o da gravação da decisão ({@code gravacao}); o simulador de latência
     * usa esses valores para separar o tempo do servidor do tempo de rede e de HTTP.
     */
    @PostMapping("/evaluate")
    public ResponseEntity<AvaliacaoResposta> avaliar(@Valid @RequestBody AvaliacaoRequisicao requisicao) {
        AvaliacaoServico.AvaliacaoCronometrada resultado = servico.avaliarCronometrado(requisicao);
        return ResponseEntity.ok()
                .header("Server-Timing", serverTiming(resultado.motor(), resultado.gravacao()))
                .body(resultado.resposta());
    }

    static String serverTiming(Duration motor, Duration gravacao) {
        return String.format(Locale.ROOT, "motor;dur=%.3f, gravacao;dur=%.3f",
                motor.toNanos() / 1e6, gravacao.toNanos() / 1e6);
    }
}
