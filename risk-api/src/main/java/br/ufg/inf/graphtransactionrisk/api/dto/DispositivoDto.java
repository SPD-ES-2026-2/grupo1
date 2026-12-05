package br.ufg.inf.graphtransactionrisk.api.dto;

import br.ufg.inf.graphtransactionrisk.api.modelo.Dispositivo;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

public final class DispositivoDto {

    private DispositivoDto() { }

    public record Requisicao(String id, @NotBlank String fingerprint, String os) { }

    public record Resposta(String id, Long pgId, String fingerprint, String os, Instant firstSeenAt) {
        public static Resposta de(Dispositivo d) {
            return new Resposta(d.getId(), d.getPgId(), d.getFingerprint(), d.getOs(), d.getFirstSeenAt());
        }
    }
}
