package br.ufg.inf.graphtransactionrisk.api.modelo;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Relationship;

@Node("Account")
public class Conta {

    @Id
    private String id;

    private Long pgId;

    private String number;

    private StatusConta status;

    private Instant openedAt;

    @Relationship(type = "USES_DEVICE")
    private List<UsoDispositivo> dispositivos = new ArrayList<>();

    public Conta() { }

    public Conta(String id) {
        this.id = id;
    }

    public String getId() { return id; }
    public Long getPgId() { return pgId; }
    public void setPgId(Long pgId) { this.pgId = pgId; }
    public String getNumber() { return number; }
    public void setNumber(String number) { this.number = number; }
    public StatusConta getStatus() { return status; }
    public void setStatus(StatusConta status) { this.status = status; }
    public Instant getOpenedAt() { return openedAt; }
    public void setOpenedAt(Instant openedAt) { this.openedAt = openedAt; }
    public List<UsoDispositivo> getDispositivos() { return dispositivos; }
}
