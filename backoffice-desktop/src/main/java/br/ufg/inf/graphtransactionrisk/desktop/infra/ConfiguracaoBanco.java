package br.ufg.inf.graphtransactionrisk.desktop.infra;

import java.nio.file.Path;
import java.util.Map;

public record ConfiguracaoBanco(String host, String porta, String banco, String usuario, String senha) {

    public static ConfiguracaoBanco carregar() {
        return carregar(System.getenv(), Path.of("").toAbsolutePath());
    }

    static ConfiguracaoBanco carregar(Map<String, String> ambiente, Path pasta) {
        ArquivoEnv env = ArquivoEnv.carregar(ambiente, pasta);
        String senha = env.valor("POSTGRES_PASSWORD", null);
        if (senha == null) {
            throw new IllegalStateException(
                    "Defina POSTGRES_PASSWORD no ambiente ou em um arquivo .env na raiz do projeto");
        }
        return new ConfiguracaoBanco(
                env.valor("POSTGRES_HOST", "localhost"),
                env.valor("POSTGRES_PORT", "5432"),
                env.valor("POSTGRES_DB", "risco"),
                env.valor("POSTGRES_USER", "risco"),
                senha);
    }

    public String url() {
        return "jdbc:postgresql://" + host + ":" + porta + "/" + banco;
    }
}
