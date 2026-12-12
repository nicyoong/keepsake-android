-- Flyway migration 001: backend foundation schema
-- One account owns every row. Ids are UUIDs. Timestamps are UTC instants.
-- Binary document content is not stored in this milestone.

CREATE TABLE users (
    id                UUID PRIMARY KEY,
    email             VARCHAR(320) NOT NULL,
    normalized_email  VARCHAR(320) NOT NULL,
    password_hash     VARCHAR(255) NOT NULL,
    display_name      VARCHAR(120) NOT NULL,
    status            VARCHAR(20) NOT NULL,
    created_at        TIMESTAMPTZ NOT NULL,
    updated_at        TIMESTAMPTZ NOT NULL,
    deactivated_at    TIMESTAMPTZ,
    version           BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_users_normalized_email UNIQUE (normalized_email),
    CONSTRAINT ck_users_status CHECK (status IN ('ACTIVE', 'DEACTIVATED'))
);

CREATE TABLE refresh_tokens (
    id           UUID PRIMARY KEY,
    user_id      UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash   VARCHAR(64) NOT NULL,
    expires_at   TIMESTAMPTZ NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL,
    revoked_at   TIMESTAMPTZ,
    replaced_by  UUID,
    CONSTRAINT uq_refresh_tokens_hash UNIQUE (token_hash)
);

CREATE INDEX idx_refresh_tokens_user ON refresh_tokens (user_id);
CREATE INDEX idx_refresh_tokens_expiry ON refresh_tokens (expires_at);

CREATE TABLE documents (
    id                 UUID PRIMARY KEY,
    owner_id           UUID NOT NULL REFERENCES users (id),
    client_id          VARCHAR(120),
    title              VARCHAR(300) NOT NULL,
    original_filename  VARCHAR(255) NOT NULL,
    mime_type          VARCHAR(150) NOT NULL,
    file_size          BIGINT,
    document_type      VARCHAR(20) NOT NULL,
    creation_date      DATE,
    last_modified_at   TIMESTAMPTZ,
    processing_status  VARCHAR(20) NOT NULL,
    tags               JSONB NOT NULL DEFAULT '[]'::jsonb,
    created_at         TIMESTAMPTZ NOT NULL,
    updated_at         TIMESTAMPTZ NOT NULL,
    deleted_at         TIMESTAMPTZ,
    version            BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_documents_owner_client UNIQUE (owner_id, client_id),
    CONSTRAINT ck_documents_file_size CHECK (file_size IS NULL OR file_size >= 0)
);

CREATE INDEX idx_documents_owner_created ON documents (owner_id, created_at DESC);
CREATE INDEX idx_documents_owner_status ON documents (owner_id, processing_status);

CREATE TABLE entities (
    id               UUID PRIMARY KEY,
    owner_id         UUID NOT NULL REFERENCES users (id),
    kind             VARCHAR(30) NOT NULL,
    canonical_name   VARCHAR(200) NOT NULL,
    normalized_name  VARCHAR(200) NOT NULL,
    aliases          JSONB NOT NULL DEFAULT '[]'::jsonb,
    confidence       REAL NOT NULL,
    created_at       TIMESTAMPTZ NOT NULL,
    updated_at       TIMESTAMPTZ NOT NULL,
    deleted_at       TIMESTAMPTZ,
    version          BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_entities_confidence CHECK (confidence >= 0 AND confidence <= 1)
);

CREATE UNIQUE INDEX uq_entities_owner_kind_name
    ON entities (owner_id, kind, normalized_name)
    WHERE deleted_at IS NULL;
CREATE INDEX idx_entities_owner_created ON entities (owner_id, created_at DESC);

CREATE TABLE events (
    id           UUID PRIMARY KEY,
    owner_id     UUID NOT NULL REFERENCES users (id),
    document_id  UUID REFERENCES documents (id) ON DELETE SET NULL,
    title        VARCHAR(300) NOT NULL,
    description  VARCHAR(2000),
    category     VARCHAR(40) NOT NULL,
    event_date   DATE,
    start_at     TIMESTAMPTZ,
    end_at       TIMESTAMPTZ,
    timezone     VARCHAR(64),
    all_day      BOOLEAN NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL,
