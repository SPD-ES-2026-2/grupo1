package br.ufg.inf.graphtransactionrisk.api.controlador;

import br.ufg.inf.graphtransactionrisk.api.dto.AvaliacaoRequisicao;
import br.ufg.inf.graphtransactionrisk.api.dto.AvaliacaoResposta;
import br.ufg.inf.graphtransactionrisk.api.servico.AvaliacaoServico;
import jakarta.validation.Valid;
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

    @PostMapping("/evaluate")
    public AvaliacaoResposta avaliar(@Valid @RequestBody AvaliacaoRequisicao requisicao) {
        return servico.avaliar(requisicao);
    }
}
