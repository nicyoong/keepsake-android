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
