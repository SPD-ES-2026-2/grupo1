package br.ufg.inf.graphtransactionrisk.integrador.idempotencia;

/** Falha de acesso à tabela {@code integracao.processed_event}. */
public class EventosProcessadosException extends RuntimeException {

    public EventosProcessadosException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }

    public EventosProcessadosException(String mensagem) {
        super(mensagem);
    }
}
