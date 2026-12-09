package br.ufg.inf.graphtransactionrisk.desktop.infra;

import java.nio.file.Path;
import java.util.Map;

public record ConfiguracaoRedis(String uri) {

    public static final String URI_PADRAO = "redis://localhost:6379";

    public static ConfiguracaoRedis carregar() {
        return carregar(System.getenv(), Path.of("").toAbsolutePath());
    }

    static ConfiguracaoRedis carregar(Map<String, String> ambiente, Path pasta) {
        return new ConfiguracaoRedis(ArquivoEnv.carregar(ambiente, pasta).valor("REDIS_URI", URI_PADRAO));
    }
}
