package br.ufg.inf.graphtransactionrisk.integrador.roteamento;

import br.ufg.inf.graphtransactionrisk.common.evento.Canais;
import br.ufg.inf.graphtransactionrisk.integrador.entrada.EscutaRedis;
import br.ufg.inf.graphtransactionrisk.integrador.idempotencia.RepositorioEventosProcessados;
import br.ufg.inf.graphtransactionrisk.integrador.mapeamento.MapeadorIds;
import br.ufg.inf.graphtransactionrisk.integrador.neo4j.EscritorNeo4j;
import br.ufg.inf.graphtransactionrisk.integrador.traducao.Tradutor;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.apache.camel.Exchange;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.ChoiceDefinition;

/**
 * Rotas do integrador.
 *
 * <ul>
 *   <li>{@value #ID_ENTRADA}: consome {@value EscutaRedis#DESTINO} (corpo String JSON bruto e header
 *       {@value EscutaRedis#HEADER_CANAL}), valida o envelope ({@link ValidadorEnvelope}) e faz o
 *       Content-Based Router pelo canal: {@code spd.pg.events} segue para {@value #DESTINO_PG}; os
 *       demais canais são só registrados.</li>
 *   <li>{@value #ID_PG_PARA_NEO}: receptor idempotente ({@link VerificadorDuplicata}) → Message
 *       Router por {@code entityType} → tradutor da entidade → {@link AplicadorEscrita} (Neo4j) →
 *       {@link RegistradorProcessado}.</li>
 * </ul>
 *
 * <p>Idempotência (issue #39): o {@code eventId} é consultado em {@code processed_event} logo no
 * início de {@value #ID_PG_PARA_NEO}; se já estiver lá, a troca termina com {@code resultado} =
 * {@code DUPLICADO}, sem tradução nem escrita. O registro só acontece como último passo, depois de a
 * escrita terminar sem erro ({@code APLICADO} ou {@code OBSOLETO}). Vale só para
 * {@code spd.pg.events}: os demais canais ainda não têm tratamento e não são registrados.
 *
 * <p>Erros: evento inválido ou falha de escrita são registrados (WARNING, com o eventId quando há)
 * e descartados, sem derrubar a rota. Como a {@code onException} usa {@code handled(true)}, a
 * exceção interrompe a rota antes do {@link RegistradorProcessado}: o evento com falha não é
 * registrado e pode ser reprocessado. Retry e dead-letter ({@code spd.dlq}) ficam para a issue #42.
 */
public class RotaRoteamento extends RouteBuilder {

    public static final String ID_ENTRADA = "crud-entrada";
    public static final String ID_PG_PARA_NEO = "pg-para-neo";
    public static final String DESTINO_PG = "direct:pg-para-neo";

    private static final System.Logger LOG = System.getLogger(RotaRoteamento.class.getName());

    private final List<Tradutor<?>> tradutores;
    private final MapeadorIds ids;
    private final EscritorNeo4j escritor;
    private final RepositorioEventosProcessados processados;

    public RotaRoteamento(List<Tradutor<?>> tradutores, MapeadorIds ids, EscritorNeo4j escritor,
                          RepositorioEventosProcessados processados) {
        this.tradutores = List.copyOf(tradutores);
        this.ids = Objects.requireNonNull(ids, "ids");
        this.escritor = Objects.requireNonNull(escritor, "escritor");
        this.processados = Objects.requireNonNull(processados, "processados");
        Set<String> entidades = new HashSet<>();
        for (Tradutor<?> t : this.tradutores) {
            if (!entidades.add(t.entityType())) {
                throw new IllegalArgumentException("Dois tradutores para " + t.entityType());
            }
        }
    }

    @Override
    public void configure() {
        // #42: trocar por retry com backoff e envio para spd.dlq
        onException(EventoInvalidoException.class)
                .handled(true)
                .process(troca -> registrarFalha(troca, "Evento inválido descartado"));
        onException(Exception.class)
                .handled(true)
                .process(troca -> registrarFalha(troca, "Falha ao processar evento; descartado"));

        // o receptor idempotente (#39) fica no início de pg-para-neo: depois da validação e só
        // para spd.pg.events, que é o único canal tratado por enquanto
        from(EscutaRedis.DESTINO)
                .routeId(ID_ENTRADA)
                .process(new ValidadorEnvelope())
                .choice()
                    .when(header(EscutaRedis.HEADER_CANAL).isEqualTo(Canais.PG_EVENTS))
                        .to(DESTINO_PG)
                    .otherwise()
                        .process(RotaRoteamento::semTratamento)
                .end();

        ChoiceDefinition porEntidade = from(DESTINO_PG)
                .routeId(ID_PG_PARA_NEO)
                .process(new VerificadorDuplicata(processados)) // duplicata: encerra aqui (DUPLICADO)
                .choice();
        for (Tradutor<?> tradutor : tradutores) {
            porEntidade.when(header(ValidadorEnvelope.HEADER_ENTITY_TYPE).isEqualTo(tradutor.entityType()))
                    .process(new ProcessadorTraducao<>(tradutor, ids));
        }
        porEntidade.otherwise()
                .process(RotaRoteamento::entidadeDesconhecida)
                .end()
                .process(new AplicadorEscrita(ids, escritor))
                // último passo: uma exceção antes dele cai na onException e o evento não é registrado
                .process(new RegistradorProcessado(processados));
    }

    static void semTratamento(Exchange troca) {
        // spd.neo.events (API → PostgreSQL) não é desta issue
        LOG.log(System.Logger.Level.INFO, "Evento {0} ({1}) do canal {2} sem tratamento nesta versão",
                troca.getMessage().getHeader(ValidadorEnvelope.HEADER_EVENT_ID),
                troca.getMessage().getHeader(ValidadorEnvelope.HEADER_EVENT_TYPE),
                troca.getMessage().getHeader(EscutaRedis.HEADER_CANAL));
    }

    static void entidadeDesconhecida(Exchange troca) {
        throw new EventoInvalidoException("entityType "
                + troca.getMessage().getHeader(ValidadorEnvelope.HEADER_ENTITY_TYPE)
                + " sem tradutor (eventType " + troca.getMessage().getHeader(ValidadorEnvelope.HEADER_EVENT_TYPE) + ")",
                troca.getProperty(ValidadorEnvelope.PROPRIEDADE_JSON, String.class));
    }

    static void registrarFalha(Exchange troca, String titulo) {
        Exception erro = troca.getProperty(Exchange.EXCEPTION_CAUGHT, Exception.class);
        Object eventId = troca.getMessage().getHeader(ValidadorEnvelope.HEADER_EVENT_ID);
        LOG.log(System.Logger.Level.WARNING, "{0} (eventId={1}, canal={2}): {3}",
                titulo, eventId == null ? "desconhecido" : eventId,
                troca.getMessage().getHeader(EscutaRedis.HEADER_CANAL), erro);
    }
}
