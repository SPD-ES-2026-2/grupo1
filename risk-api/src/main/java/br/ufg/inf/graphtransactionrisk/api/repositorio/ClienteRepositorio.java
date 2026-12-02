package br.ufg.inf.graphtransactionrisk.api.repositorio;

import br.ufg.inf.graphtransactionrisk.api.modelo.Cliente;
import java.util.Optional;
import org.springframework.data.neo4j.repository.Neo4jRepository;

public interface ClienteRepositorio extends Neo4jRepository<Cliente, String> {

    Optional<Cliente> findByPgId(Long pgId);

    Optional<Cliente> findByDocument(String document);
}
