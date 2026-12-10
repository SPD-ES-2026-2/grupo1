package br.ufg.inf.graphtransactionrisk.desktop.infra;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import java.util.Map;

public final class FabricaPersistencia {

    private FabricaPersistencia() {
    }

    public static EntityManagerFactory criar(ConfiguracaoBanco configuracao) {
        EntityManagerFactory fabrica = Persistence.createEntityManagerFactory("backoffice", Map.of(
                "jakarta.persistence.jdbc.url", configuracao.url(),
                "jakarta.persistence.jdbc.user", configuracao.usuario(),
                "jakarta.persistence.jdbc.password", configuracao.senha()));
        CatalogoRegras.garantir(fabrica);
        return fabrica;
    }
}
