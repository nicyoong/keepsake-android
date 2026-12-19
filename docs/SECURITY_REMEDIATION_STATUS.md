# Security remediation status

This file records the follow-up fixes after the prompt 19 security work.

## Fixed and verified

- JWT secrets support a key id and a previous key list for rotation.
- Sync cursor secrets support a key id and a previous key list for rotation.
- OpenAPI and Swagger routes need authentication and API docs are disabled in prod.
- Upload start and completion, download creation and streaming are audited.
- Session listing is audited.
- Accounts can export their own audit events with `no-store`.
- Uploaded documents pass a ClamAV INSTREAM scan before publishing. Infected or
  unscannable uploads are deleted and fail closed. Production requires scanner config.
- Backup script dumps PostgreSQL, archives objects, writes checksums and prunes old copies.
- Restore script verifies checksums, restores PostgreSQL and unpacks objects into an empty root.
- TLS reverse proxy, ModSecurity WAF rules and PostgreSQL WAL archiving settings have
  startup check scripts.
- Authentication rate limits use shared PostgreSQL counters. A database backed per
  account API quota returns 429 when exceeded.
- Secret scanner script scans tracked files and runs in the security workflow.
- Systemd backup service and daily timer config exist with config checks.

## Tests run

- `cd backend && ./gradlew build --console=plain`: BUILD SUCCESSFUL.
- `bash scripts/test_backup.sh`, `bash scripts/test_restore.sh`,
  `bash scripts/test_deploy_config.sh` and `bash scripts/test_check_secrets.sh`: passed.

## Still open

- No PostgreSQL row level security or least privilege runtime database role.
- No application level encryption for metadata or audit rows.
- No per account keys, per document keys, end to end encryption or key recovery.
- No MFA, email verification, password reset, account recovery or OIDC.
- No encrypted Room database, remote wipe, biometric lock or session management screen.
- No physical device test and no rooted device protection.
- No installed or live scheduled backup job and no live point in time recovery run.
- No live deployment restore.
- Audit rows have no retention job. A database admin can still disable the audit trigger.
- No CVE scanner, dependency lockfile or container scan exists.
- The CI workflow was not run on a runner.
- Documentation outside this file still needs an update for the fixed items.
- The deploy configs were checked by text assertions only; nginx, ModSecurity and
  PostgreSQL were not run with them here.
