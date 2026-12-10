package br.ufg.inf.graphtransactionrisk.desktop.investigacao;

public class FalhaApiException extends RuntimeException {

    public FalhaApiException(String mensagem) {
        super(mensagem);
    }

    public FalhaApiException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
