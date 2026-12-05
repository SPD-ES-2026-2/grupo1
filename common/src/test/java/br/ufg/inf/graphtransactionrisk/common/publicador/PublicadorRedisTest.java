package br.ufg.inf.graphtransactionrisk.common.publicador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.ufg.inf.graphtransactionrisk.common.evento.CrudOperation;
import br.ufg.inf.graphtransactionrisk.common.evento.JsonEventos;
import io.lettuce.core.RedisClient;
import io.lettuce.core.pubsub.RedisPubSubAdapter;
import io.lettuce.core.pubsub.StatefulRedisPubSubConnection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

class PublicadorRedisTest {

    private static CrudOperation evento() {
        return CrudOperation.doDesktop("customer.created", "Customer", 7L,
                Map.of("name", "Maria", "document", "123"));
    }

    // Falhas de conexão (Redis indisponível) são testadas sem rede em PublicadorRedisMockTest.

    @Test
    void construtor_rejeita_uri_ou_canal_nulos() {
        assertThrows(NullPointerException.class, () -> new PublicadorRedis(null, "spd.teste"));
        assertThrows(NullPointerException.class, () -> new PublicadorRedis("redis://localhost:6379", null));
    }

    /** A conexão é preguiçosa: criar e fechar não exige Redis no ar (o desktop sobe sem Redis). */
    @Test
    void deAmbiente_cria_o_publicador_sem_conectar() {
        PublicadorRedis publicador = PublicadorRedis.deAmbiente("spd.teste");

        assertNotNull(publicador);
        publicador.close();
    }

    /** Usa o construtor público (cliente Lettuce real), mas não chega a conectar. */
    @Test
    void publicador_fechado_nao_publica() {
        PublicadorRedis publicador = new PublicadorRedis("redis://localhost:1", "spd.teste");
        publicador.close();

        CompletableFuture<Long> futuro = publicador.publicar(evento());

        assertTrue(futuro.isCompletedExceptionally());
    }

    /** Teste de integração: rode com REDIS_URI=redis://localhost:6379 (docker compose up redis). */
    @Test
    @EnabledIfEnvironmentVariable(named = "REDIS_URI", matches = ".+")
    void entrega_o_evento_ao_assinante_do_canal() throws Exception {
        String uri = System.getenv("REDIS_URI");
        String canal = "spd.teste." + UUID.randomUUID();
        CompletableFuture<String> recebida = new CompletableFuture<>();

        RedisClient assinante = RedisClient.create();
        try (StatefulRedisPubSubConnection<String, String> conexao = assinante.connectPubSub(
                io.lettuce.core.RedisURI.create(uri)); PublicadorRedis publicador = new PublicadorRedis(uri, canal)) {
            conexao.addListener(new RedisPubSubAdapter<>() {
                @Override
                public void message(String c, String mensagem) {
                    recebida.complete(mensagem);
                }
            });
            conexao.sync().subscribe(canal);

            CrudOperation enviado = evento();
            long assinantes = publicador.publicar(enviado).get(10, TimeUnit.SECONDS);

            assertEquals(1L, assinantes);
            assertEquals(enviado, JsonEventos.deJson(recebida.get(10, TimeUnit.SECONDS)));
        } finally {
            assinante.shutdown();
        }
    }
}