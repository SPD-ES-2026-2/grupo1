package br.ufg.inf.graphtransactionrisk.integrador.traducao;

/**
 * Resultado do primeiro passo da tradução: a entidade canônica e o que fazer com ela.
 *
 * @param acao       gravar (created, updated, linked) ou remover (deleted, unlinked)
 * @param entityType nome canônico da entidade
 * @param pgId       ID no PostgreSQL; {@code null} em {@code AccountDevice}, que não tem ID próprio.
 *                   O modelo canônico não guarda o {@code pgId}, mas o nó do grafo guarda.
 * @param entidade   entidade canônica (em remoções, só os identificadores vêm preenchidos)
 */
public record Traducao<T>(Acao acao, String entityType, Long pgId, T entidade) {

    public enum Acao {
        GRAVAR,
        REMOVER
    }
}
