-- Row level security keyed by the keepsake.account_id session setting.
-- The table owner and superuser bypass these policies until a non owner role is used.
ALTER TABLE documents ENABLE ROW LEVEL SECURITY;
CREATE POLICY documents_account_isolation ON documents
    USING (owner_id = nullif(current_setting('keepsake.account_id', true), '')::uuid)
    WITH CHECK (owner_id = nullif(current_setting('keepsake.account_id', true), '')::uuid);
ALTER TABLE entities ENABLE ROW LEVEL SECURITY;
CREATE POLICY entities_account_isolation ON entities
    USING (owner_id = nullif(current_setting('keepsake.account_id', true), '')::uuid)
    WITH CHECK (owner_id = nullif(current_setting('keepsake.account_id', true), '')::uuid);
ALTER TABLE events ENABLE ROW LEVEL SECURITY;
CREATE POLICY events_account_isolation ON events
    USING (owner_id = nullif(current_setting('keepsake.account_id', true), '')::uuid)
    WITH CHECK (owner_id = nullif(current_setting('keepsake.account_id', true), '')::uuid);
ALTER TABLE relationships ENABLE ROW LEVEL SECURITY;
CREATE POLICY relationships_account_isolation ON relationships
    USING (owner_id = nullif(current_setting('keepsake.account_id', true), '')::uuid)
    WITH CHECK (owner_id = nullif(current_setting('keepsake.account_id', true), '')::uuid);
