# Final engineering report

Date: 2026-12-21. Branch: `prompt-20-production-readiness`. Nothing was pushed.

## Verdict

**READY FOR INTERNAL TESTING.**

The local Android app and the backend build and pass their tests. The release APK and
AAB build, and external signing was verified with a temporary key. The app is not ready
for closed testing or production because the Android login and onboarding flow is
missing, sync covers documents only, backend account and automation flows are not wired
to the UI, and no full device acceptance run or live deployment was done.

## Product status

### Implemented

- Android import for PDF, PNG and JPEG with private storage, duplicate rejection, OCR,
  local text extraction, evidence backed metadata extraction and review.
- Local full text search with FTS5, timeline aggregation with reminders and
  notifications, knowledge graph with relationships and audited merge, local grounded
  assistant with citations and conversation history.
- Local automation screen and scheduling, encrypted token store, network client and
  document sync engine.
- Backend accounts with Argon2id passwords, rotating refresh tokens, session
  revocation, password reset with a local outbox, audit events, rate limits and quotas.
- Backend document metadata, upload and download with AES-256-GCM part encryption,
  ClamAV scan requirement, entity, event and relationship APIs, sync push and pull for
  four entity types, automation rules, reminders and notifications, export and deletion.
- Production checks added in this pass: health probes, graceful shutdown, pool
  timeouts, rolling structured logs, non root container with health check, production
  compose and environment template, Android release signing inputs, icons and strict
  network security config, CI and manual release workflow.

### Partially implemented

- Android sync records and applies documents only. Entities, events and relationships
  sync only on the backend and wire models.
- Backend automation API is not called by Android. There are no automation endpoints
  in `KeepsakeApi`.
- Row level security policies exist on four tables with an embedded PostgreSQL test,
  but the server runs as the table owner and does not set the session account.
- Least privilege database role SQL exists but the server is not switched to it.
- Password reset writes to a local outbox. Real email delivery is missing.
- Backup scripts, restore scripts and timer templates exist. The timer is not
  installed and no live restore was run.
- Observability has basic logs and Actuator meters. No exporter, dashboard, tracing
  backend or live alert rules exist.
- Release signing and AAB/APK builds exist. The release API URL is a placeholder and
  no real signing key or Play Console account exists.

### Missing

- Android login, registration, onboarding, privacy preference and session management
  screens.
- Email verification, MFA, account recovery, OIDC provider and real email delivery.
- End to end encryption, per account or per document keys, key recovery, encrypted Room
  database, remote wipe and biometric lock.
- S3 or MinIO storage provider, historical version download UI, merged conflict editor
  and full corpus sync on Android.
- Backend load test, failure injection suite, live deployment and full device acceptance
  run.
- Play listing assets, public privacy policy, Data safety submission and closed testing
  setup.

### Known defects and risks

- The release base URL is `https://api.keepsake.example/`.
- `GET /api/v1/health` reports a hard coded version `0.1.0`.
- AGP 8.7.3 with compile SDK 37 needs AAR metadata task exclusions.
- Android upgrades from schemas before version 13 still fail validation.
- Room exported schema JSON is git ignored.
- No audit protection exists against a database administrator disabling the trigger.

## Architecture

- **Android:** Kotlin, Jetpack Compose with Material 3, Navigation Compose, Hilt, Room
  with bundled SQLite FTS5, WorkManager, Retrofit and OkHttp. Local first feature
  modules keep domain logic independent of Android. Recovery work runs at startup and
  through WorkManager.
- **Spring Boot:** Kotlin modular monolith with common, domain, security, persistence,
  api and app modules. Spring Boot 3.4.1 on Java 17 bytecode. Controllers validate
  transport data, domain services own authorization and transactions, and persistence
  uses JPA and JDBC.
- **Database:** PostgreSQL 16 with Flyway migrations V1 to V14, UUID keys, check
  constraints, indexes, partial unique indexes, soft delete tombstones, change feed,
  audit tables, automation tables and prepared row level security policies.
- **Storage:** Filesystem provider with account scoped keys, resumable multipart
  upload, per part checksums, size and SHA-256 verification, immutable versions, quota
  reservations, AES-256-GCM part encryption, key ring rotation and expiring download
  tickets with one byte range.
- **Events and automation:** Database backed automation events, rules, executions,
  reminders, notifications, suggestions and audit. Scheduled jobs process work with
  retry and deduplication. Android local reminders use WorkManager.
- **Synchronization:** Transactional Room outbox with coalescing, ordered change feed,
  HMAC signed account scoped cursors, idempotent push, optimistic concurrency,
  tombstones and dependency retries. Apply handlers on Android cover documents only.
- **AI:** Deterministic local retrieval and grounded answers with evidence and citation
  validation. Hashing embeddings are local. Remote provider tests use fake providers
  only. No provider is connected in production.

## Reliability

- Offline local features work without a backend. Pending Room operations survive
  process death and retry through WorkManager with bounded retries.
- Server state and local cache stay distinct. Conflicts are detected by version and
  can be resolved by keeping local or server state; merged resolution UI is missing.
- Reminder delivery is recorded only after WorkManager accepts unique work. Exact
  timing is not guaranteed.
- Backend upload sessions resume, finalization retries, and duplicate sync operations
  are idempotent. Event processing suppresses duplicates by dedupe keys.
- Backup and restore scripts verify checksums. An embedded PostgreSQL test restored a
  dump, objects and rotated key ring. No live database restart, storage outage, worker
  crash or partial upload fault injection suite exists.
- Graceful shutdown drains requests for up to 20 seconds. Readiness fails on database
  loss. Retry policies and recovery limits are documented in architecture guides.
