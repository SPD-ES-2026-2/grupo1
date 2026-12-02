package br.ufg.inf.graphtransactionrisk.api.repositorio;

import br.ufg.inf.graphtransactionrisk.api.modelo.Dispositivo;
import java.util.Optional;
import org.springframework.data.neo4j.repository.Neo4jRepository;

public interface DispositivoRepositorio extends Neo4jRepository<Dispositivo, String> {

    Optional<Dispositivo> findByPgId(Long pgId);

    Optional<Dispositivo> findByFingerprint(String fingerprint);
}
