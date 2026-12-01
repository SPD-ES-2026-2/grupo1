package br.ufg.inf.graphtransactionrisk.api.repositorio;

import br.ufg.inf.graphtransactionrisk.api.modelo.Decisao;
import br.ufg.inf.graphtransactionrisk.api.modelo.Transacao;
import java.util.Optional;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.data.repository.query.Param;

public interface TransacaoRepositorio extends Neo4jRepository<Transacao, String> {

    Optional<Transacao> findByPgId(Long pgId);

    // MERGE porque a transação pode ainda não ter sido sincronizada pelo integrador (modelo-grafo.md, 7.4).
    @Query("""
            MERGE (t:Transaction {id: $txId})
            SET t.score = $score,
                t.decision = $decision,
                t.evaluatedAt = datetime()
            RETURN t.id""")
    String gravarDecisao(@Param("txId") String txId, @Param("score") int score,
                         @Param("decision") String decision);

    default String gravarDecisao(String txId, int score, Decisao decisao) {
        return gravarDecisao(txId, score, decisao.name());
    }
}
