-- Tabelas do integrador (ver docs/mapeamento-ids.md). Idempotente: pode rodar várias vezes.
CREATE SCHEMA IF NOT EXISTS integracao;

CREATE TABLE IF NOT EXISTS integracao.id_mapping (
  canonical_id UUID        PRIMARY KEY,
  entity_type  VARCHAR(30) NOT NULL,
  pg_id        BIGINT      NOT NULL,
  created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
  last_occurred_at TIMESTAMPTZ,
  UNIQUE (entity_type, pg_id)
);

ALTER TABLE integracao.id_mapping ADD COLUMN IF NOT EXISTS last_occurred_at TIMESTAMPTZ;

CREATE TABLE IF NOT EXISTS integracao.processed_event (
  event_id     UUID        PRIMARY KEY,
  processed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
