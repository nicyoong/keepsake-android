-- Prompt 15: binary metadata, multipart upload state, downloads and quotas.

CREATE TABLE stored_document (
    document_id        UUID PRIMARY KEY REFERENCES documents (id) ON DELETE CASCADE,
    owner_id           UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    storage_state      VARCHAR(30) NOT NULL,
    current_version_id UUID,
    updated_at         TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_stored_document_state CHECK (storage_state IN (
        'LOCAL_ONLY', 'UPLOAD_PENDING', 'UPLOADING', 'VERIFYING', 'AVAILABLE',
        'DOWNLOAD_PENDING', 'DOWNLOADING', 'VERIFIED', 'FAILED', 'CANCELLED',
        'DELETION_PENDING'))
);

CREATE INDEX idx_stored_document_owner_state ON stored_document (owner_id, storage_state);

CREATE TABLE document_version (
    id                   UUID PRIMARY KEY,
    document_id          UUID NOT NULL REFERENCES documents (id) ON DELETE CASCADE,
    owner_id             UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    version_number       INTEGER NOT NULL,
    object_key           VARCHAR(300) NOT NULL,
    storage_provider     VARCHAR(40) NOT NULL,
    original_filename    VARCHAR(200) NOT NULL,
    mime_type            VARCHAR(150) NOT NULL,
    file_size            BIGINT NOT NULL,
    sha256               VARCHAR(64) NOT NULL,
    encryption_algorithm VARCHAR(40) NOT NULL,
    state                VARCHAR(30) NOT NULL,
    device_id            VARCHAR(120),
    created_at           TIMESTAMPTZ NOT NULL,
    deleted_at           TIMESTAMPTZ,
    CONSTRAINT uq_document_version_object UNIQUE (object_key),
    CONSTRAINT uq_document_version_number UNIQUE (document_id, version_number),
    CONSTRAINT ck_document_version_size CHECK (file_size > 0),
    CONSTRAINT ck_document_version_sha CHECK (sha256 ~ '^[0-9a-f]{64}$'),
    CONSTRAINT ck_document_version_state CHECK (state IN (
        'LOCAL_ONLY', 'UPLOAD_PENDING', 'UPLOADING', 'VERIFYING', 'AVAILABLE',
        'DOWNLOAD_PENDING', 'DOWNLOADING', 'VERIFIED', 'FAILED', 'CANCELLED',
        'DELETION_PENDING'))
);

CREATE INDEX idx_document_version_owner ON document_version (owner_id, document_id, version_number);
