package br.ufg.inf.graphtransactionrisk.api.controlador;

import br.ufg.inf.graphtransactionrisk.api.dto.DispositivoDto.Requisicao;
import br.ufg.inf.graphtransactionrisk.api.dto.DispositivoDto.Resposta;
import br.ufg.inf.graphtransactionrisk.api.modelo.Dispositivo;
import br.ufg.inf.graphtransactionrisk.api.repositorio.DispositivoRepositorio;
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
@RequestMapping("/devices")
public class DispositivoControlador {

    private final DispositivoRepositorio dispositivos;

    public DispositivoControlador(DispositivoRepositorio dispositivos) {
        this.dispositivos = dispositivos;
    }

    @GetMapping
    public List<Resposta> listar(@PageableDefault(size = 50) Pageable pagina) {
        return dispositivos.findAll(pagina).map(Resposta::de).getContent();
    }

    @GetMapping("/{id}")
    public Resposta buscar(@PathVariable String id) {
        return Resposta.de(dispositivos.findById(id).orElseThrow(() -> Erros.naoEncontrado("Dispositivo", id)));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Resposta criar(@Valid @RequestBody Requisicao req) {
        String id = req.id() == null || req.id().isBlank() ? UUID.randomUUID().toString() : req.id();
        if (dispositivos.existsById(id)) {
            throw Erros.conflito("Dispositivo", id);
        }
        // O fingerprint identifica o dispositivo (modelo-grafo.md, seção 6.4): não pode repetir.
        if (dispositivos.findByFingerprint(req.fingerprint()).isPresent()) {
            throw Erros.conflito("Dispositivo com fingerprint", req.fingerprint());
        }
        Dispositivo dispositivo = new Dispositivo(id);
        dispositivo.setFingerprint(req.fingerprint());
        dispositivo.setOs(req.os());
        dispositivo.setFirstSeenAt(Instant.now());
        return Resposta.de(dispositivos.save(dispositivo));
    }

    @PutMapping("/{id}")
    public Resposta atualizar(@PathVariable String id, @Valid @RequestBody Requisicao req) {
        Dispositivo dispositivo = dispositivos.findById(id)
                .orElseThrow(() -> Erros.naoEncontrado("Dispositivo", id));
        dispositivos.findByFingerprint(req.fingerprint())
                .filter(outro -> !outro.getId().equals(id))
                .ifPresent(outro -> {
                    throw Erros.conflito("Dispositivo com fingerprint", req.fingerprint());
                });
        dispositivo.setFingerprint(req.fingerprint());
        dispositivo.setOs(req.os());
        return Resposta.de(dispositivos.save(dispositivo));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@PathVariable String id) {
        if (!dispositivos.existsById(id)) {
            throw Erros.naoEncontrado("Dispositivo", id);
        }
        dispositivos.deleteById(id);
    }
}
