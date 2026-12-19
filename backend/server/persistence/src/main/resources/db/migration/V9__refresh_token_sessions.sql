-- Bind every refresh token to the auth session that owns its rotation chain.
ALTER TABLE refresh_tokens ADD COLUMN session_id UUID REFERENCES auth_sessions (id) ON DELETE CASCADE;
CREATE INDEX idx_refresh_tokens_session ON refresh_tokens (session_id);
