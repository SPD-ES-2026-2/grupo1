package br.ufg.inf.graphtransactionrisk.integrador.mapeamento;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * {@link MapeadorIds} em JDBC sobre {@code integracao.id_mapping} (schema em
 * {@code db/schema-integracao.sql}). Abre uma conexão por operação e a fecha ao final; sem pool.
 *
 * <p>A criação é segura sob concorrência: {@code INSERT ... ON CONFLICT DO NOTHING} seguido de
 * {@code SELECT}, então dois integradores que vejam o mesmo {@code pgId} ao mesmo tempo acabam com o
 * mesmo UUID (o da linha que entrou primeiro), graças a {@code UNIQUE (entity_type, pg_id)}.
 */
public final class MapeadorIdsJdbc implements MapeadorIds {

    static final String SCRIPT_ESQUEMA = "/db/schema-integracao.sql";

    static final String SELECIONAR =
            "SELECT canonical_id FROM integracao.id_mapping WHERE entity_type = ? AND pg_id = ?";
    static final String INSERIR =
            "INSERT INTO integracao.id_mapping (canonical_id, entity_type, pg_id) VALUES (?, ?, ?) "
                    + "ON CONFLICT DO NOTHING";
    static final String MARCAR_APLICADO =
            "UPDATE integracao.id_mapping SET last_occurred_at = ? WHERE entity_type = ? AND pg_id = ? "
                    + "AND (last_occurred_at IS NULL OR last_occurred_at < ?)";

    private static final System.Logger LOG = System.getLogger(MapeadorIdsJdbc.class.getName());

    private final Supplier<Connection> conexoes;
    private final Supplier<UUID> novosIds;

    /** @param conexoes fornece uma conexão nova a cada chamada; o mapeador a fecha */
    public MapeadorIdsJdbc(Supplier<Connection> conexoes) {
        this(conexoes, UUID::randomUUID);
    }

    /** Para testes: gerador de UUID previsível. */
    MapeadorIdsJdbc(Supplier<Connection> conexoes, Supplier<UUID> novosIds) {
        this.conexoes = Objects.requireNonNull(conexoes, "conexoes");
        this.novosIds = Objects.requireNonNull(novosIds, "novosIds");
    }

    /** Mapeador que abre conexões com {@link DriverManager}. */
    public static MapeadorIdsJdbc comDriverManager(String url, String usuario, String senha) {
        return new MapeadorIdsJdbc(() -> {
            try {
                return DriverManager.getConnection(url, usuario, senha);
            } catch (SQLException e) {
                throw new MapeamentoIdsException("Não foi possível conectar ao PostgreSQL em " + url + ": "
                        + e.getMessage(), e);
            }
        });
    }

    /** Cria o schema {@code integracao} e suas tabelas, se ainda não existirem (script idempotente). */
    public void garantirEsquema() {
        String script = lerScript();
        try (Connection c = abrir(); Statement st = c.createStatement()) {
            st.execute(script);
        } catch (SQLException e) {
            throw falha("criar o schema integracao", e);
        }
    }

    static String lerScript() {
        try (InputStream in = MapeadorIdsJdbc.class.getResourceAsStream(SCRIPT_ESQUEMA)) {
            if (in == null) {
                throw new MapeamentoIdsException("Recurso não encontrado: " + SCRIPT_ESQUEMA);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new MapeamentoIdsException("Falha ao ler " + SCRIPT_ESQUEMA, e);
        }
    }

    @Override
    public UUID resolverOuCriar(String entityType, long pgId) {
        try (Connection c = abrir()) {
            Optional<UUID> existente = selecionar(c, entityType, pgId);
            if (existente.isPresent()) {
                return existente.get();
            }
            try (PreparedStatement ps = c.prepareStatement(INSERIR)) {
                ps.setObject(1, novosIds.get());
                ps.setString(2, entityType);
                ps.setLong(3, pgId);
                ps.executeUpdate(); // 0 linhas: outro processo criou antes (ON CONFLICT)
            }
            return selecionar(c, entityType, pgId).orElseThrow(() -> new MapeamentoIdsException(
                    "Mapeamento de " + entityType + " pgId=" + pgId + " não encontrado logo após a inserção"));
        } catch (SQLException e) {
            throw falha("resolver o UUID de " + entityType + " pgId=" + pgId, e);
        }
    }

    @Override
    public Optional<UUID> buscar(String entityType, long pgId) {
        try (Connection c = abrir()) {
            return selecionar(c, entityType, pgId);
        } catch (SQLException e) {
            throw falha("buscar o UUID de " + entityType + " pgId=" + pgId, e);
        }
    }

    @Override
    public ResultadoAplicacao aplicarSeMaisRecente(String entityType, long pgId, Instant occurredAt,
                                                   Runnable escrita) {
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(escrita, "escrita");
        try (Connection c = abrir()) {
            c.setAutoCommit(false);
            try {
                int alteradas;
                try (PreparedStatement ps = c.prepareStatement(MARCAR_APLICADO)) {
                    OffsetDateTime momento = OffsetDateTime.ofInstant(occurredAt, ZoneOffset.UTC);
                    ps.setObject(1, momento);
                    ps.setString(2, entityType);
                    ps.setLong(3, pgId);
                    ps.setObject(4, momento);
                    alteradas = ps.executeUpdate();
                }
                if (alteradas == 0) {
                    c.rollback();
                    return ResultadoAplicacao.OBSOLETO;
                }
                // A linha fica travada até o commit: eventos da mesma entidade não se cruzam.
                escrita.run();
                c.commit();
                return ResultadoAplicacao.APLICADO;
            } catch (SQLException | RuntimeException e) {
                desfazer(c);
                throw e;
            }
        } catch (SQLException e) {
            throw falha("registrar last_occurred_at de " + entityType + " pgId=" + pgId, e);
        }
    }

    private Connection abrir() {
        Connection c = conexoes.get();
        if (c == null) {
            throw new MapeamentoIdsException("O fornecedor de conexões devolveu null");
        }
        return c;
    }

    private static Optional<UUID> selecionar(Connection c, String entityType, long pgId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECIONAR)) {
            ps.setString(1, entityType);
            ps.setLong(2, pgId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getObject(1, UUID.class)) : Optional.empty();
            }
        }
    }

    private static void desfazer(Connection c) {
        try {
            c.rollback();
        } catch (SQLException e) {
            LOG.log(System.Logger.Level.WARNING, "Falha ao desfazer a transação do id_mapping: " + e.getMessage());
        }
    }

    private static MapeamentoIdsException falha(String acao, SQLException e) {
        return new MapeamentoIdsException("Falha ao " + acao + " em integracao.id_mapping: " + e.getMessage(), e);
    }
}
