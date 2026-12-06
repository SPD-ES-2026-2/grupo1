package br.ufg.inf.graphtransactionrisk.integrador.traducao;

import br.ufg.inf.graphtransactionrisk.integrador.canonico.Customer;
import br.ufg.inf.graphtransactionrisk.integrador.mapeamento.MapeadorIds;
import br.ufg.inf.graphtransactionrisk.integrador.neo4j.ComandoNeo4j;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** {@code customer.created/updated/deleted} → nó {@code Customer} (docs/modelo-grafo.md, 6.1). */
public final class TradutorCustomer extends TradutorEntidade<Customer> {

    static final String UPSERT = """
            MERGE (c:Customer {id: $id})
            SET c.pgId = $pgId,
                c.name = $name,
                c.document = $document,
                c.createdAt = datetime($createdAt)""";

    public TradutorCustomer() {
        super("Customer", Set.of("customer.created", "customer.updated"), "customer.deleted");
    }

    @Override
    Customer montar(UUID id, Map<String, Object> dados, MapeadorIds ids) {
        return new Customer(id, Dados.texto(dados, "name"), Dados.texto(dados, "document"),
                Dados.instante(dados, "createdAt"));
    }

    @Override
    Customer soId(UUID id) {
        return new Customer(id, null, null, null);
    }

    @Override
    UUID idDe(Customer c) {
        return c.id();
    }

    @Override
    ComandoNeo4j gravar(Customer c, long pgId) {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("id", c.id().toString());
        p.put("pgId", pgId);
        p.put("name", c.name());
        p.put("document", c.document());
        p.put("createdAt", c.createdAt().toString());
        return new ComandoNeo4j(UPSERT, p);
    }
}
