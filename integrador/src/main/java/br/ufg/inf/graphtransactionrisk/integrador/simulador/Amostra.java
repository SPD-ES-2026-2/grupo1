package br.ufg.inf.graphtransactionrisk.integrador.simulador;

import java.util.List;

/**
 * Resultado de uma requisição de avaliação.
 *
 * @param latenciaNanos  do instante agendado até a resposta (na carga com taxa fixa, inclui a espera do
 *                       cliente quando o servidor atrasa; ver {@link ExecutorCarga})
 * @param servicoNanos   do envio até a resposta (sem a espera antes do envio)
 * @param status         status HTTP, ou 0 se a requisição falhou sem resposta
 * @param completa       {@code false} quando o motor esgotou o tempo limite ({@code TEMPO_ESGOTADO})
 * @param decisao        {@code APROVAR}, {@code REVISAR} ou {@code BLOQUEAR}; nulo em erro
 * @param motorMs        tempo do motor de regras no servidor (cabeçalho {@code Server-Timing}), ou
 *                       {@code NaN} se ausente
 * @param gravacaoMs     tempo da gravação da decisão no servidor, ou {@code NaN} se ausente
 * @param erro           mensagem de erro, ou nulo
 */
public record Amostra(TipoTransacao tipo, long latenciaNanos, long servicoNanos, int status, boolean completa,
                      String decisao, List<String> regras, double motorMs, double gravacaoMs, String erro) {

    public boolean sucesso() {
        return status == 200 && erro == null;
    }

    public double latenciaMs() {
        return latenciaNanos / 1e6;
    }

    public double servicoMs() {
        return servicoNanos / 1e6;
    }

    static Amostra falha(TipoTransacao tipo, long latenciaNanos, long servicoNanos, int status, String erro) {
        return new Amostra(tipo, latenciaNanos, servicoNanos, status, false, null, List.of(),
                Double.NaN, Double.NaN, erro);
    }
}
