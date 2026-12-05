package br.ufg.inf.graphtransactionrisk.integrador.traducao;

/** Evento com dados que não permitem montar a entidade canônica (campo ausente, tipo errado...). */
public class DadoInvalidoException extends RuntimeException {

    public DadoInvalidoException(String mensagem) {
        super(mensagem);
    }

    public DadoInvalidoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
