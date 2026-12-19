-- Authentication sessions bound to device context and refresh token rotation.
CREATE TABLE auth_sessions (
    id UUID PRIMARY KEY, user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    device_id VARCHAR(120), device_name VARCHAR(120) NOT NULL DEFAULT '',
    client_version VARCHAR(40) NOT NULL DEFAULT '', created_at TIMESTAMPTZ NOT NULL,
    last_used_at TIMESTAMPTZ NOT NULL, expires_at TIMESTAMPTZ NOT NULL, revoked_at TIMESTAMPTZ
);
CREATE INDEX idx_auth_sessions_user ON auth_sessions (user_id);
