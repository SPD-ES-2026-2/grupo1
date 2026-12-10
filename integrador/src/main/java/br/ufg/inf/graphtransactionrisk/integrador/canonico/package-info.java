/**
 * Modelo canônico das entidades ({@code docs/modelo-canonico.md}).
 *
 * <p>Records imutáveis, identificados por UUID:
 * {@link br.ufg.inf.graphtransactionrisk.integrador.canonico.Customer} (com o
 * {@link br.ufg.inf.graphtransactionrisk.integrador.canonico.Address} como objeto de valor),
 * {@link br.ufg.inf.graphtransactionrisk.integrador.canonico.Account},
 * {@link br.ufg.inf.graphtransactionrisk.integrador.canonico.Device},
 * {@link br.ufg.inf.graphtransactionrisk.integrador.canonico.AccountDevice} (relação N:M, sem ID
 * próprio) e {@link br.ufg.inf.graphtransactionrisk.integrador.canonico.Transaction}. São o passo
 * intermediário dos tradutores, entre o evento e a escrita no destino. {@code RiskDecision}, também
 * descrito no documento, ainda não tem record aqui.
 */
package br.ufg.inf.graphtransactionrisk.integrador.canonico;
