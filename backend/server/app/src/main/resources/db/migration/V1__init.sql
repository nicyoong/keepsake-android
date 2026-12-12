-- Flyway migration 001: base schema
-- pgvector extension (required for semantic search)

CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE IF NOT EXISTS documents (
    id            TEXT PRIMARY KEY,
    user_id       TEXT NOT NULL,
    content_hash  TEXT NOT NULL UNIQUE,
    name          TEXT NOT NULL,
    type          TEXT NOT NULL,
    state         TEXT NOT NULL DEFAULT 'queued',
    summary       TEXT,
    checksum      TEXT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_documents_user ON documents (user_id);
CREATE INDEX idx_documents_state ON documents (state);

CREATE TABLE IF NOT EXISTS chunks (
    id                TEXT PRIMARY KEY,
    document_id       TEXT NOT NULL REFERENCES documents (id),
    seq               INT  NOT NULL,
    page              INT,
    section           TEXT,
    text              TEXT NOT NULL,
    char_start        INT NOT NULL DEFAULT 0,
    char_end          INT NOT NULL DEFAULT 0,
    embedding         vector,
    embedding_model   TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_chunks_document ON chunks (document_id, seq);
CREATE INDEX idx_chunks_embedding_model ON chunks (embedding_model);

CREATE TABLE IF NOT EXISTS entities (
    id              TEXT PRIMARY KEY,
    user_id         TEXT NOT NULL,
    kind            TEXT NOT NULL,
    canonical_name  TEXT NOT NULL,
    aliases         JSONB NOT NULL DEFAULT '[]',
    confidence      REAL NOT NULL DEFAULT 1.0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

