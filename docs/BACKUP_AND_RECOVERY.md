# Backup and recovery

## 1. Scope

A complete backup consists of:

- The PostgreSQL metadata database.
- Object storage files under the storage root.
- The encryption key ring and its key ids.
- Application configuration and secrets: database credentials, JWT secret, sync cursor
  secret, storage encryption key and previous keys, allowed origins.
- Database migration history, which lives inside the database.

Encrypted objects cannot be restored without the matching storage key ring. Back up keys
separately from the data and restrict access to both.

## 2. Backup design

- Database: logical dump with `pg_dump --format=custom --no-owner`. Run against a read
  replica or during a low write window to keep the dump consistent.
- Object storage: snapshot or replicated copy of the storage root. Files are already
  AES-256-GCM encrypted per part.
- Keys and configuration: copy from the secret manager or environment configuration into
  an encrypted secret store. Never store them in the same location as the data dump.
- Backup files must be encrypted at rest by the backup target (encrypted disk, backup
  service encryption or application archive encryption).
- Integrity: record SHA-256 checksums of each dump and object archive and verify them
  before any restore. Object parts also carry a GCM authentication tag.

## 3. Targets and policy proposed for deployment

These are targets, not measured properties of this repository:

| Item | Proposed target |
|---|---|
| Database backup frequency | Daily full dump plus write ahead log archiving |
| Object storage frequency | Daily snapshot or continuous replication |
| Recovery point objective (RPO) | 24 hours without WAL archiving, 5 minutes with WAL archiving |
| Recovery time objective (RTO) | 4 hours for a single node deployment |
| Retention | 7 daily, 4 weekly, 12 monthly copies |
| Restore test | Quarterly into an isolated environment |

## 4. Restore procedure

1. Provision an isolated host with the same PostgreSQL major version and the application
   version that matches the migration level.
2. Restore the database dump with `pg_restore --no-owner --clean --if-exists`.
3. Start the server with the backed up key ring and secrets. A missing key id fails closed
   with `IntegrityException` during decryption.
4. Restore object files to the storage root that the storage configuration points to.
5. Run Flyway migration check and application health checks.
6. Verify sign in, document listing, one document download and one audit query with a
   synthetic account.
7. Open traffic only after verification.

## 5. Actual status in this milestone

- `scripts/backup.sh` dumps PostgreSQL, archives the object root, writes a SHA-256
  manifest and prunes copies beyond the retention count. `scripts/backup.sh` tests cover
  checksums, manifest output and retention.
- `scripts/restore.sh` verifies checksums, restores PostgreSQL and unpacks objects into
  an empty root. Its test covers a bad checksum and a non-empty storage guard.
- `deploy/keepsake-backup.service` and `deploy/keepsake-backup.timer` define a daily
  systemd job. `scripts/test_deploy_config.sh` checks these files by text only. The
  timer is not installed or run here.
- `deploy/postgresql.conf` contains WAL archiving and point in time recovery settings.
  `scripts/test_deploy_config.sh` checks them by text only. No live WAL archive or
  point in time recovery run was done.
- `BackupRestoreIntegrationTest` runs a real backup and restore with embedded PostgreSQL
  14.15 and matching `pg_dump` and `pg_restore` 14.15 client tools. It dumps the database,
  copies the object storage files and key ring, restores them into a new embedded
  PostgreSQL instance with a rotated key ring, and checks login, document access, binary
  download and audit rows. The test needs PostgreSQL 14 client tools on `PATH` or in
  `-Dkeepsake.pgBin` and is skipped when the tools are missing.
- The test is a synthetic restore inside a test process. No production database or
  production object storage restore was executed.
- Therefore no recovery objective is claimed as met, and deployment disaster recovery
  readiness is not asserted. The procedure above stays a manual runbook.
- The storage encryption code also has automated tests for decrypting legacy and rotated
  key ids and for rejecting unknown key ids and tampered ciphertext.

## 6. Recovery limits

- Point in time recovery depends on PostgreSQL write ahead log archiving. A sample
  config exists in `deploy/postgresql.conf`, but no live archive was tested here.
- A restore brings back accounts, documents and audit rows as they existed at backup time.
  Data deleted after the backup can reappear.
- If a storage key is lost, affected objects stay unreadable. There is no key recovery
  service.
- Session and refresh token rows restored from backup can become valid again if they had
  not expired at backup time. Revoke all sessions after a restore if compromise is
  suspected.
