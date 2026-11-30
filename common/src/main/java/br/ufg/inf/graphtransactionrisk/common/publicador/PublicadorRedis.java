package br.ufg.inf.graphtransactionrisk.common.publicador;

import br.ufg.inf.graphtransactionrisk.common.evento.CrudOperation;
import br.ufg.inf.graphtransactionrisk.common.evento.JsonEventos;
import io.lettuce.core.ClientOptions;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import io.lettuce.core.SocketOptions;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.codec.StringCodec;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Publica eventos {@link CrudOperation} em um canal Redis Pub/Sub, de forma assíncrona (Lettuce).
 *
 * <p>{@link #publicar} nunca bloqueia nem lança exceção de rede: o resultado vem em um
 * {@link CompletableFuture} e falhas são registradas em log. A conexão é aberta na primeira
 * publicação (o desktop sobe mesmo com o Redis fora do ar) e refeita na publicação seguinte
 * se a tentativa falhar. Com a conexão caída, os comandos são rejeitados em vez de acumulados
 * na memória. Redis Pub/Sub não guarda mensagens: evento publicado sem Redis disponível se perde.
 */
public class PublicadorRedis implements AutoCloseable {

    public static final String URI_PADRAO = "redis://localhost:6379";

    private static final Logger LOG = LoggerFactory.getLogger(PublicadorRedis.class);

    private final RedisClient cliente;
    private final RedisURI uri;
    private final String canal;

    // protegidos por "this"
    private CompletableFuture<StatefulRedisConnection<String, String>> conexao;
    private boolean fechado;

    public PublicadorRedis(String redisUri, String canal) {
        this.uri = RedisURI.create(Objects.requireNonNull(redisUri, "redisUri"));
        this.canal = Objects.requireNonNull(canal, "canal");
        this.cliente = RedisClient.create();
        this.cliente.setOptions(ClientOptions.builder()
                .disconnectedBehavior(ClientOptions.DisconnectedBehavior.REJECT_COMMANDS)
                .socketOptions(SocketOptions.builder().connectTimeout(Duration.ofSeconds(2)).build())
                .build());
    }

    /** Usa a variável de ambiente {@code REDIS_URI}, ou {@value #URI_PADRAO} se não existir. */
    public static PublicadorRedis deAmbiente(String canal) {
        String uri = System.getenv("REDIS_URI");
        return new PublicadorRedis(uri == null || uri.isBlank() ? URI_PADRAO : uri, canal);
    }

    /**
     * Publica o evento sem bloquear.
     *
     * @return futuro com o número de assinantes que receberam a mensagem; completa com
     *         exceção se a serialização ou a publicação falharem
     */
    public CompletableFuture<Long> publicar(CrudOperation evento) {
        final String json;
        try {
            json = JsonEventos.paraJson(Objects.requireNonNull(evento, "evento"));
        } catch (RuntimeException e) {
            LOG.warn("Falha ao serializar o evento", e);
            return CompletableFuture.failedFuture(e);
        }

        return conexao()
                .thenCompose(c -> c.async().publish(canal, json))
                .whenComplete((assinantes, erro) -> {
                    if (erro != null) {
                        LOG.warn("Falha ao publicar {} (eventId={}) em {}: {}", evento.eventType(),
                                evento.eventId(), canal, erro.toString());
                    } else {
                        LOG.debug("Publicado {} (eventId={}) em {} para {} assinante(s)",
                                evento.eventType(), evento.eventId(), canal, assinantes);
                    }
                });
    }

    private synchronized CompletableFuture<StatefulRedisConnection<String, String>> conexao() {
        if (fechado) {
            return CompletableFuture.failedFuture(new IllegalStateException("Publicador fechado"));
        }
        if (conexao == null) {
            CompletableFuture<StatefulRedisConnection<String, String>> nova =
                    cliente.connectAsync(StringCodec.UTF8, uri).toCompletableFuture();
            conexao = nova;
            // se a conexão falhar, a próxima publicação tenta de novo
            nova.whenComplete((c, erro) -> {
                if (erro != null) {
                    esquecer(nova);
                }
            });
        }
        return conexao;
    }

    private synchronized void esquecer(CompletableFuture<?> falha) {
        if (conexao == falha) {
            conexao = null;
        }
    }

    @Override
    public void close() {
        CompletableFuture<StatefulRedisConnection<String, String>> atual;
        synchronized (this) {
            fechado = true;
            atual = conexao;
            conexao = null;
        }
        if (atual != null) {
            atual.thenAccept(c -> c.closeAsync());
        }
        cliente.shutdownAsync();
    }
}