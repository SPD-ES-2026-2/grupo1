package br.ufg.inf.graphtransactionrisk.api.modelo;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Relationship;

@Node("Customer")
public class Cliente {

    @Id
    private String id;

    private Long pgId;

    private String name;

    private String document;

    private Instant createdAt;

    @Relationship(type = "OWNS")
    private List<Conta> contas = new ArrayList<>();

    public Cliente() { }

    public Cliente(String id) {
        this.id = id;
    }

    public String getId() { return id; }
    public Long getPgId() { return pgId; }
    public void setPgId(Long pgId) { this.pgId = pgId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDocument() { return document; }
    public void setDocument(String document) { this.document = document; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public List<Conta> getContas() { return contas; }
}
