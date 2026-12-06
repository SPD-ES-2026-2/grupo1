package br.ufg.inf.graphtransactionrisk.api.controlador;

import br.ufg.inf.graphtransactionrisk.api.dto.ContaDto.Resposta;
import br.ufg.inf.graphtransactionrisk.api.repositorio.ContaRepositorio;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Consulta de contas (somente leitura). O cadastro é feito no desktop (PostgreSQL) e chega ao grafo
 * pelo integrador; a API só lê o grafo e grava decisões de risco.
 */
@RestController
@RequestMapping("/accounts")
public class ContaControlador {

    private final ContaRepositorio contas;

    public ContaControlador(ContaRepositorio contas) {
        this.contas = contas;
    }

    @GetMapping
    public List<Resposta> listar(@PageableDefault(size = 50) Pageable pagina) {
        return contas.findAll(pagina).map(Resposta::de).getContent();
    }

    @GetMapping("/{id}")
    public Resposta buscar(@PathVariable String id) {
        return Resposta.de(contas.findById(id).orElseThrow(() -> Erros.naoEncontrado("Conta", id)));
    }
}
