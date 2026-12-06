package br.ufg.inf.graphtransactionrisk.integrador.mapeamento;

/** Falha de acesso à tabela {@code integracao.id_mapping}. */
public class MapeamentoIdsException extends RuntimeException {

    public MapeamentoIdsException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }

    public MapeamentoIdsException(String mensagem) {
        super(mensagem);
    }
}
