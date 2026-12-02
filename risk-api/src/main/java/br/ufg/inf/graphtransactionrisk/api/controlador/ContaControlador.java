package br.ufg.inf.graphtransactionrisk.api.controlador;

import br.ufg.inf.graphtransactionrisk.api.dto.ContaDto.AtualizarStatus;
import br.ufg.inf.graphtransactionrisk.api.dto.ContaDto.Requisicao;
import br.ufg.inf.graphtransactionrisk.api.dto.ContaDto.Resposta;
import br.ufg.inf.graphtransactionrisk.api.dto.ContaDto.UsoDispositivoRequisicao;
import br.ufg.inf.graphtransactionrisk.api.modelo.Cliente;
import br.ufg.inf.graphtransactionrisk.api.modelo.Conta;
import br.ufg.inf.graphtransactionrisk.api.modelo.Dispositivo;
import br.ufg.inf.graphtransactionrisk.api.modelo.StatusConta;
import br.ufg.inf.graphtransactionrisk.api.modelo.UsoDispositivo;
import br.ufg.inf.graphtransactionrisk.api.repositorio.ClienteRepositorio;
import br.ufg.inf.graphtransactionrisk.api.repositorio.ContaRepositorio;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/accounts")
public class ContaControlador {

    private final ContaRepositorio contas;
    private final ClienteRepositorio clientes;
    private final DispositivoRepositorio dispositivos;

    public ContaControlador(ContaRepositorio contas, ClienteRepositorio clientes,
            DispositivoRepositorio dispositivos) {
        this.contas = contas;
        this.clientes = clientes;
        this.dispositivos = dispositivos;
    }

    @GetMapping
    public List<Resposta> listar(@PageableDefault(size = 50) Pageable pagina) {
        return contas.findAll(pagina).map(Resposta::de).getContent();
    }

    @GetMapping("/{id}")
    public Resposta buscar(@PathVariable String id) {
        return Resposta.de(contas.findById(id).orElseThrow(() -> Erros.naoEncontrado("Conta", id)));
    }

    /** Cria a conta; se {@code clienteId} for informado, vincula ao titular (OWNS). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Resposta criar(@Valid @RequestBody Requisicao req) {
        String id = req.id() == null || req.id().isBlank() ? UUID.randomUUID().toString() : req.id();
        if (contas.existsById(id)) {
            throw Erros.conflito("Conta", id);
        }
        Cliente titular = null;
        if (req.clienteId() != null) {
            titular = clientes.findById(req.clienteId())
                    .orElseThrow(() -> Erros.naoEncontrado("Cliente", req.clienteId()));
        }
        Conta conta = new Conta(id);
        conta.setNumber(req.number());
        conta.setStatus(req.status() == null ? StatusConta.ATIVA : req.status());
        conta.setOpenedAt(Instant.now());
        conta = contas.save(conta);
        if (titular != null) {
            titular.getContas().add(conta);
            clientes.save(titular);
        }
        return Resposta.de(conta);
    }

    @PatchMapping("/{id}/status")
    public Resposta atualizarStatus(@PathVariable String id, @Valid @RequestBody AtualizarStatus req) {
        Conta conta = contas.findById(id).orElseThrow(() -> Erros.naoEncontrado("Conta", id));
        conta.setStatus(req.status());
        return Resposta.de(contas.save(conta));
    }

    /** Registra que a conta usa o dispositivo (USES_DEVICE); repetir apenas atualiza {@code lastSeen}. */
    @PostMapping("/{id}/devices")
    @ResponseStatus(HttpStatus.CREATED)
    public Resposta usarDispositivo(@PathVariable String id, @Valid @RequestBody UsoDispositivoRequisicao req) {
        Conta conta = contas.findById(id).orElseThrow(() -> Erros.naoEncontrado("Conta", id));
        Dispositivo dispositivo = dispositivos.findById(req.dispositivoId())
                .orElseThrow(() -> Erros.naoEncontrado("Dispositivo", req.dispositivoId()));
        Instant agora = Instant.now();
        conta.getDispositivos().stream()
                .filter(uso -> uso.getDispositivo().getId().equals(dispositivo.getId()))
                .findFirst()
                .ifPresentOrElse(uso -> uso.setLastSeen(agora),
                        () -> conta.getDispositivos().add(new UsoDispositivo(dispositivo, agora, agora)));
        return Resposta.de(contas.save(conta));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@PathVariable String id) {
        if (!contas.existsById(id)) {
            throw Erros.naoEncontrado("Conta", id);
        }
        contas.deleteById(id);
    }
}
