package br.ufg.inf.graphtransactionrisk.desktop.infra;

import br.ufg.inf.graphtransactionrisk.desktop.repositorio.EventoCrud;
import br.ufg.inf.graphtransactionrisk.desktop.repositorio.PublicadorEventos;

public class PublicadorEventosLog implements PublicadorEventos {

    private static final System.Logger LOG = System.getLogger(PublicadorEventosLog.class.getName());

    @Override
    public void publicar(EventoCrud evento) {
        LOG.log(System.Logger.Level.INFO, "Evento {0} pgId={1} dados={2}",
                evento.tipoEvento(), evento.pgId(), evento.dados());
    }
}
