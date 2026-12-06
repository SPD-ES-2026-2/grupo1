package br.ufg.inf.graphtransactionrisk.api.dto;

import br.ufg.inf.graphtransactionrisk.api.modelo.Cliente;
import java.time.Instant;

public final class ClienteDto {

    private ClienteDto() { }

    public record Resposta(String id, Long pgId, String name, String document, Instant createdAt) {
        public static Resposta de(Cliente c) {
            return new Resposta(c.getId(), c.getPgId(), c.getName(), c.getDocument(), c.getCreatedAt());
        }
    }
}
