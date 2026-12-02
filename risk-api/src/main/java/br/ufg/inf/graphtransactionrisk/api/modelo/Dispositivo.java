package br.ufg.inf.graphtransactionrisk.api.modelo;

import java.time.Instant;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;

@Node("Device")
public class Dispositivo {

    @Id
    private String id;

    private Long pgId;

    private String fingerprint;

    private String os;

    private Instant firstSeenAt;

    public Dispositivo() { }

    public Dispositivo(String id) {
        this.id = id;
    }

    public String getId() { return id; }
    public Long getPgId() { return pgId; }
    public void setPgId(Long pgId) { this.pgId = pgId; }
    public String getFingerprint() { return fingerprint; }
    public void setFingerprint(String fingerprint) { this.fingerprint = fingerprint; }
    public String getOs() { return os; }
    public void setOs(String os) { this.os = os; }
    public Instant getFirstSeenAt() { return firstSeenAt; }
    public void setFirstSeenAt(Instant firstSeenAt) { this.firstSeenAt = firstSeenAt; }
}
