-- Sync foundation: device registration and durable operation idempotency.

CREATE TABLE devices (
    id             UUID PRIMARY KEY,
    account_id     UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name           VARCHAR(120) NOT NULL,
    platform       VARCHAR(40) NOT NULL,
    app_version    VARCHAR(40) NOT NULL,
    registered_at  TIMESTAMPTZ NOT NULL,
    last_sync_at   TIMESTAMPTZ,
    active         BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE INDEX idx_devices_account ON devices (account_id, registered_at);

CREATE TABLE processed_operations (
    account_id   UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    operation_id VARCHAR(100) NOT NULL,
    outcome      TEXT NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (account_id, operation_id)
);

CREATE INDEX idx_processed_operations_created ON processed_operations (created_at);
