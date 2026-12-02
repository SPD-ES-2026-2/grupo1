package br.ufg.inf.graphtransactionrisk.api.servico;

import br.ufg.inf.graphtransactionrisk.api.dto.AvaliacaoRequisicao;
import br.ufg.inf.graphtransactionrisk.api.dto.AvaliacaoResposta;
import br.ufg.inf.graphtransactionrisk.api.repositorio.TransacaoRepositorio;
import br.ufg.inf.graphtransactionrisk.riskengine.AvaliacaoRisco;
import br.ufg.inf.graphtransactionrisk.riskengine.MotorRisco;
import br.ufg.inf.graphtransactionrisk.riskengine.Transacao;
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

    public AvaliacaoResposta avaliar(AvaliacaoRequisicao req) {
        Transacao transacao = new Transacao(
                req.id() == null || req.id().isBlank() ? UUID.randomUUID().toString() : req.id(),
                req.contaOrigemId(),
                req.contaDestinoId(),
                req.valor(),
                req.moeda() == null ? MOEDA_PADRAO : req.moeda(),
                req.momento() == null ? Instant.now() : req.momento(),
                req.canal(),
                req.dispositivoId());

        AvaliacaoRisco avaliacao = motor.avaliar(transacao);
        transacoes.gravarDecisao(avaliacao.transacaoId(), avaliacao.score(), avaliacao.decisao().name());
        return AvaliacaoResposta.de(avaliacao);
    }
}
