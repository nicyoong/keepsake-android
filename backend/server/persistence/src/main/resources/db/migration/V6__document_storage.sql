-- Document storage: binary metadata, multipart upload state, downloads and quotas.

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

CREATE TABLE upload_session (
    id                   UUID PRIMARY KEY,
    document_id          UUID NOT NULL REFERENCES documents (id) ON DELETE CASCADE,
    owner_id             UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    device_id            VARCHAR(120),
    expected_size        BIGINT NOT NULL,
    expected_sha256      VARCHAR(64) NOT NULL,
    mime_type            VARCHAR(150) NOT NULL,
    original_filename    VARCHAR(200) NOT NULL,
    part_size            BIGINT NOT NULL,
    expected_parts       INTEGER NOT NULL,
    state                VARCHAR(20) NOT NULL,
    object_key           VARCHAR(300) NOT NULL,
    provider_upload_id   VARCHAR(200) NOT NULL,
    storage_provider     VARCHAR(40) NOT NULL,
    encryption_algorithm VARCHAR(40) NOT NULL,
    created_at           TIMESTAMPTZ NOT NULL,
    updated_at           TIMESTAMPTZ NOT NULL,
    expires_at           TIMESTAMPTZ NOT NULL,
    completed_version_id UUID,
    CONSTRAINT uq_upload_session_object UNIQUE (object_key),
    CONSTRAINT ck_upload_session_state CHECK (state IN (
        'ACTIVE', 'VERIFYING', 'COMPLETED', 'CANCELLED', 'EXPIRED', 'FAILED')),
    CONSTRAINT ck_upload_session_parts CHECK (expected_parts > 0)
);

CREATE INDEX idx_upload_session_owner_state ON upload_session (owner_id, state, expires_at);
CREATE UNIQUE INDEX uq_upload_session_active
    ON upload_session (owner_id, document_id, expected_sha256)
    WHERE state = 'ACTIVE';

CREATE TABLE upload_part (
    id          UUID PRIMARY KEY,
    session_id  UUID NOT NULL REFERENCES upload_session (id) ON DELETE CASCADE,
    part_number INTEGER NOT NULL,
    plain_size  BIGINT NOT NULL,
    stored_size BIGINT NOT NULL,
    sha256      VARCHAR(64) NOT NULL,
    etag        VARCHAR(200) NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_upload_part_number UNIQUE (session_id, part_number),
    CONSTRAINT ck_upload_part_number CHECK (part_number > 0)
);

CREATE TABLE download_session (
    id          UUID PRIMARY KEY,
    document_id UUID NOT NULL REFERENCES documents (id) ON DELETE CASCADE,
    owner_id    UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    version_id  UUID NOT NULL REFERENCES document_version (id) ON DELETE CASCADE,
    device_id   VARCHAR(120),
    created_at  TIMESTAMPTZ NOT NULL,
    expires_at  TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_download_session_expires ON download_session (expires_at);

CREATE TABLE storage_quota (
    owner_id       UUID PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    max_bytes      BIGINT NOT NULL,
    used_bytes     BIGINT NOT NULL DEFAULT 0,
    reserved_bytes BIGINT NOT NULL DEFAULT 0,
    updated_at     TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_storage_quota_non_negative CHECK (used_bytes >= 0 AND reserved_bytes >= 0),
    CONSTRAINT ck_storage_quota_limit CHECK (max_bytes > 0)
);

CREATE TABLE storage_reservation (
    upload_session_id UUID PRIMARY KEY REFERENCES upload_session (id) ON DELETE CASCADE,
    owner_id          UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    bytes             BIGINT NOT NULL,
    state             VARCHAR(20) NOT NULL,
    created_at        TIMESTAMPTZ NOT NULL,
    updated_at        TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_storage_reservation_state CHECK (state IN ('RESERVED', 'CONSUMED', 'RELEASED')),
    CONSTRAINT ck_storage_reservation_bytes CHECK (bytes > 0)
);

CREATE INDEX idx_storage_reservation_owner ON storage_reservation (owner_id, state);
