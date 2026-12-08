package br.ufg.inf.graphtransactionrisk.integrador.falhas;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Uma linha de {@code integracao.dead_letter}.
 *
 * @param id          chave gerada pelo banco
 * @param canal       canal Redis de origem (o reprocesso reenvia com o mesmo canal)
 * @param eventId     {@code eventId} do envelope; {@code null} se o JSON não permitiu lê-lo
 * @param eventType   {@code eventType}, se lido
 * @param entityType  {@code entityType}, se lido
 * @param status      situação atual
 * @param erro        última falha registrada
 * @param tentativas  tentativas na entrega original (1 + retentativas)
 * @param reprocessos tentativas de reprocesso que falharam
 * @param criadoEm    quando entrou na dead-letter
 * @param atualizadoEm última alteração
 * @param evento      o JSON original, exatamente como chegou
 */
public record DeadLetter(long id, String canal, UUID eventId, String eventType, String entityType,
                         StatusDeadLetter status, String erro, int tentativas, int reprocessos,
                         Instant criadoEm, Instant atualizadoEm, String evento) {

    public DeadLetter {
        Objects.requireNonNull(canal, "canal");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(evento, "evento");
    }

    /** Dados de uma dead letter ainda não gravada (o banco gera id, datas e {@code reprocessos = 0}). */
    public record Nova(String canal, UUID eventId, String eventType, String entityType,
                       StatusDeadLetter status, String erro, int tentativas, String evento) {

        public Nova {
            Objects.requireNonNull(canal, "canal");
            Objects.requireNonNull(status, "status");
            Objects.requireNonNull(erro, "erro");
            Objects.requireNonNull(evento, "evento");
            if (status != StatusDeadLetter.PENDENTE && status != StatusDeadLetter.INVALIDO) {
                throw new IllegalArgumentException("Dead letter nova deve ser PENDENTE ou INVALIDO: " + status);
            }
        }
    }
}
