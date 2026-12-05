package br.ufg.inf.graphtransactionrisk.integrador.traducao;

import br.ufg.inf.graphtransactionrisk.common.evento.CrudOperation;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Map;

/** Leitura validada dos campos de {@code payload.data} (formato do desktop, docs/esquema-eventos.md). */
final class Dados {

    private Dados() {
    }

    static void exigirDesktop(CrudOperation evento) {
        if (evento.source() != CrudOperation.Source.DESKTOP) {
            throw new DadoInvalidoException("source deveria ser desktop, veio " + evento.source());
        }
    }

    static long pgIdDoPayload(CrudOperation evento) {
        Long pgId = evento.payload().pgId();
        if (pgId == null || pgId <= 0) {
            throw new DadoInvalidoException("payload.pgId ausente ou inválido: " + pgId);
        }
        return pgId;
    }

    static String texto(Map<String, Object> dados, String campo) {
        String valor = textoOpcional(dados, campo);
        if (valor == null) {
            throw ausente(campo);
        }
        return valor;
    }

    static String textoOpcional(Map<String, Object> dados, String campo) {
        Object valor = dados.get(campo);
        if (valor == null) {
            return null;
        }
        String texto = valor.toString();
        return texto.isBlank() ? null : texto;
    }

    static Instant instante(Map<String, Object> dados, String campo) {
        Instant valor = instanteOpcional(dados, campo);
        if (valor == null) {
            throw ausente(campo);
        }
        return valor;
    }

    static Instant instanteOpcional(Map<String, Object> dados, String campo) {
        String texto = textoOpcional(dados, campo);
        if (texto == null) {
            return null;
        }
        try {
            return Instant.parse(texto);
        } catch (DateTimeParseException e) {
            throw new DadoInvalidoException("data/hora inválida em " + campo + ": " + texto, e);
        }
    }

    static long id(Map<String, Object> dados, String campo) {
        Long valor = idOpcional(dados, campo);
        if (valor == null) {
            throw ausente(campo);
        }
        return valor;
    }

    static Long idOpcional(Map<String, Object> dados, String campo) {
        Object valor = dados.get(campo);
        if (valor == null) {
            return null;
        }
        long id;
        if (valor instanceof Long || valor instanceof Integer || valor instanceof Short) {
            id = ((Number) valor).longValue();
        } else if (valor instanceof Number n && n.doubleValue() == Math.rint(n.doubleValue())) {
            id = n.longValue();
        } else {
            try {
                id = Long.parseLong(valor.toString().strip());
            } catch (NumberFormatException e) {
                throw new DadoInvalidoException("ID inválido em " + campo + ": " + valor, e);
            }
        }
        if (id <= 0) {
            throw new DadoInvalidoException("ID inválido em " + campo + ": " + valor);
        }
        return id;
    }

    static BigDecimal decimal(Map<String, Object> dados, String campo) {
        String texto = texto(dados, campo);
        try {
            return new BigDecimal(texto.strip());
        } catch (NumberFormatException e) {
            throw new DadoInvalidoException("valor decimal inválido em " + campo + ": " + texto, e);
        }
    }

    private static DadoInvalidoException ausente(String campo) {
        return new DadoInvalidoException("campo obrigatório ausente em payload.data: " + campo);
    }
}
