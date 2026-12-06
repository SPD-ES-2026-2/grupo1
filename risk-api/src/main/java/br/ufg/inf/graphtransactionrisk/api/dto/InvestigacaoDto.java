package br.ufg.inf.graphtransactionrisk.api.dto;

import java.util.List;

/** Resultados das consultas de investigação (docs/modelo-grafo.md, seção 7). */
public final class InvestigacaoDto {

    private InvestigacaoDto() { }

    /**
     * Dispositivo usado por várias contas. O {@code fingerprint} é nulo em dispositivos "esboço" que o
     * integrador cria só com o {@code id}; use o {@code id} para consultá-los.
     */
    public record DispositivoCompartilhado(String id, String fingerprint, long qtdContas, List<String> contas) { }

    /** Conta ligada a um dispositivo suspeito, com o titular (se houver). */
    public record ContaDoDispositivo(String conta, String numero, String titular) { }

    /**
     * Ciclo de transferências. {@code contas} começa na conta de menor id e termina repetindo-a,
     * por isso tem {@code qtdTransferencias + 1} posições.
     */
    public record Ciclo(List<String> contas, long qtdTransferencias, double valorTotal) { }

    public record ContaLaranja(String conta, long qtdOrigens, double totalEntrada, double totalSaida,
            double razaoRepasse) { }
}
