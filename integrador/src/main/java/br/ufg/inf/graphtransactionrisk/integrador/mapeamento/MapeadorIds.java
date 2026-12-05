package br.ufg.inf.graphtransactionrisk.integrador.mapeamento;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Correspondência entre o ID do PostgreSQL ({@code pgId}) e o UUID canônico de cada entidade
 * (docs/mapeamento-ids.md). {@code entityType} é o nome canônico: {@code Customer}, {@code Account},
 * {@code Device} ou {@code Transaction}.
 */
public interface MapeadorIds {

    /**
     * Devolve o UUID da entidade, criando o mapeamento na primeira vez (regras 1 e 2). Chamadas
     * repetidas ou concorrentes devolvem sempre o mesmo UUID.
     */
    UUID resolverOuCriar(String entityType, long pgId);

    /** UUID já mapeado, sem criar nada. */
    Optional<UUID> buscar(String entityType, long pgId);

    /**
     * Aplica a escrita no destino só se {@code occurredAt} for mais recente que o último evento
     * aplicado à entidade (regra 7, coluna {@code last_occurred_at}). A marcação e a escrita formam
     * uma unidade: se a escrita falhar, a marcação é desfeita e a exceção é propagada.
     *
     * @return {@link ResultadoAplicacao#OBSOLETO} quando o evento é mais antigo (ou igual) ao último
     *         aplicado ou a entidade não está mapeada; nesse caso a escrita não é executada
     */
    ResultadoAplicacao aplicarSeMaisRecente(String entityType, long pgId, Instant occurredAt, Runnable escrita);

    /** Resultado de {@link #aplicarSeMaisRecente}. */
    enum ResultadoAplicacao {
        APLICADO,
        OBSOLETO
    }
}
