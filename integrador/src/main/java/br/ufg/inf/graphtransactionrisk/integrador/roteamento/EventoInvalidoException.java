package br.ufg.inf.graphtransactionrisk.integrador.roteamento;

/**
 * Evento que não pode ser processado: JSON malformado ou vazio, envelope incompleto,
 * {@code schemaVersion} desconhecido, tipo de evento sem tradutor ou dados inválidos. A mensagem
 * traz o motivo e o início do JSON original (no máximo {@value #LIMITE} caracteres).
 */
public class EventoInvalidoException extends RuntimeException {

    static final int LIMITE = 200;

    private final String motivo;

    public EventoInvalidoException(String motivo, String json) {
        this(motivo, json, null);
    }

    public EventoInvalidoException(String motivo, String json, Throwable causa) {
        super("Evento inválido: " + motivo + ". Início do JSON: " + inicio(json), causa);
        this.motivo = motivo;
    }

    /** Só o motivo, sem o JSON. */
    public String motivo() {
        return motivo;
    }

    static String inicio(String texto) {
        if (texto == null) {
            return "null";
        }
        return texto.length() <= LIMITE ? texto : texto.substring(0, LIMITE) + "...";
    }
}
