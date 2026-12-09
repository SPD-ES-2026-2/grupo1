package br.ufg.inf.graphtransactionrisk.integrador.postgres;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Uma escrita no esquema de negócio do PostgreSQL, descrita pelo tradutor da API e executada pelo
 * {@link EscritorNegocio}. O tradutor não conhece {@code pg_id}: as chaves estrangeiras vão como UUID
 * ({@link Referencia}) e o escritor as resolve pelo {@code integracao.id_mapping}.
 *
 * @param entityType  {@code Customer}, {@code Account}, {@code Device}, {@code Transaction} ou
 *                    {@code AccountDevice}
 * @param acao        o que o evento pede; o escritor decide entre {@code INSERT} e {@code UPDATE}
 *                    pelo mapeamento (docs/06-sincronizacao-api-postgres.md)
 * @param canonicalId UUID da entidade; {@code null} só em {@code AccountDevice}, que não tem ID próprio
 * @param occurredAt  {@code occurredAt} do evento, para o controle de ordem ({@code last_occurred_at})
 * @param campos      coluna → valor ({@code String}, {@code Instant}, {@code BigDecimal} ou {@code null});
 *                    vazio em exclusões
 * @param chaves      coluna de chave estrangeira → entidade referenciada; uma chave opcional ausente
 *                    (dispositivo da transação) simplesmente não aparece
 * @param endereco    colunas da tabela {@code address} (só {@code Customer}); {@code null} se o evento
 *                    não traz o endereço
 */
public record EscritaNegocio(String entityType, Acao acao, UUID canonicalId, Instant occurredAt,
                             Map<String, Object> campos, Map<String, Referencia> chaves,
                             Map<String, Object> endereco) {

    /** Entidade sem ID próprio nem linha em {@code id_mapping}. */
    public static final String ACCOUNT_DEVICE = "AccountDevice";

    /** Nomes de coluna aceitos: o SQL é montado a partir deles. */
    private static final Pattern COLUNA = Pattern.compile("[a-z][a-z_]*");

    /** O que o evento da API pede; o {@link EscritorNegocio} escolhe o SQL a partir disto e do mapeamento. */
    public enum Acao {
        /** {@code *.created} e {@code account_device.linked}. */
        INSERIR,
        /** {@code *.updated}. */
        ATUALIZAR,
        /** {@code *.deleted} e {@code account_device.unlinked}. */
        EXCLUIR
    }

    /**
     * Chave estrangeira em UUID: o escritor procura o {@code pg_id} de ({@code entityType}, {@code id}).
     *
     * @param entityType entidade referenciada (ex.: {@code Account})
     * @param id         UUID canônico da entidade referenciada
     */
    public record Referencia(String entityType, UUID id) {
        /**
         * Exige os dois campos.
         *
         * @throws NullPointerException se algum for nulo
         */
        public Referencia {
            Objects.requireNonNull(entityType, "entityType");
            Objects.requireNonNull(id, "id");
        }
    }

    /**
     * Valida e copia os mapas (imutáveis; aceitam valores nulos).
     *
     * @throws NullPointerException     se {@code entityType}, {@code acao} ou {@code occurredAt} for nulo
     * @throws IllegalArgumentException se faltar {@code canonicalId} fora de {@code AccountDevice}, ou
     *                                  se algum nome de coluna não tiver só letras minúsculas e
     *                                  {@code _}, começando por letra
     */
    public EscritaNegocio {
        Objects.requireNonNull(entityType, "entityType");
        Objects.requireNonNull(acao, "acao");
        Objects.requireNonNull(occurredAt, "occurredAt");
        if (canonicalId == null && !ACCOUNT_DEVICE.equals(entityType)) {
            throw new IllegalArgumentException("canonicalId obrigatório para " + entityType);
        }
        campos = copiar(campos);
        chaves = copiar(chaves);
        endereco = endereco == null ? null : copiar(endereco);
    }

    private static <V> Map<String, V> copiar(Map<String, V> mapa) {
        if (mapa == null) {
            return Map.of();
        }
        mapa.keySet().forEach(coluna -> {
            if (!COLUNA.matcher(coluna).matches()) {
                throw new IllegalArgumentException("Nome de coluna inválido: " + coluna);
            }
        });
        return Collections.unmodifiableMap(new LinkedHashMap<>(mapa)); // aceita valores nulos
    }
}
