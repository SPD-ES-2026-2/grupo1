package br.ufg.inf.graphtransactionrisk.common.evento;

/** Canais Redis Pub/Sub (ver docs/esquema-eventos.md). */
public final class Canais {

    /** Eventos publicados pelo desktop (PostgreSQL). */
    public static final String PG_EVENTS = "spd.pg.events";

    /** Eventos publicados pela API (decisões de risco). */
    public static final String NEO_EVENTS = "spd.neo.events";

    /** Eventos com falha, após esgotar as tentativas. */
    public static final String DLQ = "spd.dlq";

    private Canais() {
    }
}