package br.ufg.inf.graphtransactionrisk.desktop.repositorio;

import java.util.Map;

public interface ConversorEvento<T> {

    String entidade();

    String tipoEvento(Operacao operacao);

    Object pgId(T entidade);

    Map<String, Object> dados(T entidade, Operacao operacao);

    static <T> ConversorEvento<T> semEventos() {
        return new ConversorEvento<>() {
            @Override
            public String entidade() {
                return null;
            }

            @Override
            public String tipoEvento(Operacao operacao) {
                return null;
            }

            @Override
            public Object pgId(T entidade) {
                return null;
            }

            @Override
            public Map<String, Object> dados(T entidade, Operacao operacao) {
                return Map.of();
            }
        };
    }
}
