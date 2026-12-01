# 1.1 Introdução

## 1.1.1 Problema

Pagamentos digitais, e em especial os pagamentos instantâneos como o Pix, lançado pelo Banco Central do Brasil em novembro de 2020, funcionam 24 horas por dia e liquidam a transferência em segundos (BANCO CENTRAL DO BRASIL, [2020]). Essa rapidez é boa para o usuário, mas reduz a janela em que uma fraude pode ser interrompida: depois que o dinheiro chega à conta de destino, ele pode ser repassado quase imediatamente, e recuperá-lo passa a depender de mecanismos de contestação posteriores. Por isso, a avaliação de risco precisa acontecer **antes** da aprovação, dentro de um tempo curto o bastante para não atrasar o pagamento legítimo.

Parte importante das fraudes em pagamentos não aparece quando se olha uma transação isolada. Uma transferência de valor comum, feita de um celular, pode ser legítima ou fazer parte de um esquema maior, e a diferença está nas **relações** em volta dela:

- **Contas laranja:** contas que recebem dinheiro de muitas origens diferentes e repassam quase tudo em seguida, servindo de intermediárias para ocultar o destino final.
- **Dispositivos compartilhados:** um mesmo aparelho usado para acessar várias contas de titulares diferentes, sinal comum de contas controladas por um mesmo grupo.
- **Ciclos de transferência:** dinheiro que sai de uma conta e volta para ela depois de passar por outras contas, padrão usado para dar aparência de movimentação legítima.

Detectar esses padrões exige percorrer ligações entre clientes, contas, dispositivos e transações, muitas vezes por vários níveis. O problema tratado neste trabalho é, portanto, duplo: **decidir rapidamente** se cada transação deve ser aprovada, revisada ou bloqueada, e **dar ao analista de fraude** meios de investigar a rede de relações por trás das transações suspeitas.

## 1.1.2 Por que um banco de grafos

Em um banco relacional, cada salto entre entidades relacionadas corresponde a uma junção. Encontrar um ciclo de exatamente três contas na tabela de transações, por exemplo, já exige juntar a tabela com ela mesma três vezes:

```sql
SELECT t1.origin_account_id, t2.origin_account_id, t3.origin_account_id
FROM transaction t1
JOIN transaction t2 ON t2.origin_account_id = t1.destination_account_id
JOIN transaction t3 ON t3.origin_account_id = t2.destination_account_id
WHERE t3.destination_account_id = t1.origin_account_id;
```

Para ciclos de quatro ou cinco contas são necessárias mais junções ou uma consulta recursiva, e o custo cresce com o número de saltos. Em um banco de grafos, os relacionamentos são armazenados como parte dos dados, e a mesma pergunta é escrita como um padrão de caminho de tamanho variável. No Neo4j, a consulta de ciclos de 3 a 5 contas do projeto (seção 7.2 de `docs/modelo-grafo.md`) é expressa diretamente como:

```cypher
MATCH (a:Account)
      ( (:Account)-[:SENT]->(t:Transaction)-[:RECEIVED_BY]->(y:Account) ){3,5}
      (a)
```

A literatura revisada na seção 1.2 aponta na mesma direção: Vicknair et al. (2010) observam vantagem do Neo4j nas consultas estruturais, e Robinson, Webber e Eifrem (2015) mostram como modelar e consultar dados conectados com Cypher. As consultas de investigação do projeto (dispositivos compartilhados, ciclos e contas laranja) e duas das regras do motor de risco (dispositivo compartilhado e ciclo) são exatamente desse tipo.

Isso não torna o banco relacional dispensável. O cadastro de clientes, contas e transações precisa de integridade referencial e de transações ACID, pontos fortes do PostgreSQL. Por isso o projeto adota a **persistência poliglota** descrita por Sadalage e Fowler (2012): o PostgreSQL continua como fonte de verdade dos dados cadastrais e transacionais, e o Neo4j guarda as relações usadas na avaliação e na investigação.

## 1.1.3 Justificativa

Usar dois bancos traz um problema que um sistema com um único banco não tem: **mantê-los consistentes**. Cada cliente, conta, dispositivo ou transação gravado no PostgreSQL precisa aparecer no grafo, e cada decisão de risco calculada a partir do grafo precisa voltar ao PostgreSQL. Fazer isso de forma acoplada, com cada aplicação escrevendo nos dois bancos, espalha a regra de sincronização pelo código e torna as falhas difíceis de tratar.

O trabalho se justifica por enfrentar esse problema com padrões de integração conhecidos: eventos publicados em Redis Pub/Sub a cada operação de cadastro, um **modelo canônico** independente dos dois bancos, um **mapeamento de identificadores** entre as chaves do PostgreSQL e os UUIDs do grafo, e um integrador com Apache Camel que processa os eventos de forma **idempotente**, com *retry* e fila de mensagens com erro. Como mostra o posicionamento da seção 1.2.4, a literatura sobre fraude em grafos costuma tratar do aprendizado sobre o grafo e deixa de fora essa questão de consistência entre os bancos de um sistema completo.

## 1.1.4 Motivação

Do ponto de vista do negócio, a motivação é oferecer uma decisão **explicável** e **com tempo limite**. O motor de risco aplica regras com pesos definidos no catálogo (`docs/regras-risco.md`), soma um *score* de 0 a 100 e devolve APROVAR, REVISAR ou BLOQUEAR. Cada decisão vem acompanhada das regras que dispararam, o que permite ao analista entender por que uma transação foi retida. Se a avaliação não terminar no tempo limite, a transação não é aprovada automaticamente: vai para revisão. As transações em revisão formam a fila do analista, que pode então usar as telas de investigação da rede para confirmar ou descartar a suspeita.

Do ponto de vista acadêmico, o projeto permite exercitar, em um mesmo sistema, temas que costumam ser estudados separadamente: modelagem relacional com JPA, modelagem e consulta em grafos com Neo4j, mensageria assíncrona, integração entre sistemas heterogêneos e desenho de uma API com requisito de latência, com testes automatizados e um fluxo de trabalho rastreável por issues e pull requests.

## 1.1.5 Organização do documento

O restante deste documento está organizado da seguinte forma. A seção 1.2 apresenta os trabalhos relacionados. A seção 2 define os objetivos e as tecnologias utilizadas. A seção 3 descreve a divisão de tarefas da equipe. A seção 4 apresenta a modelagem: os modelos relacional, de grafo e canônico, e os diagramas de componentes e de sequência. A seção 5 trata da documentação do código e da API, e a seção 6, dos testes realizados.

## Referências

BANCO CENTRAL DO BRASIL. **Pix**. Brasília: BCB, [2020]. Disponível em: https://www.bcb.gov.br/estabilidadefinanceira/pix. Acesso em: 30 nov. 2026.

ROBINSON, Ian; WEBBER, Jim; EIFREM, Emil. **Graph databases**: new opportunities for connected data. 2. ed. Sebastopol: O'Reilly Media, 2015. Disponível em: https://www.oreilly.com/library/view/graph-databases-2nd/9781491930885/.

SADALAGE, Pramod J.; FOWLER, Martin. **NoSQL distilled**: a brief guide to the emerging world of polyglot persistence. Upper Saddle River: Addison-Wesley, 2012. ISBN 978-0-13-303613-8.

VICKNAIR, Chad; MACIAS, Michael; ZHAO, Zhendong; NAN, Xiaofei; CHEN, Yixin; WILKINS, Dawn. A comparison of a graph database and a relational database: a data provenance perspective. In: ACM SOUTHEAST REGIONAL CONFERENCE, 48., 2010, Oxford. **Anais** [...]. New York: ACM, 2010. Disponível em: https://john.cs.olemiss.edu/~ychen/publications/conference/vicknair_acmse10.pdf.
