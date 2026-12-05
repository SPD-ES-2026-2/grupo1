package br.ufg.inf.graphtransactionrisk.api.controlador;

import br.ufg.inf.graphtransactionrisk.api.dto.DispositivoDto.Resposta;
import br.ufg.inf.graphtransactionrisk.api.repositorio.DispositivoRepositorio;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Consulta de dispositivos (somente leitura). O cadastro é feito no desktop (PostgreSQL) e chega ao grafo
 * pelo integrador; a API só lê o grafo e grava decisões de risco.
 */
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
}
