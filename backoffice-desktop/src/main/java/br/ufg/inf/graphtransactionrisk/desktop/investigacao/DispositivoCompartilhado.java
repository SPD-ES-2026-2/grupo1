package br.ufg.inf.graphtransactionrisk.desktop.investigacao;

import java.util.List;

public record DispositivoCompartilhado(String id, String fingerprint, long qtdContas, List<String> contas) {

    public String identificador() {
        return fingerprint == null || fingerprint.isBlank() ? id : fingerprint;
    }

    public List<String> contas() {
        return contas == null ? List.of() : contas;
    }
}
