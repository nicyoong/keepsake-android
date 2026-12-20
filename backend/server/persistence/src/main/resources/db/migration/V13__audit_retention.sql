-- Controlled audit retention purge. Normal UPDATE and DELETE stay blocked.
CREATE OR REPLACE FUNCTION security_audit_append_only() RETURNS trigger AS $$
BEGIN
    IF TG_OP = 'DELETE'
       AND current_setting('keepsake.audit_purge', true) = 'on'
       AND OLD.occurred_at < current_setting('keepsake.audit_cutoff')::timestamptz THEN
        RETURN OLD;
    END IF;
    RAISE EXCEPTION 'security_audit_events is append only';
END;
$$ LANGUAGE plpgsql;

CREATE FUNCTION purge_security_audit_events(cutoff TIMESTAMPTZ) RETURNS BIGINT AS $$
DECLARE removed BIGINT;
BEGIN
    IF cutoff IS NULL OR cutoff > now() - interval '30 days' THEN
        RAISE EXCEPTION 'audit retention cutoff must keep at least 30 days';
    END IF;
    PERFORM set_config('keepsake.audit_purge', 'on', true);
    PERFORM set_config('keepsake.audit_cutoff', cutoff::text, true);
    DELETE FROM security_audit_events WHERE occurred_at < cutoff;
    GET DIAGNOSTICS removed = ROW_COUNT;
    RETURN removed;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER SET search_path = public;
REVOKE ALL ON FUNCTION purge_security_audit_events(TIMESTAMPTZ) FROM PUBLIC;
