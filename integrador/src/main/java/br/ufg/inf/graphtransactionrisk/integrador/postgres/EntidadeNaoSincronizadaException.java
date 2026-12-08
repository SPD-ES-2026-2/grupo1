package br.ufg.inf.graphtransactionrisk.integrador.postgres;

import java.util.UUID;

/**
 * A escrita depende de uma entidade que ainda não está no PostgreSQL (sem linha em
 * {@code integracao.id_mapping}): o pai referenciado por uma chave estrangeira (por exemplo
 * {@code account.created} antes de {@code customer.created}) ou a própria entidade, num
 * {@code *.updated} que chegou antes do {@code *.created}.
 *
 * <p>No PostgreSQL não existe linha "esboço" (as chaves estrangeiras e as colunas {@code NOT NULL}
 * impedem), então a falha é tratada como <b>transitória</b>: o evento passa pelo retry da rota e,
 * esgotadas as tentativas, vai para a dead-letter como {@code PENDENTE}; o reprocessador o aplica
 * quando a entidade chegar.
 */
public class EntidadeNaoSincronizadaException extends RuntimeException {

    private final String entityType;
    private final UUID id;

    public EntidadeNaoSincronizadaException(String entityType, UUID id, String contexto) {
        super(entityType + " " + id + " ainda não foi sincronizado no PostgreSQL (" + contexto + ")");
        this.entityType = entityType;
        this.id = id;
    }

    public String entityType() {
        return entityType;
    }

    public UUID id() {
        return id;
    }
}
