package br.ufg.inf.graphtransactionrisk.api.servico;

import br.ufg.inf.graphtransactionrisk.api.dto.InvestigacaoDto.Ciclo;
import br.ufg.inf.graphtransactionrisk.api.dto.InvestigacaoDto.ContaDoDispositivo;
import br.ufg.inf.graphtransactionrisk.api.dto.InvestigacaoDto.ContaLaranja;
import br.ufg.inf.graphtransactionrisk.api.dto.InvestigacaoDto.DispositivoCompartilhado;
import java.time.Instant;
import java.util.List;
import org.neo4j.driver.Value;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Service;

/** Consultas de investigação de fraude no grafo (docs/modelo-grafo.md, seção 7). */
@Service
public class InvestigacaoServico {

    public static final int MAX_TRANSFERENCIAS = 6;

    private final Neo4jClient neo4j;

    public InvestigacaoServico(Neo4jClient neo4j) {
        this.neo4j = neo4j;
    }

    /** 7.1: dispositivos usados por pelo menos {@code minContas} contas, do mais compartilhado ao menos. */
    public List<DispositivoCompartilhado> dispositivosCompartilhados(long minContas) {
        return List.copyOf(neo4j.query("""
                        MATCH (d:Device)<-[:USES_DEVICE]-(a:Account)
                        WITH d, collect(DISTINCT a) AS contas
                        WHERE size(contas) >= $minContas
                        RETURN d.fingerprint AS dispositivo,
                               size(contas)  AS qtdContas,
                               [c IN contas | c.id] AS contas
                        ORDER BY qtdContas DESC, dispositivo""")
                .bind(minContas).to("minContas")
                .fetchAs(DispositivoCompartilhado.class)
                .mappedBy((tipos, r) -> new DispositivoCompartilhado(
                        r.get("dispositivo").asString(),
                        r.get("qtdContas").asLong(),
                        r.get("contas").asList(Value::asString)))
                .all());
    }

    /** 7.1: contas ligadas ao dispositivo, com seus titulares. */
    public List<ContaDoDispositivo> contasDoDispositivo(String fingerprint) {
        return List.copyOf(neo4j.query("""
                        MATCH (d:Device {fingerprint: $fingerprint})<-[:USES_DEVICE]-(a:Account)
                        OPTIONAL MATCH (c:Customer)-[:OWNS]->(a)
                        RETURN a.id AS conta, a.number AS numero, c.name AS titular
                        ORDER BY numero""")
                .bind(fingerprint).to("fingerprint")
                .fetchAs(ContaDoDispositivo.class)
                .mappedBy((tipos, r) -> new ContaDoDispositivo(
                        r.get("conta").asString(),
                        r.get("numero").isNull() ? null : r.get("numero").asString(),
                        r.get("titular").isNull() ? null : r.get("titular").asString()))
                .all());
    }

    /**
     * 7.2: ciclos simples de {@code minTransferencias} a {@code maxTransferencias} transferências desde
     * {@code desde}, cada ciclo uma única vez (a partir da conta de menor id), do maior valor ao menor.
     */
    public List<Ciclo> ciclos(Instant desde, int minTransferencias, int maxTransferencias, int limite) {
        if (minTransferencias < 2 || maxTransferencias < minTransferencias
                || maxTransferencias > MAX_TRANSFERENCIAS) {
            throw new IllegalArgumentException("limites de transferências inválidos");
        }
        // Os limites de um quantified path pattern não aceitam parâmetros; são inteiros validados acima.
        String consulta = """
                MATCH (a:Account)
                      ( (:Account)-[:SENT]->(t:Transaction WHERE t.timestamp >= datetime($desde))-[:RECEIVED_BY]->(y:Account) ){%d,%d}
                      (a)
                WHERE all(n IN y WHERE a.id <= n.id)
                  AND size(y) = size(reduce(s = [], n IN y |
                                            CASE WHEN n IN s THEN s ELSE s + n END))
                RETURN [a.id] + [n IN y | n.id] AS ciclo,
                       size(t)                  AS qtdTransferencias,
                       reduce(total = 0.0, tx IN t | total + tx.amount) AS valorTotal
                ORDER BY valorTotal DESC
                LIMIT $limite""".formatted(minTransferencias, maxTransferencias);
        return List.copyOf(neo4j.query(consulta)
                .bind(desde.toString()).to("desde")
                .bind(limite).to("limite")
                .fetchAs(Ciclo.class)
                .mappedBy((tipos, r) -> new Ciclo(
                        r.get("ciclo").asList(Value::asString),
                        r.get("qtdTransferencias").asLong(),
                        r.get("valorTotal").asDouble()))
                .all());
    }

    /**
     * 7.3: contas que recebem de pelo menos {@code minOrigens} origens distintas desde {@code desde} e
     * repassam pelo menos {@code razaoRepasse} (0 a 1) do que recebem.
     */
    public List<ContaLaranja> contasLaranja(Instant desde, long minOrigens, double razaoRepasse) {
        return List.copyOf(neo4j.query("""
                        MATCH (a:Account)
                        OPTIONAL MATCH (o:Account)-[:SENT]->(tin:Transaction)-[:RECEIVED_BY]->(a)
                          WHERE tin.timestamp >= datetime($desde) AND o <> a
                        WITH a, count(DISTINCT o) AS qtdOrigens,
                                coalesce(sum(tin.amount), 0.0) AS totalEntrada
                        WHERE qtdOrigens >= $minOrigens
                        OPTIONAL MATCH (a)-[:SENT]->(tout:Transaction)
                          WHERE tout.timestamp >= datetime($desde)
                        WITH a, qtdOrigens, totalEntrada, coalesce(sum(tout.amount), 0.0) AS totalSaida
                        WHERE totalEntrada > 0 AND totalSaida / totalEntrada >= $razaoRepasse
                        RETURN a.id AS conta, qtdOrigens, totalEntrada, totalSaida,
                               totalSaida / totalEntrada AS razaoRepasse
                        ORDER BY qtdOrigens DESC, conta""")
                .bind(desde.toString()).to("desde")
                .bind(minOrigens).to("minOrigens")
                .bind(razaoRepasse).to("razaoRepasse")
                .fetchAs(ContaLaranja.class)
                .mappedBy((tipos, r) -> new ContaLaranja(
                        r.get("conta").asString(),
                        r.get("qtdOrigens").asLong(),
                        r.get("totalEntrada").asDouble(),
                        r.get("totalSaida").asDouble(),
                        r.get("razaoRepasse").asDouble()))
                .all());
    }
}
