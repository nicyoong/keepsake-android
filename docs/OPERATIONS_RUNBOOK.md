# Operations runbook

Use this runbook for the single host deployment in `docs/PRODUCTION_DEPLOYMENT.md`.
Replace placeholder paths and service names with host values before use.

## First checks

    docker compose -f deploy/docker-compose.prod.yml ps
    curl -fsS http://127.0.0.1:8080/api/v1/health/live
    curl -fsS http://127.0.0.1:8080/api/v1/health/ready
    docker compose -f deploy/docker-compose.prod.yml logs --tail=200 backend

Check the correlation id from any user error report and find it in the logs.

## Backend not running

1. Check the container status and recent logs.
2. Check host disk and memory. A full disk can stop logs and writes.
3. Verify the environment file exists, has mode 600 and has every required value.
4. Restart only the backend: `docker compose -f deploy/docker-compose.prod.yml restart backend`.
5. Confirm both health routes before closing the incident.

## Readiness returns 503

1. Liveness still proves the process is running.
2. Check PostgreSQL health and disk space.
3. Check the connection pool settings and database connection limits.
4. If the database restarted, wait for recovery, then confirm readiness.
5. Do not route traffic to a not ready instance.

## Database failure

1. Stop backend writes if the database is corrupt.
2. Preserve logs and disk state before recovery.
3. Restore from the latest verified backup with `scripts/restore.sh` only on a clean
   target. See `docs/BACKUP_AND_RECOVERY.md`.
4. Validate Flyway history and row counts, then start the backend.
5. Record the recovery point and any lost writes.

## Object storage or upload failure

1. Check the `keepsake_objects` volume and free space.
2. Check file ownership for uid 10001 and the encryption key ring.
3. Do not remove parts without confirming no active upload session uses them.
4. Run the storage cleanup job check and inspect audit logs for failed uploads.
5. A missing storage key makes old objects unreadable. Restore the key before data.

## Scanner unavailable

Production fails closed when the malware scanner is required and unavailable. Check the
scanner host, port and health, then retry the upload. Do not disable the requirement in
production without a documented risk acceptance.

## Backup failure

1. Read the systemd unit status and journal: `systemctl status keepsake-backup`.
2. Check target space, database connectivity and file permissions.
3. Run the backup manually with the backup environment file.
4. Verify checksums and confirm a restore test is scheduled.
5. Escalate if no successful backup exists within the recovery target.

## Authentication abuse

1. Inspect auth audit rows and rate limiter counters for the source account.
2. Revoke active sessions when compromise is suspected.
3. Block the source at the reverse proxy when needed.
4. Rotate JWT or sync secrets only when token compromise is confirmed. See
   `docs/INCIDENT_RESPONSE.md`.

## Background work stops

1. Check scheduler logs for `AutomationJob`, `StorageCleanupJob` and `AuditRetentionJob`.
2. Inspect unprocessed rows in `automation_events` and workflow audit tables.
3. Check database locks and connection pool use.
4. Restart the backend and confirm lag falls. Duplicate event handling is idempotent.

## Graceful shutdown and deploy

The server stops accepting new requests and drains for up to 20 seconds. On deploy,
wait for the old container to stop before checking readiness on the new one.

## Rollback

Use `docs/RELEASE_PROCESS.md`. Do not edit applied Flyway migration files. Restore a
backup for schema rollback.
