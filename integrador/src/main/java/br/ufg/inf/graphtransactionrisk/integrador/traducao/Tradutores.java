package br.ufg.inf.graphtransactionrisk.integrador.traducao;

import java.util.List;

/** Os tradutores dos eventos do desktop ({@code spd.pg.events}). */
public final class Tradutores {

    private Tradutores() {
    }

    public static List<Tradutor<?>> doDesktop() {
        return List.of(new TradutorCustomer(), new TradutorAccount(), new TradutorDevice(),
                new TradutorAccountDevice(), new TradutorTransaction());
    }
}
