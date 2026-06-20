-- Schema: rag_db  (rag-service)
-- \c rag_db
--
-- Equivalente consolidado de las migraciones de Alembic 0001..0004.
-- Requiere pgvector. EMBEDDING_DIMENSIONS por defecto = 1024.

CREATE EXTENSION IF NOT EXISTS vector;
CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE IF NOT EXISTS documents (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    filename         TEXT         NOT NULL,
    content_type     TEXT,
    size_bytes       INTEGER,
    sha256           CHAR(64)     NOT NULL UNIQUE,
    content          BYTEA        NOT NULL,
    markdown_content TEXT,
    status           TEXT         NOT NULL,
    error_message    TEXT,
    extra            JSONB        NOT NULL DEFAULT '{}'::jsonb,
    uploaded_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    office           TEXT         NOT NULL DEFAULT 'all',
    department       TEXT         NOT NULL DEFAULT 'all',
    classification   TEXT         NOT NULL DEFAULT 'internal',
    groups           TEXT[]       NOT NULL DEFAULT ARRAY[]::text[]
);

CREATE TABLE IF NOT EXISTS chunks (
    id             UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    document_id    UUID         NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
    content        TEXT         NOT NULL,
    content_hash   CHAR(64)     NOT NULL,
    embedding      vector(1024) NOT NULL,
    chunk_index    INTEGER      NOT NULL,
    extra          JSONB        NOT NULL DEFAULT '{}'::jsonb,
    office         TEXT         NOT NULL DEFAULT 'all',
    department     TEXT         NOT NULL DEFAULT 'all',
    classification TEXT         NOT NULL DEFAULT 'internal',
    groups         TEXT[]       NOT NULL DEFAULT ARRAY[]::text[]
);

CREATE INDEX IF NOT EXISTS chunks_document_id_idx ON chunks (document_id);
CREATE INDEX IF NOT EXISTS chunks_embedding_hnsw  ON chunks USING hnsw (embedding vector_cosine_ops);
CREATE INDEX IF NOT EXISTS chunks_scope_idx       ON chunks (office, department, classification);
CREATE INDEX IF NOT EXISTS chunks_groups_idx      ON chunks USING GIN (groups);

CREATE TABLE IF NOT EXISTS embedding_cache (
    content_hash CHAR(64)     PRIMARY KEY,
    embedding    vector(1024) NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS audit_log (
    id                        UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    timestamp                 TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    endpoint                  TEXT        NOT NULL,
    query                     TEXT        NOT NULL,
    viewer_office             TEXT        NOT NULL,
    viewer_department         TEXT        NOT NULL,
    viewer_max_classification TEXT        NOT NULL,
    viewer_groups             TEXT[]      NOT NULL DEFAULT ARRAY[]::text[],
    chunks_returned           INTEGER     NOT NULL,
    chunk_ids                 UUID[]      NOT NULL DEFAULT ARRAY[]::uuid[],
    document_ids              UUID[]      NOT NULL DEFAULT ARRAY[]::uuid[],
    top_score                 FLOAT,
    latency_ms                INTEGER     NOT NULL,
    extra                     JSONB       NOT NULL DEFAULT '{}'::jsonb
);

CREATE INDEX IF NOT EXISTS audit_log_timestamp_idx ON audit_log (timestamp DESC);
CREATE INDEX IF NOT EXISTS audit_log_viewer_idx    ON audit_log (viewer_office, viewer_department, timestamp DESC);
