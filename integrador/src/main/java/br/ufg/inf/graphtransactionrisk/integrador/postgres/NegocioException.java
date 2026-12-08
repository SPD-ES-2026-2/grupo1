package br.ufg.inf.graphtransactionrisk.integrador.postgres;

/** Falha de acesso ao esquema de negócio do PostgreSQL (transitória, salvo as subclasses). */
public class NegocioException extends RuntimeException {

    public NegocioException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }

    public NegocioException(String mensagem) {
        super(mensagem);
    }
}
