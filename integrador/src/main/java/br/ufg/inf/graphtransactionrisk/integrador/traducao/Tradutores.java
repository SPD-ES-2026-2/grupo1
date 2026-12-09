package br.ufg.inf.graphtransactionrisk.integrador.traducao;

import java.util.List;

/** Os tradutores dos eventos do desktop ({@code spd.pg.events}) e da API ({@code spd.neo.events}). */
public final class Tradutores {

    private Tradutores() {
    }

    public static List<Tradutor<?>> doDesktop() {
        return List.of(new TradutorCustomer(), new TradutorAccount(), new TradutorDevice(),
                new TradutorAccountDevice(), new TradutorTransaction(), new TradutorRiskDecision());
    }

    /**
     * Cadastros da API (sentido API → PostgreSQL). {@code RiskDecision} ({@code transaction.decided})
     * ainda não tem tradutor (issue #38) e é tratado como evento inválido.
     */
    public static List<TradutorApi<?>> daApi() {
        return List.of(new TradutorApiCustomer(), new TradutorApiAccount(), new TradutorApiDevice(),
                new TradutorApiAccountDevice(), new TradutorApiTransaction());
    }
}
