package br.ufg.inf.graphtransactionrisk.api.controlador;

import br.ufg.inf.graphtransactionrisk.api.dto.ClienteDto.Requisicao;
import br.ufg.inf.graphtransactionrisk.api.dto.ClienteDto.Resposta;
import br.ufg.inf.graphtransactionrisk.api.modelo.Cliente;
import br.ufg.inf.graphtransactionrisk.api.repositorio.ClienteRepositorio;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/customers")
public class ClienteControlador {

    private final ClienteRepositorio clientes;

    public ClienteControlador(ClienteRepositorio clientes) {
        this.clientes = clientes;
    }

    @GetMapping
    public List<Resposta> listar(@PageableDefault(size = 50) Pageable pagina) {
        return clientes.findAll(pagina).map(Resposta::de).getContent();
    }

    @GetMapping("/{id}")
    public Resposta buscar(@PathVariable String id) {
        return Resposta.de(clientes.findById(id).orElseThrow(() -> Erros.naoEncontrado("Cliente", id)));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Resposta criar(@Valid @RequestBody Requisicao req) {
        String id = req.id() == null || req.id().isBlank() ? UUID.randomUUID().toString() : req.id();
        if (clientes.existsById(id)) {
            throw Erros.conflito("Cliente", id);
        }
        Cliente cliente = new Cliente(id);
        cliente.setName(req.name());
        cliente.setDocument(req.document());
        cliente.setCreatedAt(Instant.now());
        return Resposta.de(clientes.save(cliente));
    }

    @PutMapping("/{id}")
    public Resposta atualizar(@PathVariable String id, @Valid @RequestBody Requisicao req) {
        Cliente cliente = clientes.findById(id).orElseThrow(() -> Erros.naoEncontrado("Cliente", id));
        cliente.setName(req.name());
        cliente.setDocument(req.document());
        return Resposta.de(clientes.save(cliente));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@PathVariable String id) {
        if (!clientes.existsById(id)) {
            throw Erros.naoEncontrado("Cliente", id);
        }
        clientes.deleteById(id);
    }
}
