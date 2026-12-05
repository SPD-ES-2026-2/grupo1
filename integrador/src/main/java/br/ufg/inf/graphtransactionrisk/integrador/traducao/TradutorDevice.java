package br.ufg.inf.graphtransactionrisk.integrador.traducao;

import br.ufg.inf.graphtransactionrisk.integrador.canonico.Device;
import br.ufg.inf.graphtransactionrisk.integrador.mapeamento.MapeadorIds;
import br.ufg.inf.graphtransactionrisk.integrador.neo4j.ComandoNeo4j;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * {@code device.created/updated/deleted} → nó {@code Device}.
 *
 * <p>Diferente da seção 6.4 de docs/modelo-grafo.md (que junta dispositivo e uso e faz MERGE por
 * {@code fingerprint}), aqui o MERGE é pelo {@code id}: um {@code account_device.linked} que chegue
 * antes cria o dispositivo "esboço" só com o {@code id}, e um MERGE por {@code fingerprint} criaria
 * um segundo nó com o mesmo {@code id}, violando a restrição {@code device_id}. O mesmo fingerprint
 * continua com um só UUID porque o {@code pgId} do dispositivo é único e o mapeamento é estável.
 * O desktop hoje não publica {@code device.deleted}; ele é aceito para quando publicar.
 */
public final class TradutorDevice extends TradutorEntidade<Device> {

    static final String UPSERT = """
            MERGE (dv:Device {id: $id})
            SET dv.pgId = $pgId,
                dv.fingerprint = $fingerprint,
                dv.os = $os,
                dv.firstSeenAt = datetime($firstSeenAt)""";

    public TradutorDevice() {
        super("Device", Set.of("device.created", "device.updated"), "device.deleted");
    }

    @Override
    Device montar(UUID id, Map<String, Object> dados, MapeadorIds ids) {
        return new Device(id, Dados.texto(dados, "fingerprint"), Dados.textoOpcional(dados, "os"),
                Dados.instante(dados, "firstSeenAt"));
    }

    @Override
    Device soId(UUID id) {
        return new Device(id, null, null, null);
    }

    @Override
    UUID idDe(Device d) {
        return d.id();
    }

    @Override
    ComandoNeo4j gravar(Device d, long pgId) {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("id", d.id().toString());
        p.put("pgId", pgId);
        p.put("fingerprint", d.fingerprint());
        p.put("os", d.os());
        p.put("firstSeenAt", d.firstSeenAt().toString());
        return new ComandoNeo4j(UPSERT, p);
    }
}
