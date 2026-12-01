# 2.5 Tecnologias e ferramentas

Cada tecnologia abaixo tem um papel definido na arquitetura. A coluna de versão reflete os arquivos `pom.xml` e o `docker-compose.yml` do repositório; onde consta "a definir", a dependência ainda não foi adicionada ao `pom.xml` do módulo que a usará, e a versão será registrada aqui quando isso acontecer.

## 2.5.1 Linguagem e build

| Tecnologia | Versão | Papel no projeto | Justificativa |
|---|---|---|---|
| Java | 25 | Linguagem de todos os módulos | Versão exigida pelo `maven-enforcer-plugin`; um único ambiente para desktop, API, integrador e motor de risco. |
| Maven | 3.9 ou superior | Build multi-módulo | Gerencia versões em um `pom.xml` pai e permite compilar e testar os cinco módulos com um comando. |

## 2.5.2 Aplicativo desktop

| Tecnologia | Versão | Papel no projeto | Justificativa |
|---|---|---|---|
| JavaFX | 27.0.1 | Telas do backoffice (CRUD, fila de revisão, investigação da rede) | Interface desktop em Java, com FXML separando a visão dos controladores (padrão MVC) e componentes de tabela e formulário prontos. |
| JPA / Hibernate ORM | 7.4.17.Final | Persistência das entidades no PostgreSQL | Mapeia as classes do modelo relacional para tabelas por anotações, gera o esquema e dispensa SQL escrito à mão no CRUD. |
| Driver JDBC do PostgreSQL | 42.7.15 | Conexão do desktop com o PostgreSQL | Driver oficial do PostgreSQL, usado em tempo de execução pelo Hibernate. |

## 2.5.3 Persistência e infraestrutura

| Tecnologia | Versão | Papel no projeto | Justificativa |
|---|---|---|---|
| PostgreSQL | 17 | Banco relacional: clientes, contas, dispositivos, transações e decisões | Fonte de verdade dos dados cadastrais e transacionais, com integridade referencial e transações ACID. |
| Neo4j | 5.26 (Community) | Banco de grafos: relações entre contas, dispositivos e transações | Consultas de caminhos e vizinhança (ciclos, dispositivos compartilhados) em Cypher, sem encadear junções. |
| Neo4j APOC e Graph Data Science | plugins do Neo4j 5.26 | Algoritmos de grafos | Comunidades e PageRank para identificar redes de contas laranja. |
| Redis | 7 | Canal Pub/Sub dos eventos entre desktop, API e integrador | Mensageria leve, sem esquema, adequada ao volume do projeto; documentada com a limitação de não guardar mensagens. |
| Docker Compose | n/a | Sobe PostgreSQL, Neo4j e Redis | Ambiente idêntico para todos os membros, com um único comando. |

## 2.5.4 Integração e API

| Tecnologia | Versão | Papel no projeto | Justificativa |
|---|---|---|---|
| Lettuce | a definir | Cliente Redis: publica eventos no desktop e escuta no integrador | Cliente Java assíncrono, que permite publicar sem bloquear a operação de CRUD. |
| Apache Camel | a definir | Rotas do integrador (PostgreSQL, modelo canônico, Neo4j) | Expressa o roteamento e a tradução entre modelos como rotas declarativas, com tratamento de erros e reenvio. |
| Spring Boot | a definir | API REST de avaliação e investigação | Entrega o servidor web, a injeção de dependências e a configuração com pouco código de infraestrutura. |
| Spring Data Neo4j | a definir | Entidades e repositórios do grafo na API | Mapeia nós e relacionamentos para classes Java e executa as consultas de investigação. |
| Gson | a definir | Serialização dos eventos em JSON | Converte o evento `CrudOperation` para o formato definido em `docs/esquema-eventos.md`. |

## 2.5.5 Testes e qualidade

| Tecnologia | Versão | Papel no projeto | Justificativa |
|---|---|---|---|
| JUnit 5 | 5.13.4 | Testes unitários e de integração | Framework padrão de testes em Java, integrado ao Maven e ao CI. |
| Mockito | a definir | Dublês das dependências nos testes unitários | Isola as classes de domínio dos bancos e do Redis. |
| Testcontainers | a definir | Testes de integração com PostgreSQL, Neo4j e Redis reais | Sobe os bancos em containers durante o teste, em vez de simulá-los. |
| H2 | 2.5.252 | Banco em memória nos testes do desktop | Execução rápida dos testes de mapeamento JPA sem depender de um servidor. |
| JaCoCo | 0.8.16 | Medição de cobertura de testes | Gera o relatório por módulo, publicado em cada pull request. |
| GitHub Actions | n/a | Integração contínua | Compila e roda os testes em todo pull request. |

## 2.5.6 Documentação

| Tecnologia | Versão | Papel no projeto | Justificativa |
|---|---|---|---|
| PlantUML | 1.2026.10 | Diagramas de classes e de sequência | Os diagramas ficam em texto (`.puml`), versionados no Git e revisáveis em pull request. |
| Markdown e Mermaid | n/a | Documentos do relatório e diagramas simples (modelo canônico e grafo) | Texto versionado, renderizado pelo GitHub sem ferramenta extra. |
