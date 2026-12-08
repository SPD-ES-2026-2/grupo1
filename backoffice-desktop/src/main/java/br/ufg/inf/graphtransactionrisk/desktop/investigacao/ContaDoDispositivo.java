package br.ufg.inf.graphtransactionrisk.desktop.investigacao;

public record ContaDoDispositivo(String conta, String numero, String titular) {

    public String rotulo() {
        return numero == null || numero.isBlank() ? conta : numero;
    }
}
