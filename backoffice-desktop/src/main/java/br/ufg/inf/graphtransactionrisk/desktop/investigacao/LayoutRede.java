package br.ufg.inf.graphtransactionrisk.desktop.investigacao;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class LayoutRede {

    public enum Tipo {
        DISPOSITIVO_ANALISADO,
        CONTA,
        OUTRO_DISPOSITIVO
    }

    public record No(String chave, Tipo tipo, String rotulo, String detalhe, double x, double y) {
    }

    public record Aresta(String de, String para) {
    }

    public record Rede(List<No> nos, List<Aresta> arestas) {

        public long contar(Tipo tipo) {
            return nos.stream().filter(n -> n.tipo() == tipo).count();
        }
    }

    static final double RAIO_CONTAS = 0.55;
    static final double RAIO_CONTAS_SEM_OUTROS = 0.85;
    static final double RAIO_OUTROS = 0.95;

    private LayoutRede() {
    }

    public static Rede montar(DispositivoCompartilhado analisado, List<ContaDoDispositivo> contas,
                              List<DispositivoCompartilhado> todos) {
        List<No> nos = new ArrayList<>();
        List<Aresta> arestas = new ArrayList<>();
        String centro = "d:" + analisado.id();
        nos.add(new No(centro, Tipo.DISPOSITIVO_ANALISADO, analisado.identificador(),
                contas.size() + " contas", 0, 0));

        Set<String> idsDasContas = new LinkedHashSet<>();
        contas.forEach(c -> idsDasContas.add(c.conta()));
        List<DispositivoCompartilhado> relacionados = new ArrayList<>();
        for (DispositivoCompartilhado outro : todos) {
            if (outro.id() != null && !outro.id().equals(analisado.id())
                    && outro.contas().stream().anyMatch(idsDasContas::contains)) {
                relacionados.add(outro);
            }
        }
        double raioContas = relacionados.isEmpty() ? RAIO_CONTAS_SEM_OUTROS : RAIO_CONTAS;

        Map<String, Double> anguloDaConta = new LinkedHashMap<>();
        for (int i = 0; i < contas.size(); i++) {
            ContaDoDispositivo conta = contas.get(i);
            double angulo = -Math.PI / 2 + 2 * Math.PI * i / contas.size();
            String chave = "c:" + conta.conta();
            anguloDaConta.put(conta.conta(), angulo);
            nos.add(new No(chave, Tipo.CONTA, conta.rotulo(), conta.titular() == null ? "" : conta.titular(),
                    raioContas * Math.cos(angulo), raioContas * Math.sin(angulo)));
            arestas.add(new Aresta(centro, chave));
        }

        for (int i = 0; i < relacionados.size(); i++) {
            DispositivoCompartilhado outro = relacionados.get(i);
            Set<String> ligadas = new LinkedHashSet<>(outro.contas());
            ligadas.retainAll(anguloDaConta.keySet());
            double angulo = anguloMedio(ligadas.stream().map(anguloDaConta::get).toList(), i, relacionados.size());
            String chave = "d:" + outro.id();
            nos.add(new No(chave, Tipo.OUTRO_DISPOSITIVO, outro.identificador(), outro.qtdContas() + " contas",
                    RAIO_OUTROS * Math.cos(angulo), RAIO_OUTROS * Math.sin(angulo)));
            for (String conta : ligadas) {
                arestas.add(new Aresta(chave, "c:" + conta));
            }
        }
        return new Rede(List.copyOf(nos), List.copyOf(arestas));
    }

    private static double anguloMedio(List<Double> angulos, int indice, int total) {
        if (angulos.isEmpty()) {
            return -Math.PI / 2 + 2 * Math.PI * indice / total;
        }
        double seno = 0;
        double cosseno = 0;
        for (double a : angulos) {
            seno += Math.sin(a);
            cosseno += Math.cos(a);
        }
        if (Math.abs(seno) < 1e-9 && Math.abs(cosseno) < 1e-9) {
            return angulos.get(0);
        }
        return Math.atan2(seno, cosseno);
    }
}
