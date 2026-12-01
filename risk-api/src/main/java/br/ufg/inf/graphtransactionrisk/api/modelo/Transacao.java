package br.ufg.inf.graphtransactionrisk.api.modelo;

import java.time.Instant;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Relationship;

@Node("Transaction")
public class Transacao {

    @Id
    private String id;

    private Long pgId;

    private Double amount;

    private String currency;

    private Instant timestamp;

    private String channel;

    private Integer score;

    private Decisao decision;

    private Instant evaluatedAt;

    @Relationship(type = "SENT", direction = Relationship.Direction.INCOMING)
    private Conta origem;

    @Relationship(type = "RECEIVED_BY")
    private Conta destino;

    public Transacao() { }

    public Transacao(String id) {
        this.id = id;
    }

    public String getId() { return id; }
    public Long getPgId() { return pgId; }
    public void setPgId(Long pgId) { this.pgId = pgId; }
    public Double getAmount() { return amount; }
    public void setAmount(Double amount) { this.amount = amount; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }
    public Integer getScore() { return score; }
    public void setScore(Integer score) { this.score = score; }
    public Decisao getDecision() { return decision; }
    public void setDecision(Decisao decision) { this.decision = decision; }
    public Instant getEvaluatedAt() { return evaluatedAt; }
    public void setEvaluatedAt(Instant evaluatedAt) { this.evaluatedAt = evaluatedAt; }
    public Conta getOrigem() { return origem; }
    public void setOrigem(Conta origem) { this.origem = origem; }
    public Conta getDestino() { return destino; }
    public void setDestino(Conta destino) { this.destino = destino; }
}
