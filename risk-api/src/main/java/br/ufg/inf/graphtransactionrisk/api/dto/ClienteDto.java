package br.ufg.inf.graphtransactionrisk.api.dto;

import br.ufg.inf.graphtransactionrisk.api.modelo.Cliente;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

public final class ClienteDto {

    private ClienteDto() { }

    /** {@code id} é opcional: se ausente, é gerado um UUID. */
    public record Requisicao(String id, @NotBlank String name, @NotBlank String document) { }

    public record Resposta(String id, Long pgId, String name, String document, Instant createdAt) {
        public static Resposta de(Cliente c) {
            return new Resposta(c.getId(), c.getPgId(), c.getName(), c.getDocument(), c.getCreatedAt());
        }
    }
}
