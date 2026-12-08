package br.ufg.inf.graphtransactionrisk.api.servico;

/** A consulta excedeu o tempo máximo permitido e foi interrompida pelo Neo4j. */
public class ConsultaDemoradaException extends RuntimeException {

    public ConsultaDemoradaException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
