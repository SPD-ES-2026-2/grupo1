package br.ufg.inf.graphtransactionrisk.riskengine;

import java.time.Instant;
import java.util.Optional;

public interface ConsultasGrafo {

    long transacoesEnviadas(String contaId, Instant desde, Instant ate);

    Optional<Instant> primeiroUsoDispositivo(String contaId, String dispositivoId);

    long outrasContasNoDispositivo(String contaId, String dispositivoId);

    boolean existeCaminho(String contaInicialId, String contaFinalId, Instant desde,
            int minTransferencias, int maxTransferencias);
}
