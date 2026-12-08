package br.ufg.inf.graphtransactionrisk.desktop.infra;

import java.nio.file.Path;
import java.util.Map;

public record ConfiguracaoApi(String urlBase) {

    public static ConfiguracaoApi carregar() {
        return carregar(System.getenv(), Path.of("").toAbsolutePath());
    }

    static ConfiguracaoApi carregar(Map<String, String> ambiente, Path pasta) {
        ArquivoEnv env = ArquivoEnv.carregar(ambiente, pasta);
        String url = env.valor("API_URL", "http://localhost:8080");
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        return new ConfiguracaoApi(url);
    }
}
