package br.ufg.inf.graphtransactionrisk.api.modelo;

import java.time.Instant;
import org.springframework.data.neo4j.core.schema.RelationshipId;
import org.springframework.data.neo4j.core.schema.RelationshipProperties;
import org.springframework.data.neo4j.core.schema.TargetNode;

@RelationshipProperties
public class UsoDispositivo {

    @RelationshipId
    private String id;

    @TargetNode
    private Dispositivo dispositivo;

    private Instant firstSeen;

    private Instant lastSeen;

    public UsoDispositivo() { }

    public UsoDispositivo(Dispositivo dispositivo, Instant firstSeen, Instant lastSeen) {
        this.dispositivo = dispositivo;
        this.firstSeen = firstSeen;
        this.lastSeen = lastSeen;
    }

    public String getId() { return id; }
    public Dispositivo getDispositivo() { return dispositivo; }
    public void setDispositivo(Dispositivo dispositivo) { this.dispositivo = dispositivo; }
    public Instant getFirstSeen() { return firstSeen; }
    public void setFirstSeen(Instant firstSeen) { this.firstSeen = firstSeen; }
    public Instant getLastSeen() { return lastSeen; }
    public void setLastSeen(Instant lastSeen) { this.lastSeen = lastSeen; }
}
