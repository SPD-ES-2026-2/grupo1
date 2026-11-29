package br.ufg.inf.graphtransactionrisk.desktop.repositorio;

import java.util.Map;

public record EventoCrud(String tipoEvento, String entidade, Object pgId, Map<String, Object> dados) {
}
