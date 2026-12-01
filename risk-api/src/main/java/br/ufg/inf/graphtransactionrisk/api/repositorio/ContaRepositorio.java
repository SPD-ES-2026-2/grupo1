package br.ufg.inf.graphtransactionrisk.api.repositorio;

import br.ufg.inf.graphtransactionrisk.api.modelo.Conta;
import java.util.Optional;
import org.springframework.data.neo4j.repository.Neo4jRepository;

public interface ContaRepositorio extends Neo4jRepository<Conta, String> {

    Optional<Conta> findByPgId(Long pgId);

    Optional<Conta> findByNumber(String number);
}
