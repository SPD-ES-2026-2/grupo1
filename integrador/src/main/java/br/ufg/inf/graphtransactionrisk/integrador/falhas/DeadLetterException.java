package br.ufg.inf.graphtransactionrisk.integrador.falhas;

/** Falha de acesso à tabela {@code integracao.dead_letter}. */
public class DeadLetterException extends RuntimeException {

    public DeadLetterException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }

    public DeadLetterException(String mensagem) {
        super(mensagem);
    }
}
