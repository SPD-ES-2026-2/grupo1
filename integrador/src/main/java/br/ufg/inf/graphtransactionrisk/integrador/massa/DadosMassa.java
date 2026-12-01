package br.ufg.inf.graphtransactionrisk.integrador.massa;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Conjunto de dados de demonstração, independente de banco. Cada registro tem uma {@code chave}
 * estável (ex.: {@code conta:007}); o ID canônico (UUID) é derivado da chave, então rodar a carga
 * de novo gera sempre os mesmos IDs.
 *
 * @param aneis grupos de contas de cada cenário de fraude (chave do cenário → chaves das contas)
 */
public record DadosMassa(
        List<Regra> regras,
        List<Cliente> clientes,
        List<Conta> contas,
        List<Dispositivo> dispositivos,
        List<Uso> usos,
        List<Transacao> transacoes,
        Map<String, List<String>> aneis) {

    /** Regra do catálogo (docs/regras-risco.md). */
    public record Regra(String codigo, String descricao, int peso) {
    }

    public record Cliente(String chave, String nome, String documento, Instant criadoEm,
                          String rua, String numero, String cidade, String uf, String cep) {
        public UUID id() {
            return idCanonico(chave);
        }
    }

    public record Conta(String chave, String clienteChave, String numero, String status, Instant abertaEm) {
        public UUID id() {
            return idCanonico(chave);
        }
    }

    public record Dispositivo(String chave, String fingerprint, String os, Instant primeiraVezEm) {
        public UUID id() {
            return idCanonico(chave);
        }
    }

    /** Uso de um dispositivo por uma conta (relação N:M). */
    public record Uso(String contaChave, String dispositivoChave, Instant primeiroUso, Instant ultimoUso) {
    }

    /**
     * Transação já avaliada: {@code regras}, {@code score} e {@code decisao} seguem o catálogo de regras.
     */
    public record Transacao(String chave, String origemChave, String destinoChave, String dispositivoChave,
                            BigDecimal valor, Instant momento, String canal,
                            List<String> regras, int score, String decisao) {
        public UUID id() {
            return idCanonico(chave);
        }
    }

    /** Momento em que a transação foi avaliada: logo depois de ocorrer. */
    public static Instant avaliadaEm(Transacao transacao) {
        return transacao.momento().plusMillis(150);
    }

    /** UUID determinístico a partir da chave. */
    public static UUID idCanonico(String chave) {
        return UUID.nameUUIDFromBytes(("spd-demo:" + chave).getBytes(StandardCharsets.UTF_8));
    }

    /** IDs canônicos de tudo que o gerador cria, usados para limpar a carga anterior. */
    public Set<UUID> todosOsIds() {
        Set<UUID> ids = new HashSet<>();
        clientes.forEach(c -> ids.add(c.id()));
        contas.forEach(c -> ids.add(c.id()));
        dispositivos.forEach(d -> ids.add(d.id()));
        transacoes.forEach(t -> ids.add(t.id()));
        return ids;
    }
}
