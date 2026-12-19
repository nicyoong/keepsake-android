-- Append only security audit events. No foreign key so an account purge cannot rewrite history.
CREATE TABLE security_audit_events (
    id UUID PRIMARY KEY, account_id UUID, actor_id UUID, action VARCHAR(80) NOT NULL,
    resource_type VARCHAR(60) NOT NULL, resource_id VARCHAR(160), outcome VARCHAR(20) NOT NULL,
    correlation_id VARCHAR(64), occurred_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_security_audit_outcome CHECK (outcome IN ('SUCCESS', 'FAILURE', 'DENIED'))
);
CREATE INDEX idx_security_audit_account_time ON security_audit_events (account_id, occurred_at DESC);
CREATE FUNCTION security_audit_append_only() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'security_audit_events is append only';
END;
$$ LANGUAGE plpgsql;
CREATE TRIGGER trg_security_audit_no_change BEFORE UPDATE OR DELETE ON security_audit_events
FOR EACH ROW EXECUTE FUNCTION security_audit_append_only();
