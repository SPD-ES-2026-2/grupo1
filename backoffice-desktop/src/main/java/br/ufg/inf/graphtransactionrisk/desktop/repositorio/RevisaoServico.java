package br.ufg.inf.graphtransactionrisk.desktop.repositorio;

import br.ufg.inf.graphtransactionrisk.desktop.modelo.Decisao;
import br.ufg.inf.graphtransactionrisk.desktop.modelo.DecisaoRisco;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

public class RevisaoServico {

    public static final String TIPO_EVENTO = "transaction.reviewed";
    public static final String ENTIDADE = "RiskDecision";

    private static final System.Logger LOG = System.getLogger(RevisaoServico.class.getName());

    private final EntityManagerFactory fabrica;
    private final PublicadorEventos publicador;

    public RevisaoServico(EntityManagerFactory fabrica, PublicadorEventos publicador) {
        this.fabrica = fabrica;
        this.publicador = publicador;
    }

    public List<DecisaoRisco> listarPendentes() {
        try (EntityManager em = fabrica.createEntityManager()) {
            return em.createQuery("""
                            select distinct d from DecisaoRisco d
                            join fetch d.transacao t
                            join fetch t.origem
                            join fetch t.destino
                            left join fetch d.regras
                            where d.decision = :revisar
                            order by d.evaluatedAt""", DecisaoRisco.class)
                    .setParameter("revisar", Decisao.REVISAR)
                    .getResultList();
        }
    }

    public EventoCrud decidir(Long transacaoId, Decisao decisao) {
        Objects.requireNonNull(transacaoId, "transacaoId");
        if (decisao != Decisao.APROVAR && decisao != Decisao.BLOQUEAR) {
            throw new IllegalArgumentException("O analista só pode aprovar ou bloquear a transação.");
        }
        EventoCrud evento;
        try (EntityManager em = fabrica.createEntityManager()) {
            EntityTransaction tx = em.getTransaction();
            tx.begin();
            try {
                DecisaoRisco atual = em.find(DecisaoRisco.class, transacaoId, LockModeType.PESSIMISTIC_WRITE);
                if (atual == null) {
                    throw new IllegalStateException("A transação " + transacaoId + " não tem decisão de risco.");
                }
                if (atual.getDecision() != Decisao.REVISAR) {
                    throw new IllegalStateException("A transação " + transacaoId + " já foi revisada ("
                            + atual.getDecision() + ").");
                }
                atual.setDecision(decisao);
                evento = EventoCrud.novo(TIPO_EVENTO, ENTIDADE, transacaoId,
                        ConversoresEvento.campos("decision", decisao, "reviewedAt", Instant.now()));
                tx.commit();
            } catch (RuntimeException e) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                throw e;
            }
        }
        try {
            publicador.publicar(evento);
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.ERROR,
                    "Falha ao publicar o evento " + evento.tipoEvento() + " (pgId=" + evento.pgId() + ")", e);
        }
        return evento;
    }
}
