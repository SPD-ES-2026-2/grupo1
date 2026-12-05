package br.ufg.inf.graphtransactionrisk.api;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.neo4j.Neo4jContainer;

/** Sobe a aplicação inteira contra um Neo4j real: CRUD + avaliação ponta a ponta. */
// Tempo limite folgado: o CI é lento e as primeiras consultas ao Neo4j são frias.
@SpringBootTest(properties = "risco.tempo-limite-ms=10000")
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class ApiIntegracaoTest {

    @Container
    @ServiceConnection
    static final Neo4jContainer NEO4J = new Neo4jContainer("neo4j:5.26-community").withoutAuthentication();

    @Autowired
    private MockMvc mvc;

    @Autowired
    private Neo4jClient neo4j;

    @BeforeEach
    void limpar() {
        neo4j.query("MATCH (n) DETACH DELETE n").run();
    }

    private ResultActions enviar(String metodo, String url, String corpo) throws Exception {
        var req = switch (metodo) {
            case "POST" -> post(url);
            case "PUT" -> put(url);
            default -> patch(url);
        };
        return mvc.perform(req.contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    @Test
    void crudDeCliente() throws Exception {
        enviar("POST", "/customers", """
                {"id":"c1","name":"Ana","document":"123"}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("c1"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
        enviar("POST", "/customers", """
                {"id":"c1","name":"Ana","document":"123"}""").andExpect(status().isConflict());
        enviar("POST", "/customers", """
                {"name":"","document":"1"}""").andExpect(status().isBadRequest());

        enviar("PUT", "/customers/c1", """
                {"name":"Ana Maria","document":"123"}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ana Maria"));
        mvc.perform(get("/customers")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/customers/c1")).andExpect(jsonPath("$.name").value("Ana Maria"));

        mvc.perform(delete("/customers/c1")).andExpect(status().isNoContent());
        mvc.perform(get("/customers/c1")).andExpect(status().isNotFound());
        mvc.perform(delete("/customers/c1")).andExpect(status().isNotFound());
    }

    @Test
    void contaVinculadaAoClienteEAoDispositivo() throws Exception {
        enviar("POST", "/customers", """
                {"id":"c1","name":"Ana","document":"123"}""").andExpect(status().isCreated());
        enviar("POST", "/accounts", """
                {"id":"a1","number":"0001","clienteId":"c1"}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ATIVA"));
        enviar("POST", "/accounts", """
                {"number":"0002","clienteId":"inexistente"}""").andExpect(status().isNotFound());
        enviar("POST", "/devices", """
                {"id":"d1","fingerprint":"fp-1","os":"Android"}""").andExpect(status().isCreated());
        enviar("POST", "/devices", """
                {"id":"d2","fingerprint":"fp-1"}""").andExpect(status().isConflict());

        enviar("PATCH", "/accounts/a1/status", """
                {"status":"BLOQUEADA"}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BLOQUEADA"));
        enviar("POST", "/accounts/a1/devices", """
                {"dispositivoId":"d1"}""").andExpect(status().isCreated());
        enviar("POST", "/accounts/a1/devices", """
                {"dispositivoId":"d1"}""").andExpect(status().isCreated());

        long vinculos = neo4j.query("""
                        MATCH (:Customer {id:'c1'})-[:OWNS]->(:Account {id:'a1'})
                              -[u:USES_DEVICE]->(:Device {id:'d1'})
                        RETURN count(u)""").fetchAs(Long.class).one().orElse(0L);
        org.junit.jupiter.api.Assertions.assertEquals(1, vinculos, "repetir o uso não duplica o vínculo");
        // Alterar a conta não pode apagar o vínculo com o titular.
        mvc.perform(get("/accounts/a1")).andExpect(status().isOk());
    }

    @Test
    void transacaoExigeContasExistentes() throws Exception {
        enviar("POST", "/accounts", """
                {"id":"a1","number":"1"}""").andExpect(status().isCreated());
        enviar("POST", "/transactions", """
                {"contaOrigemId":"a1","contaDestinoId":"nao-existe","amount":10}""")
                .andExpect(status().isNotFound());

        enviar("POST", "/accounts", """
                {"id":"a2","number":"2"}""").andExpect(status().isCreated());
        enviar("POST", "/transactions", """
                {"id":"t1","contaOrigemId":"a1","contaDestinoId":"a2","amount":10,"channel":"PIX"}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contaOrigemId").value("a1"))
                .andExpect(jsonPath("$.contaDestinoId").value("a2"))
                .andExpect(jsonPath("$.currency").value("BRL"));
        mvc.perform(get("/transactions/t1")).andExpect(jsonPath("$.channel").value("PIX"));
        mvc.perform(delete("/transactions/t1")).andExpect(status().isNoContent());
    }

    @Test
    void avaliaPontaAPontaEGravaADecisaoNoGrafo() throws Exception {
        enviar("POST", "/accounts", """
                {"id":"a1","number":"1"}""");
        enviar("POST", "/accounts", """
                {"id":"a2","number":"2"}""");
        enviar("POST", "/devices", """
                {"id":"d1","fingerprint":"fp-1"}""");
        enviar("POST", "/accounts/a1/devices", """
                {"dispositivoId":"d1"}""");

        // Valor alto (30) + dispositivo usado pela primeira vez há instantes (20) = 50 -> REVISAR
        enviar("POST", "/transactions/evaluate", """
                {"id":"t1","contaOrigemId":"a1","contaDestinoId":"a2","valor":9000,"dispositivoId":"d1"}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(50))
                .andExpect(jsonPath("$.decisao").value("REVISAR"))
                .andExpect(jsonPath("$.regras", hasItem("VALOR_ALTO")))
                .andExpect(jsonPath("$.regras", hasItem("DISPOSITIVO_NOVO")))
                .andExpect(jsonPath("$.completa").value(true));

        mvc.perform(get("/transactions/t1"))
                .andExpect(jsonPath("$.score").value(50))
                .andExpect(jsonPath("$.decision").value("REVISAR"))
                .andExpect(jsonPath("$.evaluatedAt").isNotEmpty());
    }

    @Test
    void investigaDispositivoCompartilhadoPeloEndpoint() throws Exception {
        enviar("POST", "/customers", """
                {"id":"c1","name":"Ana","document":"123"}""");
        enviar("POST", "/accounts", """
                {"id":"a1","number":"1","clienteId":"c1"}""");
        enviar("POST", "/accounts", """
                {"id":"a2","number":"2"}""");
        enviar("POST", "/devices", """
                {"id":"d1","fingerprint":"fp-1"}""");
        enviar("POST", "/accounts/a1/devices", """
                {"dispositivoId":"d1"}""");
        enviar("POST", "/accounts/a2/devices", """
                {"dispositivoId":"d1"}""");

        mvc.perform(get("/investigation/shared-devices"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].fingerprint").value("fp-1"))
                .andExpect(jsonPath("$[0].qtdContas").value(2));
        mvc.perform(get("/investigation/shared-devices/fp-1/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].titular").value("Ana"));
    }
}
