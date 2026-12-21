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
- Password reset issues one time hashed tokens, revokes all sessions and is audited.
  Only a local outbox notifier exists; real email delivery is not implemented.
- An audit retention job purges rows older than 365 days by default. The database
  function rejects cutoffs younger than 30 days and normal delete stays blocked.

- Dependency CVE scanner script with a fake scanner test and a CI step.
- Container hardening checks and a non root user in the backend Dockerfile.
- Container CVE scanner script with a fake scanner test.
- Row level security policies on four owned tables with an embedded PostgreSQL test
  for a non owner role. The running server does not use them yet.

## Tests run

- `bash scripts/test_scan_dependencies.sh`, `bash scripts/test_container_hardening.sh`
  and `bash scripts/test_scan_container.sh`: passed.
- `cd backend && ./gradlew :server:app:test --tests
  "*EmbeddedPostgresApplicationTest.rowLevelSecurityLimitsRowsToTheSessionAccount"`:
  passed.
- Earlier full build: `cd backend && ./gradlew build --console=plain`: BUILD SUCCESSFUL.
- `bash scripts/test_backup.sh`, `bash scripts/test_restore.sh`,
  `bash scripts/test_deploy_config.sh` and `bash scripts/test_check_secrets.sh`: passed.

## Still open

- Row level security policies exist, but the server connects as the table owner and
  does not set the session account. A least privilege role SQL script exists and is
  text checked, but the server was not switched to that role.
- No application level encryption for metadata or audit rows.
- No per account keys, per document keys, end to end encryption or key recovery.
- No real email delivery, MFA, email verification, account recovery or OIDC.
- No encrypted Room database, remote wipe, biometric lock or session management screen.
- No physical device test and no rooted device protection.
- No installed or live scheduled backup job and no live point in time recovery run.
- No live deployment restore.
- A database admin can still disable the audit trigger.
- No dependency lockfile or Gradle verification metadata exists.
- CVE scanners ran only with fake scanners in tests; no real scan or container build ran
  here. The CI workflow was not run on a runner.
- The deploy configs were checked by text assertions only; nginx, ModSecurity and
  PostgreSQL were not run with them here.

## Prompt 20 additions

- Liveness and readiness routes exist. Readiness checks the database and hides error
  details. Tests cover live, ready and failed database readiness.
- Production config enforces graceful shutdown, bounded Hikari timeouts, hidden health
  details and a readiness health check in the container.
- Console and JSON logs carry service, correlation, trace, operation and outcome
  fields and roll JSON files with a size and age cap. Trace fields are placeholders;
  no tracing exporter exists.
- Production compose keeps PostgreSQL private, persists data and objects, sets resource
  limits and reads secrets from a host file. An example template lists empty secrets.
- Android release signing reads external environment values. R8 ignores the optional
  PDFBox class, release lint passes, adaptive icons exist and release blocks cleartext.
- CI runs all Android unit tests, lint, release build and the new config checks. The
  release workflow is manual and has no deploy job.
- A temporary test key signed the release APK and `apksigner verify` passed. No real
  signing key exists in the repo.
- Still open: no login UI, document only Android sync, inactive row level security,
  unswitched database role, placeholder API URL, no real email, MFA, OIDC or device run.

### Prompt 20 test results

- Backend `./gradlew build`: BUILD SUCCESSFUL, 509 tests, 0 failures, 3 skipped.
- Android all module `testDebugUnitTest` plus lint, debug, release and bundle: passed,
  1,571 tests, 0 failures, with AAR metadata exclusions.
- All `scripts/test_*.sh`, dependency hygiene, secret scan and container hardening
  text checks passed. Real scanners and Docker were not run.
