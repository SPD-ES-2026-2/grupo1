package br.ufg.inf.graphtransactionrisk.api.servico;

import br.ufg.inf.graphtransactionrisk.api.dto.AvaliacaoRequisicao;
import br.ufg.inf.graphtransactionrisk.api.dto.AvaliacaoResposta;
import br.ufg.inf.graphtransactionrisk.api.repositorio.TransacaoRepositorio;
import br.ufg.inf.graphtransactionrisk.riskengine.AvaliacaoRisco;
import br.ufg.inf.graphtransactionrisk.riskengine.MotorRisco;
import br.ufg.inf.graphtransactionrisk.riskengine.Transacao;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class AvaliacaoServico {

    private static final String MOEDA_PADRAO = "BRL";

    private final MotorRisco motor;
    private final TransacaoRepositorio transacoes;

    public AvaliacaoServico(MotorRisco motor, TransacaoRepositorio transacoes) {
        this.motor = motor;
        this.transacoes = transacoes;
    }

    /**
     * Resposta da avaliação e quanto tempo cada etapa levou no servidor: o motor de regras (limitado
     * pelo tempo limite, {@code risco.tempo-limite-ms}) e a gravação da decisão no Neo4j, que vem
     * depois e fica fora desse limite.
     */
    public record AvaliacaoCronometrada(AvaliacaoResposta resposta, Duration motor, Duration gravacao) {
    }

    public AvaliacaoResposta avaliar(AvaliacaoRequisicao req) {
        return avaliarCronometrado(req).resposta();
    }

    public AvaliacaoCronometrada avaliarCronometrado(AvaliacaoRequisicao req) {
        Transacao transacao = new Transacao(
                req.id() == null || req.id().isBlank() ? UUID.randomUUID().toString() : req.id(),
                req.contaOrigemId(),
                req.contaDestinoId(),
                req.valor(),
                req.moeda() == null ? MOEDA_PADRAO : req.moeda(),
                req.momento() == null ? Instant.now() : req.momento(),
                req.canal(),
                req.dispositivoId());

        long inicio = System.nanoTime();
        AvaliacaoRisco avaliacao = motor.avaliar(transacao);
        long fimMotor = System.nanoTime();
        transacoes.gravarDecisao(avaliacao.transacaoId(), avaliacao.score(), avaliacao.decisao().name());
        long fimGravacao = System.nanoTime();
        return new AvaliacaoCronometrada(AvaliacaoResposta.de(avaliacao),
                Duration.ofNanos(fimMotor - inicio), Duration.ofNanos(fimGravacao - fimMotor));
    }
}
