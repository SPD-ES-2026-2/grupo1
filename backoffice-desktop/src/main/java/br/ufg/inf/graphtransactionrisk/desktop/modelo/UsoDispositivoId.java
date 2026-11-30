package br.ufg.inf.graphtransactionrisk.desktop.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class UsoDispositivoId implements Serializable {

    @Column(name = "account_id")
    private Long contaId;

    @Column(name = "device_id")
    private Long dispositivoId;

    public UsoDispositivoId() { }

    public UsoDispositivoId(Long contaId, Long dispositivoId) {
        this.contaId = contaId;
        this.dispositivoId = dispositivoId;
    }

    public Long getContaId() { return contaId; }
    public Long getDispositivoId() { return dispositivoId; }

    @Override
    public boolean equals(Object o) {
        return o instanceof UsoDispositivoId outro
                && Objects.equals(contaId, outro.contaId)
                && Objects.equals(dispositivoId, outro.dispositivoId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(contaId, dispositivoId);
    }
}
