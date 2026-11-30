package br.ufg.inf.graphtransactionrisk.desktop.infra;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public record ConfiguracaoBanco(String host, String porta, String banco, String usuario, String senha) {

    public static ConfiguracaoBanco carregar() {
        Map<String, String> arquivo = lerArquivoEnv();
        String senha = valor("POSTGRES_PASSWORD", arquivo, null);
        if (senha == null) {
            throw new IllegalStateException(
                    "Defina POSTGRES_PASSWORD no ambiente ou em um arquivo .env na raiz do projeto");
        }
        return new ConfiguracaoBanco(
                valor("POSTGRES_HOST", arquivo, "localhost"),
                valor("POSTGRES_PORT", arquivo, "5432"),
                valor("POSTGRES_DB", arquivo, "risco"),
                valor("POSTGRES_USER", arquivo, "risco"),
                senha);
    }

    public String url() {
        return "jdbc:postgresql://" + host + ":" + porta + "/" + banco;
    }

    private static String valor(String chave, Map<String, String> arquivo, String padrao) {
        String ambiente = System.getenv(chave);
        if (ambiente != null && !ambiente.isBlank()) {
            return ambiente;
        }
        return arquivo.getOrDefault(chave, padrao);
    }

    private static Map<String, String> lerArquivoEnv() {
        Map<String, String> valores = new HashMap<>();
        Path pasta = Path.of("").toAbsolutePath();
        while (pasta != null) {
            Path env = pasta.resolve(".env");
            if (Files.isRegularFile(env)) {
                try {
                    List<String> linhas = Files.readAllLines(env);
                    for (String linha : linhas) {
                        String limpa = linha.strip();
                        int igual = limpa.indexOf('=');
                        if (!limpa.isEmpty() && !limpa.startsWith("#") && igual > 0) {
                            valores.put(limpa.substring(0, igual).strip(), limpa.substring(igual + 1).strip());
                        }
                    }
                } catch (IOException e) {
                    throw new IllegalStateException("Não foi possível ler " + env, e);
                }
                return valores;
            }
            pasta = pasta.getParent();
        }
        return valores;
    }
}
