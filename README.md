# grupo1

Sistema de **avaliação de risco de transações financeiras com banco de grafos**. O desktop cadastra clientes, contas, dispositivos e transações no PostgreSQL; o integrador sincroniza os dados com o Neo4j; e a API avalia cada transação aplicando regras de risco sobre o grafo (valor alto, velocidade, dispositivo novo e compartilhado, ciclos de transferência), além de expor consultas de investigação de fraude, como dispositivos compartilhados, ciclos e contas-laranja. O problema e a motivação estão em [`docs/01-introducao.md`](docs/01-introducao.md) e os objetivos em [`docs/02-plano.md`](docs/02-plano.md).

## Sumário

- [Arquitetura](#arquitetura)
- [Pré-requisitos](#pré-requisitos)
- [Como executar](#como-executar)
- [Problemas comuns](#problemas-comuns)
- [Módulos e documentação](#módulos-e-documentação)
- [Testes](#testes)

## Arquitetura

```mermaid
flowchart LR
    analista([Analista])
    clienteApi([Cliente da API])

    subgraph desktop["backoffice-desktop (JavaFX + JPA)"]
        telas["Telas FXML<br/>e controladores"]
        repoJpa["Repositórios JPA"]
        pubDesk["Publicador de eventos"]
    end

    subgraph api["risk-api (Spring Boot)"]
        rest["Controllers REST"]
        motor["risk-engine<br/>MotorRisco + regras"]
        repoNeo["Repositórios<br/>Spring Data Neo4j"]
    end

    subgraph integrador["integrador (Apache Camel)"]
        listener["Listener Redis<br/>+ receptor idempotente"]
        rotas["Rotas Camel<br/>mapeador de IDs + tradutores"]
    end

    common["common<br/>eventos e PublicadorRedis"]

    pg[("PostgreSQL<br/>modelo relacional")]
    neo[("Neo4j<br/>grafo + APOC/GDS")]
    redis{{"Redis Pub/Sub<br/>spd.pg.events<br/>spd.neo.events<br/>spd.dlq"}}

    analista --> telas
    telas --> repoJpa --> pg
    repoJpa --> pubDesk -- "spd.pg.events" --> redis

    clienteApi -- "consultas e<br/>POST /transactions/evaluate" --> rest
    rest --> motor --> repoNeo --> neo
    rest -- "spd.neo.events<br/>(transaction.decided)" --> redis

    redis --> listener --> rotas
    rotas -- "MERGE idempotente" --> neo
    rotas -- "cadastros da API e decisões (JDBC),<br/>id_mapping, processed_event" --> pg
    rotas -. "falha após N tentativas" .-> redis

    common -.-> pubDesk
    common -.-> rest
    common -.-> listener
```

- **backoffice-desktop**: CRUD de clientes, contas, dispositivos e transações no PostgreSQL. Após cada gravação, publica um evento no Redis sem bloquear a tela.
- **risk-api** e **risk-engine**: consultam o grafo (clientes, contas, dispositivos e transações), avaliam transações aplicando as regras de risco (valor alto, velocidade, dispositivo novo, dispositivo compartilhado e ciclo) e oferecem consultas de investigação de fraude. Cada decisão é gravada na transação do grafo e publicada no Redis (`transaction.decided`). A API não cadastra entidades: o cadastro é feito no desktop.
- **integrador**: escuta os canais do Redis e sincroniza os dois bancos nos dois sentidos: cadastros do desktop vão para o Neo4j e as decisões da API vão para o PostgreSQL, sem eco entre os lados. Descarta eventos já processados ou mais antigos que o último aplicado. Eventos que falham após as tentativas vão para `spd.dlq`. Detalhes em [`docs/esquema-eventos.md`](docs/esquema-eventos.md) e [`docs/mapeamento-ids.md`](docs/mapeamento-ids.md).
- **common**: contratos de evento (`CrudOperation`, canais) e o publicador Redis usados pelos demais módulos.

Os diagramas de sequência detalhados estão em [`docs/diagramas`](docs/diagramas).

## Pré-requisitos

- **Java 25** ou superior e **Maven 3.9** ou superior (o build recusa versões menores).
- **Docker** com o Docker Compose, para o PostgreSQL, o Neo4j e o Redis.
- Portas livres no computador: `5432` (PostgreSQL), `7474` e `7687` (Neo4j), `6379` (Redis) e `8080` (API). Dá para trocá-las no `.env` (`API_PORT` muda a da API).

## Como executar

Todos os comandos rodam na **raiz do repositório**. Os passos 5 a 7 deixam um processo rodando; use um terminal para cada um.

**1. Configure o `.env`.** Copie o modelo e troque as senhas (`POSTGRES_PASSWORD` e `NEO4J_PASSWORD`; a do Neo4j precisa de pelo menos 8 caracteres). O `.env` não é versionado.

```bash
cp .env.example .env
```

**2. Suba os bancos e o Redis.** O Neo4j leva até um minuto; espere os três aparecerem como `healthy` antes de continuar.

```bash
docker compose up -d
docker compose ps
```

**3. Compile e instale os módulos** (uma vez, e de novo quando o código mudar). Os passos seguintes rodam um módulo por vez e buscam os demais no repositório Maven local.

```bash
mvn install -DskipTests
```

**4. Crie as tabelas, abrindo o desktop uma vez.** O Hibernate cria as tabelas do PostgreSQL e o desktop insere o catálogo de regras de risco. Feche a janela depois.

```bash
mvn -pl backoffice-desktop -am javafx:run
```

**5. Carregue os dados de demonstração** (opcional, mas necessário para ver resultados nos endpoints). Grava direto no PostgreSQL e no Neo4j contas normais e cenários de fraude, e pode ser repetida à vontade. Detalhes em [`docs/gerador-de-massa.md`](docs/gerador-de-massa.md).

```bash
mvn -pl integrador exec:java@carga-demo
```

**6. Inicie o integrador** (terminal 2). Quando aparecer `Integrador no ar`, ele está escutando o Redis.

```bash
mvn -pl integrador exec:java@integrador
```

**7. Inicie a API** (terminal 3). A API lê `NEO4J_*` e `REDIS_URI` do **ambiente**, não do `.env`; por isso o `.env` é exportado antes. Sem isso, o Neo4j recusa a conexão e os endpoints respondem `500`.

```bash
set -a; source .env; set +a
mvn -pl risk-api spring-boot:run
```

**8. Use o sistema.** Para ver as telas, abra o desktop de novo (`mvn -pl backoffice-desktop -am javafx:run`). Para a API:

| O quê | Endereço |
|---|---|
| Swagger UI (todos os endpoints) | <http://localhost:8080/swagger-ui/index.html> |
| Transações do grafo | <http://localhost:8080/transactions> |
| Neo4j Browser | <http://localhost:7474> |

Para avaliar uma transação da carga de demonstração, pegue o `id`, a conta de origem, a de destino e o valor em `GET /transactions/{id}` e envie ao `POST /transactions/evaluate` (exemplo no [README da API](risk-api/README.md)). A decisão aparece na resposta, no grafo e, pelo integrador, na tabela `risk_decision` do PostgreSQL:

```bash
docker exec -it grupo1-postgres psql -U risco -d risco -c "select * from risk_decision order by evaluated_at desc limit 5"
```

Para encerrar, use `Ctrl+C` no integrador e na API e `docker compose down` (acrescente `-v` para apagar os dados dos bancos).

## Problemas comuns

| Sintoma | Causa e solução |
|---|---|
| O integrador falha com `Failed to establish connection with the server` | O Neo4j ainda estava iniciando. Espere o container ficar `healthy` e rode de novo. |
| A API responde `500` em todos os endpoints | A API subiu sem `NEO4J_PASSWORD` no ambiente (comum ao rodar pela IDE). Exporte o `.env` como no passo 7, ou defina as variáveis na configuração de execução da IDE. |
| `Port 8080 was already in use` | Há outra API rodando. Pare-a, ou suba esta em outra porta com `API_PORT=8081`. |
| `GET /transactions` devolve lista vazia | A carga de demonstração não foi executada (passo 5), ou foi feita em outro Neo4j. |
| O desktop ou o integrador reclama de `POSTGRES_PASSWORD` | O `.env` não está na raiz do projeto, ou a senha está em branco. |
| `mvn` recusa a versão do Java ou do Maven | O build exige Java 25+ e Maven 3.9+ (`java -version`, `mvn -version`). |

## Módulos e documentação

| Módulo | Papel | README |
|---|---|---|
| `backoffice-desktop` | CRUD no PostgreSQL, fila de revisão e investigação | [backoffice-desktop](backoffice-desktop/README.md) |
| `risk-api` | API REST de avaliação e investigação (Swagger) | [risk-api](risk-api/README.md) |
| `risk-engine` | Regras de risco, score e decisão | [risk-engine](risk-engine/README.md) |
| `integrador` | Sincronização PostgreSQL ↔ Neo4j via Redis | [integrador](integrador/README.md) |
| `common` | Eventos e publicador Redis | [common](common/README.md) |

Documentação do projeto, em [`docs`](docs):

- **Plano e tarefas:** [introdução](docs/01-introducao.md), [plano](docs/02-plano.md), [tecnologias](docs/02-tecnologias-e-ferramentas.md) e [divisão de tarefas](docs/03-tarefas.md).
- **Modelagem:** [modelo do grafo](docs/modelo-grafo.md), [modelo canônico](docs/modelo-canonico.md), [mapeamento de IDs](docs/mapeamento-ids.md), [esquema de eventos](docs/esquema-eventos.md), [regras de risco](docs/regras-risco.md) e os [diagramas](docs/diagramas).
- **Integração e operação:** [sincronização API → PostgreSQL](docs/06-sincronizacao-api-postgres.md), [tratamento de falhas](docs/06-tratamento-falhas.md), [latência](docs/06-latencia.md) e [gerador de massa](docs/gerador-de-massa.md).

## Testes

```bash
mvn verify
```

Os testes de integração sobem PostgreSQL (`postgres:17-alpine`), Neo4j (`neo4j:5.26-community`) e Redis (`redis:7-alpine`) em containers com o Testcontainers, então só precisam do Docker rodando, sem `docker compose` nem `.env`. Sem Docker, esses testes aparecem como pulados e os demais rodam normalmente. No CI (GitHub Actions) o Docker está disponível e todos rodam.

Os containers do PostgreSQL recebem o esquema de negócio de [`db/schema-negocio.sql`](db/schema-negocio.sql), gerado a partir das entidades JPA do desktop. O `EsquemaSqlTest` falha se o arquivo e as entidades divergirem; depois de mudar uma entidade, regenere com:

```bash
mvn -pl backoffice-desktop -am test -Dtest=EsquemaSqlTest -Dsurefire.failIfNoSpecifiedTests=false -Desquema.atualizar=true
```
