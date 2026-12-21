# Disaster recovery

This plan covers loss of the single production host, database corruption, object
storage loss and lost keys. It is a plan, not a claim that a full live restore ran.

## Targets and reality

- Proposed targets in `docs/BACKUP_AND_RECOVERY.md`: RPO 24 hours without write ahead
  log archiving, RTO 4 hours for a single host.
- Backup and restore scripts exist under `scripts/` and have fake tool tests plus an
  embedded PostgreSQL restore integration test.
- The systemd backup service and timer templates under `deploy/` must be installed,
  enabled and monitored on the real host.
- No live production backup, off site copy, key recovery or full host rebuild was
  tested in this workspace.

## What must be backed up

1. PostgreSQL database dump with checksum.
2. Object storage archive under the storage root with checksum.
3. Storage encryption key ring, including previous keys.
4. JWT secret, sync cursor secret and other environment configuration.
5. TLS private keys and reverse proxy configuration.

Keys and data must not share one backup location. Losing the storage key ring makes all
encrypted object parts unreadable, even with a complete object archive.

## Recovery steps

1. Declare the disaster and freeze new writes. Record the last known good time.
2. Provision a clean host with the same release image and configuration.
3. Restore secrets and keys from the separate secret store first.
4. Restore the database with `scripts/restore.sh` against an empty target database.
5. Restore the object archive into the configured storage root with correct ownership.
6. Start PostgreSQL, then the backend. Confirm Flyway history and readiness.
7. Check account, document, entity, event and relationship counts against the backup.
8. Open a few documents and verify object decryption and checksums.
9. Resume traffic and monitor errors, authentication and storage failures.
10. Record actual RPO and RTO, data loss and follow up actions.

## Partial failures

- Database only: restore the dump, keep the object volume, verify document links.
- Objects only: restore the archive, keep the database, verify encryption key ids.
- Lost key only: treat affected objects as unrecoverable unless a backed up key exists.
  Notify affected users and document the loss.
- Lost host: rebuild from the release artifacts and backups. There is no hot standby.

## Test schedule

Run a restore drill on a clean host before launch and at least quarterly. Log the date,
backup age, restore duration, checksum result, sample checks and failures. Do not mark
backup as working until a restore drill passes.
