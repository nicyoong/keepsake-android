-- Least privilege runtime role. Run as the schema owner after Flyway migrations.
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'keepsake_app') THEN
        CREATE ROLE keepsake_app NOLOGIN;
    END IF;
END $$;
REVOKE CREATE ON SCHEMA public FROM PUBLIC, keepsake_app;
GRANT USAGE ON SCHEMA public TO keepsake_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO keepsake_app;
REVOKE UPDATE, DELETE, TRUNCATE ON security_audit_events FROM keepsake_app;
GRANT SELECT, INSERT ON security_audit_events TO keepsake_app;
GRANT EXECUTE ON FUNCTION purge_security_audit_events(TIMESTAMPTZ) TO keepsake_app;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO keepsake_app;
DO $$ BEGIN
    EXECUTE format('GRANT CONNECT ON DATABASE %I TO keepsake_app', current_database());
END $$;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO keepsake_app;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT USAGE, SELECT ON SEQUENCES TO keepsake_app;
