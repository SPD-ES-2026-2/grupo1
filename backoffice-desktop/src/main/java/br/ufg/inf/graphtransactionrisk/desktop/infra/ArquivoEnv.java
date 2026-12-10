package br.ufg.inf.graphtransactionrisk.desktop.infra;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class ArquivoEnv {

    private final Map<String, String> ambiente;
    private final Map<String, String> arquivo;

    private ArquivoEnv(Map<String, String> ambiente, Map<String, String> arquivo) {
        this.ambiente = ambiente;
        this.arquivo = arquivo;
    }

    static ArquivoEnv carregar(Map<String, String> ambiente, Path pasta) {
        return new ArquivoEnv(ambiente, ler(pasta));
    }

    String valor(String chave, String padrao) {
        String doAmbiente = ambiente.get(chave);
        if (doAmbiente != null && !doAmbiente.isBlank()) {
            return doAmbiente;
        }
        return arquivo.getOrDefault(chave, padrao);
    }

    private static Map<String, String> ler(Path inicio) {
        Map<String, String> valores = new HashMap<>();
        Path pasta = inicio;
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
