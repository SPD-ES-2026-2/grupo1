# Mapeamento de IDs

PostgreSQL usa chaves numéricas (`pgId`) e o modelo canônico usa UUID ([modelo-canonico.md](modelo-canonico.md)). O integrador mantém uma tabela de correspondência entre os dois. O Neo4j **não usa o ID interno dele**: guarda o UUID em `id` e o ID do PostgreSQL em `pgId`.

## Tabelas do integrador

Ficam no schema `integracao` do PostgreSQL:

```sql
CREATE SCHEMA IF NOT EXISTS integracao;

CREATE TABLE integracao.id_mapping (
  canonical_id UUID        PRIMARY KEY,
  entity_type  VARCHAR(30) NOT NULL,
  pg_id        BIGINT      NOT NULL,
  created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
  last_occurred_at TIMESTAMPTZ,
  UNIQUE (entity_type, pg_id)
);

CREATE TABLE integracao.processed_event (
  event_id     UUID        PRIMARY KEY,
  processed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

- `id_mapping` liga cada entidade (`entity_type` + `pg_id`) ao seu UUID canônico. `last_occurred_at` guarda o `occurredAt` do último evento aplicado à entidade (nulo enquanto nenhum foi aplicado).
- `processed_event` guarda os eventos já tratados, para garantir idempotência ([esquema-eventos.md](esquema-eventos.md)). O receptor idempotente segue esta ordem:
  1. **Verifica na entrada.** Depois de validar o envelope e antes da tradução, o integrador consulta o `eventId` em `processed_event`. Se ele já estiver lá, o evento é descartado como duplicado (registrado em log), sem tradução nem escrita no destino.
  2. **Registra depois da escrita.** O `eventId` só é gravado (`INSERT ... ON CONFLICT DO NOTHING`) depois que a escrita no destino terminou sem erro. Evento descartado por ser mais antigo que o último aplicado (regra 7) também conta como tratado e é registrado.
  3. **Falha não registra.** Evento inválido ou que falha na tradução ou na escrita (por exemplo, Neo4j fora do ar) não é registrado, para poder ser reprocessado quando houver *retry* (issue #42).
  4. **Só `spd.pg.events` por enquanto.** Eventos de `spd.neo.events` ainda não têm tratamento e não são registrados; o controle passa a valer para eles quando forem tratados.
- `AccountDevice` não tem ID próprio: é identificada por (`accountId`, `deviceId`) e fica fora do `id_mapping`.

## Regras

1. **PostgreSQL → Neo4j.** O integrador consulta `(entity_type, pg_id)`. Se não existir, gera um UUID e insere em `id_mapping`. Depois grava o nó no Neo4j com `id` = UUID e `pgId` = ID do PostgreSQL.
2. **Chaves estrangeiras.** Campos como `customerPgId`, `originAccountPgId` ou `devicePgId` (→ `deviceId`) são convertidos para UUID pelo mesmo mapeamento antes de montar a entidade canônica. `devicePgId` é opcional em `transaction.created`: se vier ausente, `deviceId` fica ausente, sem erro.
3. **Pai ainda não mapeado.** Se o evento referencia uma entidade pai que ainda não tem mapeamento (por exemplo, `account.created` antes de `customer.created`, ou `account_device.linked` antes de `device.created`), o integrador **não** manda o evento para *retry* nem para `spd.dlq`: resolve a chave estrangeira pela regra 2 (gera o UUID do pai e o registra em `id_mapping`) e cria no Neo4j um nó "esboço" do pai, só com o `id` ([modelo-grafo.md](modelo-grafo.md)). Quando o evento do pai chega, o `MERGE` por `id` completa as propriedades do mesmo nó, e o UUID é o mesmo, pois já está no mapeamento. *Retry* e `spd.dlq` ficam para falhas de infraestrutura (Neo4j ou PostgreSQL indisponível, issue #42) e para eventos inválidos.
4. **Neo4j → PostgreSQL.** Eventos da API trazem o UUID. O integrador resolve o `pg_id` em `id_mapping` e grava a decisão de risco na transação correspondente.
5. **Atomicidade.** A inserção em `id_mapping` e a escrita no destino devem ser tratadas como uma unidade; se a escrita no destino falhar, o evento é refeito sem criar um segundo UUID, graças à restrição `UNIQUE (entity_type, pg_id)`.
6. **Exclusão.** Ao excluir uma entidade, o mapeamento é mantido, para o UUID não ser reaproveitado e eventos atrasados não ressuscitarem o registro.
7. **Ordem dos eventos.** Ao aplicar um evento `created` ou `updated`, o integrador só grava no destino se o `occurredAt` do evento for maior que `last_occurred_at` (ou se este for nulo). A atualização de `last_occurred_at` acontece na mesma transação da escrita no destino, por exemplo `UPDATE integracao.id_mapping SET last_occurred_at = ? WHERE canonical_id = ? AND (last_occurred_at IS NULL OR last_occurred_at < ?)`; se nenhuma linha for alterada, o evento é mais antigo que o último aplicado e é descartado (e registrado em log). Como o mapeamento é mantido após a exclusão (regra 6), `last_occurred_at` também impede que um `updated` atrasado ressuscite um registro excluído. `AccountDevice` não tem linha em `id_mapping`, então a ordem de `account_device.linked`/`unlinked` não é controlada: é uma limitação conhecida, e um evento atrasado pode sobrescrever `firstSeen`/`lastSeen` com valores antigos ou recriar um `USES_DEVICE` já removido.

## Exemplo

| `entity_type` | `pg_id` | `canonical_id` |
|---|---|---|
| `Account` | 42 | `3f2504e0-4f89-41d3-9a0c-0305e82c3301` |

No Neo4j:

```cypher
(:Account {id: "3f2504e0-4f89-41d3-9a0c-0305e82c3301", pgId: 42})
```
