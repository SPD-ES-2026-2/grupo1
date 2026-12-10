# 3. Divisão de tarefas

Todo o trabalho do projeto é rastreado por *issues* do GitHub, uma por tarefa, cada uma com um responsável. Este documento resume quem faz o quê, como o trabalho flui e qual é o estado das tarefas em 10/12/2026. O estado atual de cada tarefa fica no quadro do GitHub Projects do grupo: <https://github.com/orgs/SPD-ES-2026-2/projects/1>.

## 3.1 Equipe e responsabilidades

| Integrante (GitHub) | Responsabilidades |
|---|---|
| `Marcos-spmr` | Integrador (listener Redis, rotas Camel, tradutores nos dois sentidos, mapeamento de IDs, idempotência, *retry* e DLQ), módulo `common` (eventos e publicador), modelo canônico, esquema de eventos, modelo do grafo e gerador de massa de dados. |
| `lem3s` | Esqueleto Maven e *docker compose*, `risk-engine` (regras, score e *timeout*), catálogo de regras, entidades e repositórios Spring Data Neo4j da API, simulador de latência, testes de integração ponta a ponta, introdução e montagem do relatório e da entrega. |
| `Dufyz` | Desktop JavaFX (entidades JPA, repositório genérico que publica eventos, telas de CRUD, fila de revisão e tela de investigação), CI com GitHub Actions, diagrama de classes, tecnologias e ferramentas, trabalhos relacionados e testes do desktop. |
| `mourayasmin` | `risk-api`: controllers REST, endpoint de avaliação, endpoints de investigação e publicação das decisões de risco, além da documentação e dos testes da API, do README principal e desta divisão de tarefas. |

## 3.2 Fluxo de trabalho

1. Cada tarefa é uma *issue* com critérios de pronto.
2. O trabalho acontece em uma *branch* própria (por exemplo, `feat/87-decisao-risco-postgres`, `docs/27-readme-javadoc-common-integrador`), criada a partir da `main`.
3. Os *commits* são pequenos e descrevem a mudança.
4. A *branch* vira um *pull request* para a `main`, com `Closes #<número>` na descrição.
5. O CI (`mvn verify`, com testes e cobertura JaCoCo) roda no PR e precisa estar verde.
6. Outro integrante revisa o PR. A *issue* fecha quando o PR é mergeado.

## 3.3 Tarefas

As datas de conclusão são as do fechamento da *issue* no GitHub. Todas as *issues* foram abertas em 26/11/2026, na fase de planejamento; as *issues* #73, #74, #75 e #87 surgiram depois, quando a sincronização nos dois sentidos foi detalhada.

### Infraestrutura e CI

| Issue | Tarefa | Responsável | Concluída em | Estado |
|---|---|---|---|---|
| #1 | Criar esqueleto Maven multi-módulo | lem3s | 28/11 | Concluída |
| #2 | Docker-compose com PostgreSQL, Neo4j e Redis | lem3s | 29/11 | Concluída |
| #23 | CI com GitHub Actions | Dufyz | 29/11 | Concluída |

### Seção 1 – Introdução

| Issue | Tarefa | Responsável | Concluída em | Estado |
|---|---|---|---|---|
| #3 | Seção 1 – Introdução: problema, justificativa e motivação | lem3s | 01/12 | Concluída |
| #4 | Seção 1 – Trabalhos relacionados | Dufyz | 29/11 | Concluída |

### Seção 2 – Plano

| Issue | Tarefa | Responsável | Concluída em | Estado |
|---|---|---|---|---|
| #5 | Seção 2 – Objetivo geral e objetivos específicos | Marcos-spmr | 01/12 | Concluída |
| #6 | Seção 2 – Tecnologias e ferramentas | Dufyz | 01/12 | Concluída |

### Seção 3 – Divisão de tarefas

| Issue | Tarefa | Responsável | Concluída em | Estado |
|---|---|---|---|---|
| #33 | Seção 3 – Divisão de tarefas | mourayasmin | — | Pendente |

### Seção 4 – Modelagem

| Issue | Tarefa | Responsável | Concluída em | Estado |
|---|---|---|---|---|
| #7 | Seção 4 – Diagrama de classes do modelo relacional | Dufyz | 29/11 | Concluída |
| #8 | Seção 4 – Modelo de grafo e consultas Cypher | Marcos-spmr | 30/11 | Concluída |
| #9 | Seção 4 – Modelo de dados canônico, mapeamento de IDs e esquema de eventos | Marcos-spmr | 05/12 | Concluída |
| #10 | Seção 4 – Diagrama de componentes | Marcos-spmr | 01/12 | Concluída |
| #11 | Seção 4 – Diagrama de sequência da sincronização | Marcos-spmr | 30/11 | Concluída |
| #12 | Seção 4 – Diagrama de sequência da avaliação de transação | lem3s | 29/11 | Concluída |
| #13 | Catálogo de regras de risco | lem3s | 29/11 | Concluída |

### Seção 5 – Documentação de código

| Issue | Tarefa | Responsável | Concluída em | Estado |
|---|---|---|---|---|
| #24 | Seção 5 – README principal | mourayasmin | — | Pendente |
| #25 | Seção 5 – README e JavaDoc do desktop | Dufyz | — | Pendente |
| #26 | Seção 5 – README, JavaDoc e Swagger da API | mourayasmin | — | Pendente |
| #27 | Seção 5 – README e JavaDoc do common/integrador | Marcos-spmr | 10/12 | Concluída |
| #28 | Seção 5 – README e JavaDoc do risk-engine | lem3s | 06/12 | Concluída |

### Seção 6 – Testes

| Issue | Tarefa | Responsável | Concluída em | Estado |
|---|---|---|---|---|
| #29 | Seção 6 – Testes do desktop | Dufyz | 01/12 | Concluída |
| #30 | Seção 6 – Testes da API | mourayasmin | — | Pendente |
| #31 | Seção 6 – Testes do common | Marcos-spmr | 05/12 | Concluída |
| #32 | Seção 6 – Testes do risk-engine | lem3s | 06/12 | Concluída |

### Implementação

| Issue | Tarefa | Responsável | Concluída em | Estado |
|---|---|---|---|---|
| #14 | common: evento CrudOperation e publicador Redis assíncrono | Marcos-spmr | 01/12 | Concluída |
| #15 | Desktop: entidades JPA e mapeamentos | Dufyz | 29/11 | Concluída |
| #16 | Desktop: repositório genérico que publica eventos CRUD | Dufyz | 29/11 | Concluída |
| #17 | Desktop: telas JavaFX MVC de CRUD | Dufyz | 29/11 | Concluída |
| #18 | API: entidades e repositórios Spring Data Neo4j | lem3s | 02/12 | Concluída |
| #19 | API: controllers REST e endpoint de avaliação | mourayasmin | 08/12 | Concluída |
| #20 | API: endpoints de investigação | mourayasmin | 08/12 | Concluída |
| #21 | risk-engine: regras, score e timeout | lem3s | 29/11 | Concluída |
| #22 | Gerador de massa de dados sintética | Marcos-spmr | 03/12 | Concluída |
| #36 | Integrador: listener Lettuce → rota Camel | Marcos-spmr | 05/12 | Concluída |
| #37 | Integrador: roteador e tradutores PostgreSQL → canônico → Neo4j | Marcos-spmr | 06/12 | Concluída |
| #38 | API publica eventos de DecisaoRisco → PostgreSQL | mourayasmin | — | Em revisão (PR #91) |
| #39 | Persistência do MapeamentoID e receptor idempotente | Marcos-spmr | 06/12 | Concluída |
| #40 | Desktop: fila de revisão do analista | Dufyz | — | Em revisão (PR #88) |
| #41 | Desktop: tela de investigação da rede | Dufyz | — | Em revisão (PR #86) |
| #42 | Tratamento de falhas: retry, dead-letter e ressincronização | Marcos-spmr | 08/12 | Concluída |
| #43 | Simulador de transações e medição de latência | lem3s | 07/12 | Concluída |
| #44 | Neo4j GDS: comunidades e PageRank para contas-laranja | mourayasmin | 10/12 | Concluída |
| #45 | Testes de integração ponta a ponta com Testcontainers | lem3s | 07/12 | Concluída |
| #73 | API: endpoints de cadastro publicando eventos em spd.neo.events | mourayasmin | — | Pendente |
| #74 | Integrador: cadastros da API (spd.neo.events) → PostgreSQL | Marcos-spmr | 08/12 | Concluída |
| #75 | Docs: sincronização bidirecional de cadastros | lem3s | 07/12 | Concluída |
| #87 | Integrador: decisões de risco (transaction.decided) → PostgreSQL | Marcos-spmr | 10/12 | Concluída |

### Entrega

| Issue | Tarefa | Responsável | Concluída em | Estado |
|---|---|---|---|---|
| #34 | Montar o relatório (Seções 1–6) e exportar PDF | lem3s | — | Pendente |
| #35 | Criar tag v1.0 e enviar a entrega | lem3s | — | Pendente |

Observações:

- **#44 (Neo4j GDS)** está fechada, mas **não foi implementada**: era opcional (ver [seção 2.4](02-plano.md)) e ficou de fora por falta de tempo. O `docker-compose` já carrega o plugin GDS.
- **#73 (cadastros pela API)** continua pendente: hoje a API só lê o grafo, avalia transações e publica `transaction.decided`. Os cadastros ainda entram pelo desktop.

## 3.4 Cronograma

A entrega final está marcada para **13/12/2026**. O cronograma abaixo vem das datas reais de fechamento das *issues*.

| Período | Foco | Principais entregas |
|---|---|---|
| 26/11 | Planejamento | Criação das *issues* e da divisão entre os integrantes. |
| 28/11 a 01/12 | Base do projeto | Esqueleto Maven, *docker compose*, CI, `risk-engine`, entidades e telas do desktop, diagramas, introdução e plano. |
| 02/12 a 06/12 | Camadas e sincronização | Entidades da API, gerador de massa, listener e tradutores do integrador, mapeamento de IDs, testes do `common` e do `risk-engine`. |
| 07/12 a 10/12 | Integração e acabamento | Retry e DLQ, simulador de latência, testes ponta a ponta, controllers e investigação na API, sincronização API → PostgreSQL (cadastros e decisões), publicação da decisão pela API. |
| 11/12 a 13/12 | Fechamento | Documentação pendente (READMEs, Swagger e testes da API, desktop), fila de revisão e tela de investigação do desktop, relatório em PDF e *tag* `v1.0`. |

## 3.5 Pendências

Todas as pendências têm como prazo a entrega de 13/12/2026. Em 10/12/2026 estão abertas as *issues* #24, #25, #26, #30, #33, #34, #35, #38, #40, #41 e #73. Os PRs #86 (#41), #88 (#40) e #91 (#38) estão em revisão. A lista atualizada fica no quadro do GitHub Projects.
