package br.ufg.inf.graphtransactionrisk.integrador.falhas;

import org.apache.camel.Exchange;
import org.apache.camel.Predicate;

/**
 * Decide, a cada falha transitória, se o Camel tenta de novo ({@code retryWhile} da
 * {@code onException}): sim enquanto o contador de retentativas não passar de
 * {@link ConfiguracaoFalhas#retryMax()}, e nunca no reenvio feito pelo {@link Reprocessador}
 * (header {@value EncaminhadorDlq#HEADER_DLQ_ID}): lá o próprio ciclo de reprocesso é o retry, e
 * esperar o backoff só atrasaria as demais dead letters.
 */
public final class PoliticaRetry implements Predicate {

    private final int retryMax;

    public PoliticaRetry(int retryMax) {
        if (retryMax < 0) {
            throw new IllegalArgumentException("retryMax deve ser ≥ 0: " + retryMax);
        }
        this.retryMax = retryMax;
    }

    /** Chamado com o contador já incrementado para a retentativa que está para acontecer (1, 2, ...). */
    @Override
    public boolean matches(Exchange troca) {
        if (troca.getMessage().getHeader(EncaminhadorDlq.HEADER_DLQ_ID) != null) {
            return false;
        }
        Integer contador = troca.getMessage().getHeader(Exchange.REDELIVERY_COUNTER, Integer.class);
        return (contador == null ? 1 : contador) <= retryMax;
    }

    @Override
    public String toString() {
        return "PoliticaRetry[retryMax=" + retryMax + "]";
    }
}
