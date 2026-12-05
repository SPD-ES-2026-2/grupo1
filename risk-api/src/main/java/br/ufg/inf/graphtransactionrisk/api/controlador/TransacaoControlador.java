package br.ufg.inf.graphtransactionrisk.api.controlador;

import br.ufg.inf.graphtransactionrisk.api.dto.TransacaoDto.Requisicao;
import br.ufg.inf.graphtransactionrisk.api.dto.TransacaoDto.Resposta;
import br.ufg.inf.graphtransactionrisk.api.modelo.Conta;
import br.ufg.inf.graphtransactionrisk.api.modelo.Transacao;
import br.ufg.inf.graphtransactionrisk.api.repositorio.ContaRepositorio;
import br.ufg.inf.graphtransactionrisk.api.repositorio.TransacaoRepositorio;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** CRUD de transações. Transações são imutáveis: não há PUT. A avaliação fica em {@code /transactions/evaluate}. */
@RestController
@RequestMapping("/transactions")
public class TransacaoControlador {

    private static final String MOEDA_PADRAO = "BRL";

    private final TransacaoRepositorio transacoes;
    private final ContaRepositorio contas;

    public TransacaoControlador(TransacaoRepositorio transacoes, ContaRepositorio contas) {
        this.transacoes = transacoes;
        this.contas = contas;
    }

    @GetMapping
    public List<Resposta> listar(@PageableDefault(size = 50) Pageable pagina) {
        return transacoes.findAll(pagina).map(Resposta::de).getContent();
    }

    @GetMapping("/{id}")
    public Resposta buscar(@PathVariable String id) {
        return Resposta.de(transacoes.findById(id).orElseThrow(() -> Erros.naoEncontrado("Transação", id)));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Resposta criar(@Valid @RequestBody Requisicao req) {
        String id = req.id() == null || req.id().isBlank() ? UUID.randomUUID().toString() : req.id();
        if (transacoes.existsById(id)) {
            throw Erros.conflito("Transação", id);
        }
        Conta origem = contas.findById(req.contaOrigemId())
                .orElseThrow(() -> Erros.naoEncontrado("Conta", req.contaOrigemId()));
        Conta destino = contas.findById(req.contaDestinoId())
                .orElseThrow(() -> Erros.naoEncontrado("Conta", req.contaDestinoId()));
        Transacao transacao = new Transacao(id);
        transacao.setAmount(req.amount());
        transacao.setCurrency(req.currency() == null ? MOEDA_PADRAO : req.currency());
        transacao.setTimestamp(req.timestamp() == null ? Instant.now() : req.timestamp());
        transacao.setChannel(req.channel());
        transacao.setOrigem(origem);
        transacao.setDestino(destino);
        return Resposta.de(transacoes.save(transacao));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@PathVariable String id) {
        if (!transacoes.existsById(id)) {
            throw Erros.naoEncontrado("Transação", id);
        }
        transacoes.deleteById(id);
    }
}
