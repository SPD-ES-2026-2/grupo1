package br.ufg.inf.graphtransactionrisk.desktop.infra;

import br.ufg.inf.graphtransactionrisk.common.evento.Canais;
import br.ufg.inf.graphtransactionrisk.common.evento.CrudOperation;
import br.ufg.inf.graphtransactionrisk.common.publicador.PublicadorRedis;
import br.ufg.inf.graphtransactionrisk.desktop.repositorio.EventoCrud;
import br.ufg.inf.graphtransactionrisk.desktop.repositorio.PublicadorEventos;

public class PublicadorEventosRedis implements PublicadorEventos, AutoCloseable {

    private final PublicadorRedis redis;

    public PublicadorEventosRedis(String uri) {
        this.redis = new PublicadorRedis(uri, Canais.PG_EVENTS);
    }

    @Override
    public void publicar(EventoCrud evento) {
        redis.publicar(envelope(evento));
    }

    static CrudOperation envelope(EventoCrud evento) {
        Number pgId = evento.pgId() instanceof Number numero ? numero : null;
        return CrudOperation.doDesktop(evento.eventId(), evento.occurredAt(), evento.tipoEvento(),
                evento.entidade(), pgId, evento.dados());
    }

    @Override
    public void close() {
        redis.close();
    }
}
