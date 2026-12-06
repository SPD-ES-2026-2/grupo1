# grupo1
Repositório do grupo 1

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

    clienteApi -- "POST /transactions/evaluate" --> rest
    rest --> motor --> repoNeo --> neo
    rest -- "spd.neo.events<br/>(transaction.decided)" --> redis

    redis --> listener --> rotas
    rotas -- "MERGE idempotente" --> neo
    rotas -- "UPSERT da decisão,<br/>id_mapping, processed_event" --> pg
    rotas -. "falha após N tentativas" .-> redis

    common -.-> pubDesk
    common -.-> rest
    common -.-> listener
```

- **backoffice-desktop**: CRUD de clientes, contas, dispositivos e transações no PostgreSQL. Após cada gravação, publica um evento no Redis sem bloquear a tela.
- **risk-api** e **risk-engine**: avaliam transações aplicando as regras de risco (valor alto, velocidade, dispositivo novo, dispositivo compartilhado e ciclo) sobre o grafo no Neo4j. A decisão é publicada no Redis.
- **integrador**: escuta os canais do Redis e sincroniza os dois bancos nos dois sentidos, descartando eventos já processados. Eventos que falham após as tentativas vão para `spd.dlq`.
- **common**: contratos de evento (`CrudOperation`, canais) e o publicador Redis usados pelos demais módulos.

Os diagramas de sequência detalhados estão em [`docs/diagramas`](docs/diagramas).

## Testes

```bash
mvn verify
```

Os testes de integração sobem PostgreSQL (`postgres:17-alpine`), Neo4j (`neo4j:5.26-community`) e Redis (`redis:7-alpine`) em containers com o Testcontainers, então só precisam do Docker rodando, sem `docker compose` nem `.env`. Sem Docker, esses testes aparecem como pulados e os demais rodam normalmente. No CI (GitHub Actions) o Docker está disponível e todos rodam.

Os containers do PostgreSQL recebem o esquema de negócio de [`db/schema-negocio.sql`](db/schema-negocio.sql), gerado a partir das entidades JPA do desktop. O `EsquemaSqlTest` falha se o arquivo e as entidades divergirem; depois de mudar uma entidade, regenere com:

```bash
mvn -pl backoffice-desktop -am test -Dtest=EsquemaSqlTest -Dsurefire.failIfNoSpecifiedTests=false -Desquema.atualizar=true
```
