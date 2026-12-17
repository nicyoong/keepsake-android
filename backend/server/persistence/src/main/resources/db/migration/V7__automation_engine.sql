CREATE TABLE automation_events (
    id VARCHAR(160) PRIMARY KEY,
    owner_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    event_type VARCHAR(60) NOT NULL,
    aggregate_type VARCHAR(60) NOT NULL,
    aggregate_id VARCHAR(160) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    payload_json TEXT NOT NULL,
    attempts INT NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ,
    processed_at TIMESTAMPTZ,
    dead_letter BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE TABLE automation_rules (
    id VARCHAR(160) PRIMARY KEY,
    owner_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name VARCHAR(200) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    rule_json TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    version INT NOT NULL DEFAULT 1
);
CREATE INDEX idx_automation_rules_owner ON automation_rules (owner_id);
CREATE TABLE automation_executions (
    id VARCHAR(220) PRIMARY KEY,
    owner_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    event_id VARCHAR(160) NOT NULL,
    rule_id VARCHAR(160) NOT NULL,
    state VARCHAR(30) NOT NULL,
    attempt_count INT NOT NULL DEFAULT 0,
    execution_json TEXT NOT NULL,
    next_attempt_at TIMESTAMPTZ
);
CREATE TABLE automation_reminders (
    id VARCHAR(160) PRIMARY KEY,
    owner_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    document_id VARCHAR(160),
    status VARCHAR(30) NOT NULL,
    due_at TIMESTAMPTZ NOT NULL,
    reminder_json TEXT NOT NULL
);
CREATE INDEX idx_automation_reminders_owner_due ON automation_reminders (owner_id, due_at);
CREATE TABLE automation_notifications (
    id VARCHAR(160) PRIMARY KEY,
    owner_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    status VARCHAR(30) NOT NULL,
    scheduled_at TIMESTAMPTZ NOT NULL,
    dedupe_key VARCHAR(220) NOT NULL,
    notification_json TEXT NOT NULL,
    CONSTRAINT uq_automation_notifications_dedupe UNIQUE (owner_id, dedupe_key)
);
CREATE INDEX idx_automation_notifications_due ON automation_notifications (status, scheduled_at);
CREATE TABLE automation_suggestions (
    id VARCHAR(160) PRIMARY KEY,
    owner_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    status VARCHAR(30) NOT NULL,
    dedupe_key VARCHAR(220) NOT NULL,
    suggestion_json TEXT NOT NULL,
    CONSTRAINT uq_automation_suggestions_dedupe UNIQUE (owner_id, dedupe_key)
);
CREATE TABLE automation_audit (
    id VARCHAR(220) PRIMARY KEY,
    owner_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    execution_id VARCHAR(220),
    event_id VARCHAR(160),
    rule_id VARCHAR(160),
    phase VARCHAR(60) NOT NULL,
    message VARCHAR(300) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_automation_audit_owner_time ON automation_audit (owner_id, occurred_at DESC);
