package br.ufg.inf.graphtransactionrisk.integrador.traducao;

import br.ufg.inf.graphtransactionrisk.common.evento.CrudOperation;
import br.ufg.inf.graphtransactionrisk.integrador.mapeamento.MapeadorIds;
import br.ufg.inf.graphtransactionrisk.integrador.neo4j.ComandoNeo4j;
import java.util.List;
import java.util.Set;

/**
 * Message Translator de uma entidade, em dois passos: evento do desktop → objeto canônico
 * ({@link #paraCanonico}) e objeto canônico → comandos Cypher ({@link #paraNeo4j}).
 *
 * <p>Tradutores são puros: o único acesso externo é o {@link MapeadorIds}, usado para converter os
 * {@code pgId} (da própria entidade e das chaves estrangeiras) em UUID canônico. Dados ausentes ou
 * inválidos geram {@link DadoInvalidoException}.
 *
 * @param <T> entidade canônica
 */
public interface Tradutor<T> {

    /** {@code entityType} do envelope tratado por este tradutor (ex.: {@code Customer}). */
    String entityType();

    /** {@code eventType} aceitos (ex.: {@code customer.created}). */
    Set<String> eventTypes();

    /** Passo 1: evento do desktop → entidade canônica, com os IDs já resolvidos. */
    Traducao<T> paraCanonico(CrudOperation evento, MapeadorIds ids);

    /** Passo 2: entidade canônica → comandos Cypher idempotentes (docs/modelo-grafo.md, seção 6). */
    List<ComandoNeo4j> paraNeo4j(Traducao<T> traducao);

    /** Os dois passos de uma vez. */
    default List<ComandoNeo4j> traduzir(CrudOperation evento, MapeadorIds ids) {
        return paraNeo4j(paraCanonico(evento, ids));
    }
}
