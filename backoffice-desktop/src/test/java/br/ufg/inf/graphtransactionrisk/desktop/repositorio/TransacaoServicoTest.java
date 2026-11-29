package br.ufg.inf.graphtransactionrisk.desktop.repositorio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.ufg.inf.graphtransactionrisk.desktop.modelo.Cliente;
import br.ufg.inf.graphtransactionrisk.desktop.modelo.Conta;
import br.ufg.inf.graphtransactionrisk.desktop.modelo.Dispositivo;
import br.ufg.inf.graphtransactionrisk.desktop.modelo.Endereco;
import br.ufg.inf.graphtransactionrisk.desktop.modelo.Transacao;
import br.ufg.inf.graphtransactionrisk.desktop.modelo.UsoDispositivo;
import br.ufg.inf.graphtransactionrisk.desktop.modelo.UsoDispositivoId;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TransacaoServicoTest {

    private static EntityManagerFactory fabrica;

    private final List<EventoCrud> eventos = new ArrayList<>();
    private TransacaoServico servico;
    private RepositorioGenerico<Cliente, Long> clientes;
    private RepositorioGenerico<Conta, Long> contas;
    private RepositorioGenerico<Dispositivo, Long> dispositivos;
    private RepositorioGenerico<UsoDispositivo, UsoDispositivoId> usos;

    @BeforeAll
    static void sobeBanco() {
        fabrica = Persistence.createEntityManagerFactory("backoffice", Map.of(
                "jakarta.persistence.jdbc.driver", "org.h2.Driver",
                "jakarta.persistence.jdbc.url", "jdbc:h2:mem:servico;DB_CLOSE_DELAY=-1",
                "jakarta.persistence.jdbc.user", "sa",
                "jakarta.persistence.jdbc.password", "",
                "hibernate.hbm2ddl.auto", "create-drop"));
    }

    @AfterAll
    static void fecha() {
        fabrica.close();
    }

    @BeforeEach
    void preparar() {
        PublicadorEventos publicador = eventos::add;
        servico = new TransacaoServico(fabrica, publicador);
        clientes = new RepositorioGenerico<>(fabrica, Cliente.class, ConversorEvento.semEventos(), publicador);
        contas = new RepositorioGenerico<>(fabrica, Conta.class, ConversorEvento.semEventos(), publicador);
        dispositivos = new RepositorioGenerico<>(fabrica, Dispositivo.class, ConversorEvento.semEventos(), publicador);
        usos = new RepositorioGenerico<>(fabrica, UsoDispositivo.class, ConversorEvento.semEventos(), publicador);
    }

    private Conta novaConta(String numero) {
        Endereco endereco = new Endereco();
        endereco.setStreet("Rua A");
        endereco.setNumber("1");
        endereco.setCity("Goiânia");
        endereco.setState("GO");
        endereco.setZipCode("74000-000");
        Cliente cliente = new Cliente();
        cliente.setName("Maria " + numero);
        cliente.setDocument("doc-" + numero);
        cliente.setEndereco(endereco);
        cliente = clientes.criar(cliente);
        Conta conta = new Conta();
        conta.setCliente(cliente);
        conta.setNumber(numero);
        return contas.criar(conta);
    }

    private Dispositivo novoDispositivo(String fingerprint) {
        Dispositivo dispositivo = new Dispositivo();
        dispositivo.setFingerprint(fingerprint);
        return dispositivos.criar(dispositivo);
    }

    private Transacao transacao(Conta origem, Conta destino, Dispositivo dispositivo, Instant momento) {
        Transacao t = new Transacao();
        t.setOrigem(origem);
        t.setDestino(destino);
        t.setDispositivo(dispositivo);
        t.setAmount(new BigDecimal("100.00"));
        t.setChannel("app");
        t.setTimestamp(momento);
        return t;
    }

    @Test
    void primeiraTransacaoComDispositivoCriaOVinculoEPublicaOsDoisEventosEmOrdem() {
        Conta origem = novaConta("srv-1");
        Conta destino = novaConta("srv-2");
        Dispositivo dispositivo = novoDispositivo("fp-srv-1");
        Instant momento = Instant.parse("2026-11-29T12:00:00Z");

        Transacao salva = servico.registrar(transacao(origem, destino, dispositivo, momento));

        UsoDispositivo uso = usos.buscarPorId(new UsoDispositivoId(origem.getId(), dispositivo.getId())).orElseThrow();
        assertEquals(momento, uso.getFirstSeen());
        assertEquals(momento, uso.getLastSeen());
        assertEquals(List.of("account_device.linked", "transaction.created"),
                eventos.stream().map(EventoCrud::tipoEvento).toList());
        assertEquals(origem.getId(), eventos.get(0).dados().get("accountPgId"));
        assertEquals(dispositivo.getId(), eventos.get(0).dados().get("devicePgId"));
        assertEquals(salva.getId(), eventos.get(1).pgId());
        assertEquals(dispositivo.getId(), eventos.get(1).dados().get("devicePgId"));
    }

    @Test
    void novaTransacaoNoMesmoDispositivoSoAtualizaOUltimoUso() {
        Conta origem = novaConta("srv-3");
        Conta destino = novaConta("srv-4");
        Dispositivo dispositivo = novoDispositivo("fp-srv-2");
        Instant primeiro = Instant.parse("2026-11-29T12:00:00Z");
        Instant segundo = Instant.parse("2026-11-29T13:30:00Z");
        servico.registrar(transacao(origem, destino, dispositivo, primeiro));
        eventos.clear();

        servico.registrar(transacao(origem, destino, dispositivo, segundo));

        UsoDispositivo uso = usos.buscarPorId(new UsoDispositivoId(origem.getId(), dispositivo.getId())).orElseThrow();
        assertEquals(primeiro, uso.getFirstSeen());
        assertEquals(segundo, uso.getLastSeen());
        assertEquals(List.of("account_device.linked", "transaction.created"),
                eventos.stream().map(EventoCrud::tipoEvento).toList());
        assertEquals(segundo.toString(), eventos.get(0).dados().get("lastSeen"));
        assertEquals(primeiro.toString(), eventos.get(0).dados().get("firstSeen"));
    }

    @Test
    void transacaoSemDispositivoPublicaSoOEventoDaTransacao() {
        Conta origem = novaConta("srv-5");
        Conta destino = novaConta("srv-6");

        servico.registrar(transacao(origem, destino, null, Instant.now()));

        assertEquals(List.of("transaction.created"), eventos.stream().map(EventoCrud::tipoEvento).toList());
        assertTrue(usos.listarTodos().stream().noneMatch(u -> u.getId().getContaId().equals(origem.getId())));
    }
}
