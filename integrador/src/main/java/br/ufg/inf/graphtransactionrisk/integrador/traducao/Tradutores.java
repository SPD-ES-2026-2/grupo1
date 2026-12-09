package br.ufg.inf.graphtransactionrisk.integrador.traducao;

import java.util.List;

/** Os tradutores dos eventos do desktop ({@code spd.pg.events}) e da API ({@code spd.neo.events}). */
public final class Tradutores {

    private Tradutores() {
    }

    /**
     * Tradutores do desktop (sentido desktop → Neo4j).
     *
     * @return um tradutor para cada entidade: {@code Customer}, {@code Account}, {@code Device},
     *         {@code AccountDevice} e {@code Transaction}
     */
    public static List<Tradutor<?>> doDesktop() {
        return List.of(new TradutorCustomer(), new TradutorAccount(), new TradutorDevice(),
                new TradutorAccountDevice(), new TradutorTransaction());
    }

    /**
     * Cadastros da API (sentido API → PostgreSQL). {@code RiskDecision} ({@code transaction.decided})
     * ainda não tem tradutor (pendente, issue #87) e é tratado como evento inválido.
     *
     * @return um tradutor para cada entidade: {@code Customer}, {@code Account}, {@code Device},
     *         {@code AccountDevice} e {@code Transaction}
     */
    public static List<TradutorApi<?>> daApi() {
        return List.of(new TradutorApiCustomer(), new TradutorApiAccount(), new TradutorApiDevice(),
                new TradutorApiAccountDevice(), new TradutorApiTransaction());
    }
}
