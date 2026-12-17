-- Change feed: durable server change feed. Sequence is global and monotonic.

CREATE TABLE change_log (
    sequence          BIGSERIAL PRIMARY KEY,
    owner_id          UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    resource_type     VARCHAR(20) NOT NULL,
    resource_id       UUID NOT NULL,
    resource_version  BIGINT NOT NULL,
    change_type       VARCHAR(20) NOT NULL,
    changed_at        TIMESTAMPTZ NOT NULL,
    deleted           BOOLEAN NOT NULL,
    payload           TEXT NOT NULL DEFAULT '{}',
    CONSTRAINT ck_change_log_type CHECK (
        change_type IN ('CREATED', 'UPDATED', 'DELETED')
    )
);

CREATE INDEX idx_change_log_owner_sequence ON change_log (owner_id, sequence);
CREATE INDEX idx_change_log_resource ON change_log (owner_id, resource_type, resource_id);
