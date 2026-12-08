package br.ufg.inf.graphtransactionrisk.integrador.canonico;

import java.util.Objects;

/**
 * Endereço do cliente: objeto de valor do {@link Customer} (relação 1:1). Não tem UUID nem linha em
 * {@code integracao.id_mapping}; é criado, alterado e excluído junto com o cliente. Todos os campos
 * são obrigatórios, como na tabela {@code address} do PostgreSQL.
 */
public record Address(String street, String number, String city, String state, String zipCode) {

    public Address {
        Objects.requireNonNull(street, "street");
        Objects.requireNonNull(number, "number");
        Objects.requireNonNull(city, "city");
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(zipCode, "zipCode");
    }
}
