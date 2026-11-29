# 1.2 Trabalhos relacionados

Esta seção reúne trabalhos sobre dois temas que sustentam o projeto: o uso de grafos na detecção de fraude financeira e a comparação entre bancos relacionais e bancos de grafos. Ao final, indica-se como o presente trabalho se posiciona em relação a eles.

## 1.2.1 Grafos na detecção de fraude financeira

**Weber et al. (2019)** investigam a detecção de transações ilícitas em Bitcoin como um problema sobre grafos. Os autores publicam o *Elliptic Data Set*, um grafo temporal com mais de 200 mil transações (nós), cerca de 234 mil fluxos de pagamento (arestas) e 166 atributos por nó, e comparam regressão logística, *random forest*, perceptron multicamadas e redes convolucionais em grafos (GCN). No experimento relatado, o *random forest* obteve o melhor desempenho, o que motiva combinar métodos tradicionais com a estrutura do grafo. O trabalho mostra que a topologia das transações carrega informação útil para a investigação forense, ideia que o nosso modelo explora com consultas em vez de aprendizado de máquina.

**Motie e Raahemi (2024)** e **Cheng et al. (2025)** são revisões da literatura sobre redes neurais em grafos (GNN) aplicadas à fraude financeira. A primeira é uma revisão sistemática que cobre os trabalhos publicados nessa área. A segunda propõe uma estrutura unificada para classificar os métodos e discute a adequação das GNN ao problema, o projeto dos modelos e os desafios de uso em produção. As duas indicam que a pesquisa recente se concentra em aprendizado sobre grafos, e não em como persistir e consultar esses grafos em um sistema transacional.

### Material de fornecedor

A Neo4j publica materiais técnicos sobre detecção de anéis de fraude e de contas laranja (*mule accounts*) com algoritmos de grafos, como detecção de comunidades (Louvain) e centralidade (PageRank), e relata casos de clientes que modelam clientes, dispositivos e cartões como nós, com relacionamentos como `SHARED_DEVICE` (NEO4J, 2024a; 2024b). São fontes de um fornecedor com interesse comercial: os ganhos de desempenho que anunciam não vêm de *benchmarks* independentes e não são usados aqui como evidência. Servem apenas como referência dos padrões de fraude (dispositivo compartilhado, ciclos e contas laranja) que o projeto implementa.

## 1.2.2 Bancos de grafos e bancos relacionais

**Angles e Gutierrez (2008)** apresentam um levantamento dos modelos de banco de dados de grafos: estruturas de dados, linguagens de consulta e restrições de integridade. É a referência de base para justificar o modelo de propriedades (nós e relacionamentos com atributos) adotado no Neo4j e descrito em `docs/modelo-grafo.md`.

**Vicknair et al. (2010)** comparam o MySQL e o Neo4j como armazenamento de dados de proveniência, que formam um grafo acíclico dirigido. O estudo avalia desempenho e outros critérios para decidir qual sistema atende melhor. Segundo levantamentos posteriores que o citam, os dois sistemas tiveram desempenho semelhante no geral, com vantagem do Neo4j nas consultas estruturais. Esse resultado sustenta a escolha do grafo para consultas de relacionamento (ciclos e dispositivos compartilhados), sem implicar que o relacional deva ser abandonado para o cadastro.

**Robinson, Webber e Eifrem (2015)** descrevem a modelagem e a consulta de dados conectados em bancos de grafos, com exemplos na linguagem Cypher e no Neo4j. Os autores trabalham na empresa que desenvolve o Neo4j, de modo que o livro deve ser lido também como material do fornecedor. Foi usado como guia prático de modelagem e de escrita das consultas do projeto.

## 1.2.3 Persistência poliglota

**Sadalage e Fowler (2012)** apresentam a persistência poliglota: usar diferentes tecnologias de armazenamento em uma mesma aplicação, cada uma para o tipo de dado a que se adequa. O livro inclui exemplos com Neo4j entre os modelos de dados que discute. É a base conceitual da arquitetura do projeto, em que o PostgreSQL guarda os dados cadastrais e transacionais e o Neo4j guarda as relações para investigação. A consequência prática dessa abordagem, manter os dois bancos consistentes, é o problema tratado pelo integrador com Redis e Apache Camel.

## 1.2.4 Posicionamento deste trabalho

Os trabalhos de Weber et al. (2019), Motie e Raahemi (2024) e Cheng et al. (2025) tratam do **aprendizado** sobre grafos para classificar fraudes. Os de Angles e Gutierrez (2008) e Vicknair et al. (2010) tratam do **modelo e do desempenho** dos bancos de grafos, em geral isolados de um sistema completo. O presente trabalho combina os dois temas em uma arquitetura de persistência poliglota:

| Aspecto | Literatura revisada | Este trabalho |
|---|---|---|
| Detecção de fraude | Modelos de aprendizado sobre grafos | Regras explicáveis com score e consultas Cypher |
| Armazenamento | Um único banco, comparado a outro | PostgreSQL e Neo4j, cada um no seu papel |
| Consistência entre bancos | Fora do escopo | Eventos em Redis, modelo canônico e integrador idempotente |
| Resultado para o analista | Classificação ou métricas | Decisão APROVAR, REVISAR ou BLOQUEAR e telas de investigação |

A escolha por regras, e não por GNN, mantém a decisão explicável ao analista e permite cumprir o tempo limite de avaliação definido nos objetivos.

## Referências

ANGLES, Renzo; GUTIERREZ, Claudio. Survey of graph database models. **ACM Computing Surveys**, v. 40, n. 1, art. 1, fev. 2008. DOI: 10.1145/1322432.1322433.

CHENG, Dawei; ZOU, Yao; XIANG, Sheng; JIANG, Changjun. Graph neural networks for financial fraud detection: a review. **Frontiers of Computer Science**, 2025. DOI: 10.1007/s11704-024-40474-y. Disponível também em: https://arxiv.org/abs/2411.05815.

MOTIE, Soroor; RAAHEMI, Bijan. Financial fraud detection using graph neural networks: a systematic review. **Expert Systems with Applications**, v. 240, art. 122156, 2024. DOI: 10.1016/j.eswa.2023.122156.

NEO4J. **Mule account mitigation**. 2024a. Disponível em: https://neo4j.com/developer/industry-use-cases/whitepapers/finserv/fraud/mule-account-mitigation/.

NEO4J. **Oneytrust maps the shape of deception to stop fraud-as-a-service**. 2024b. Disponível em: https://neo4j.com/customer-stories/oneytrust/.

ROBINSON, Ian; WEBBER, Jim; EIFREM, Emil. **Graph databases**: new opportunities for connected data. 2. ed. Sebastopol: O'Reilly Media, 2015. Disponível em: https://www.oreilly.com/library/view/graph-databases-2nd/9781491930885/.

SADALAGE, Pramod J.; FOWLER, Martin. **NoSQL distilled**: a brief guide to the emerging world of polyglot persistence. Upper Saddle River: Addison-Wesley, 2012. ISBN 978-0-13-303613-8.

VICKNAIR, Chad; MACIAS, Michael; ZHAO, Zhendong; NAN, Xiaofei; CHEN, Yixin; WILKINS, Dawn. A comparison of a graph database and a relational database: a data provenance perspective. In: ACM SOUTHEAST REGIONAL CONFERENCE, 48., 2010, Oxford. **Anais** [...]. New York: ACM, 2010. Disponível em: https://john.cs.olemiss.edu/~ychen/publications/conference/vicknair_acmse10.pdf.

WEBER, Mark; DOMENICONI, Giacomo; CHEN, Jie; WEIDELE, Daniel K. I.; BELLEI, Claudio; ROBINSON, Tom; LEISERSON, Charles E. Anti-money laundering in Bitcoin: experimenting with graph convolutional networks for financial forensics. In: KDD WORKSHOP ON ANOMALY DETECTION IN FINANCE, 2019. **Anais** [...]. 2019. Disponível em: https://arxiv.org/abs/1908.02591.
