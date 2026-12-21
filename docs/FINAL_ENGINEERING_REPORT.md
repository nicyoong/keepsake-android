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

## Security

- **Authentication:** Argon2id password hashes, short lived HS256 access tokens with
  key id rotation, hashed rotating refresh tokens, server side session records and
  logout and session revocation. Shared PostgreSQL rate limits cover auth abuse.
- **Authorization:** Service layer ownership checks scope every account read. A foreign
  id returns not found or forbidden without confirming existence. Upload and download
  tickets are account scoped and audited.
- **Encryption:** TLS is a deployment control. Uploaded object parts use AES-256-GCM
  with session and part bound associated data and a rotating key ring. Android tokens
  use an Android Keystore key. Room metadata, audit rows and exports are not encrypted
  by the application.
- **Key management:** JWT, sync cursor and storage keys support key ids and previous
  key lists. No automated key rotation timer, key recovery or hardware key store exists
  on the server.
- **Privacy:** Local first processing, privacy preferences in the assistant, hidden
  notification details by default, account export and deletion, bounded audit
  retention and no analytics SDK. No end to end encryption exists.
- **Known limits:** Login UI, MFA, email verification and OIDC are missing. RLS is not
  active at runtime. No database administrator protection for audit triggers, no root
  or compromised device protection, no biometric lock and no remote wipe. CVE scanners
  were tested with fake tools only. No formal security audit exists.

## Performance

- **Environment:** Windows development host, Temurin 17, no Docker, no device or
  emulator, no production-like server. Not a production capacity test.
- **Throughput:** Not measured. No backend load test exists.
- **Latency:** No API p50, p95 or p99 was measured. Existing host-only figures are about
  6 ms average search query and about 17 ms average assistant pipeline on synthetic
  data. They are not server guarantees.
- **Resource consumption:** Not measured for backend CPU, memory, database or disk.
  Compose limits are configured at 2 CPU and 2 GB for PostgreSQL, and 2 CPU and 1 GB
  for the backend, without evidence that these values are sufficient.
- **Bottlenecks:** Large PDF local analysis, related document graph reads and FTS index
  maintenance are known local costs. No server bottleneck was measured. Do not tune
  without a load test.

## Deployment

- **Docker:** Multi stage backend image, Java 21 JRE runtime, non root user uid 10001,
  curl based readiness health check. The image was not built because Docker is absent.
- **CI/CD:** `security.yml` runs backend build and scanners, Android all module tests,
  lint, debug and release builds. `release.yml` is manual, uses protected signing
  secrets and stores APK, AAB, jar and SHA-256 checksums. No deploy job exists.
- **Environment:** Production compose binds the backend to localhost, keeps PostgreSQL
  private, persists database and object volumes, sets resource limits and loads secrets
  from a host file example with empty secret values. Runtime not executed.
- **Monitoring:** Public liveness and database readiness checks, Actuator meters behind
  auth, rolling console and JSON logs with correlation id. No exporter, dashboard or
  tracing backend exists.
- **Alerting:** Severity levels and alert conditions are documented in
  `docs/ALERTING.md`; no live alert rules or on call rota exist.
- **Runbooks:** Deployment, operations, incident response, backup, restore and disaster
  recovery guides exist. Restore drills and timer installation are still required.

## Release

- **Android version:** default `0.1.0`, version code `1`. Inputs are overridable by
  Gradle properties and the release workflow.
- **Build status:** debug, unsigned release APK and AAB build. All Android unit tests
  and lint pass with AAR metadata exclusions.
- **Artifacts:** `android/app/build/outputs/apk/release/app-release-unsigned.apk` and
  `android/app/build/outputs/bundle/release/app-release.aab`.
- **Signing status:** external keystore support works. A temporary test key produced a
  valid V2 signed APK and was removed. No real release key exists here.
- **Backend status:** jar builds and tests pass. No image was built or deployed and no
  production server exists.
- **Play Store readiness:** not ready. No listing, screenshots, privacy policy URL,
  Data safety form, Play Console setup or real API URL exists.

## Testing

- **Android:** all module `testDebugUnitTest` passed with 545 result files, 1,571 tests,
  0 failures. `:app:lintDebug` passed. Debug APK, unsigned release APK and AAB built.
  The earlier instrumentation tests cover token encryption and disabled backup only
  and were not rerun in this pass.
- **Backend:** `./gradlew build` passed with 145 result files, 509 tests, 0 failures,
  3 skipped. Embedded PostgreSQL tests cover real migrations, auth, storage, sync,
  automation, RLS isolation and backup restore. Testcontainers skips without Docker.
- **Integration:** backend controllers, DTOs, services and embedded database flows have
  tests. Android network client tests cover DTO mapping and error paths. Full Android
  to backend login, onboarding and multi-entity sync are not implemented or tested.
- **End to end:** no full product acceptance run was done in this pass. No device or
  emulator was connected. Earlier emulator checks are recorded in `PROJECT_STATUS.md`
  and do not cover the missing login, full sync or acceptance journey.
- **Security:** RLS isolation test, secret scan, secret scan test, secret hygiene and
  static config checks passed. CVE and container scanners use fake scanners in tests.
  No real CVE scan, dependency lockfile check or container build ran.
- **Load:** no backend load test exists. Only host build timings and earlier synthetic
  Android benchmarks exist. See `docs/PERFORMANCE_BASELINE.md`.

## Git

Branch `prompt-20-production-readiness`, base `05b83d56`, nothing pushed.

- Every implementation commit includes its test, check script test or build check.
- Two commits exceed 99 changed lines and history was not rewritten: `64cc76a1` has
  105 lines and `37a259a3` has 108 lines. All other commits are below 100.
- Docs only commits were validated with `git diff --check`.
- No em dash or en dash appears in added source, comments or commit metadata.
- The commits below are through `1eb9098f`. The final report edits follow as docs only.

| Commit | Lines | Title and description |
|---|---|---|
| `b8d57fb4` | 63 | Record the Prompt 20 integration gap report. List verified gaps and the limits of what can be checked. |
| `64cc76a1` | 105 | Add liveness and database readiness health endpoints. Check the database and hide failure detail. |
| `b3e17767` | 51 | Add graceful shutdown and bounded database pool settings. Configure drain, probe flags and timeouts. |
| `230fc49c` | 48 | Add service and trace fields with log rotation. Extend logs and add a rolling policy. |
| `a446f702` | 15 | Add a container health check for readiness. Install curl and add a readiness check. |
| `37a259a3` | 108 | Add a production compose file with checks. Keep PostgreSQL private and persist data. |
| `77b4e59e` | 55 | Add a production environment template and check. List required values with empty secrets. |
| `5ef0bff1` | 76 | Read release signing from the environment and fix R8 and lint. Support external values and optional classes. |
| `89cb298c` | 28 | Extend CI with release, lint and production config checks. Run all tests and checks. |
| `77c732f1` | 15 | Treat empty release signing values as unsigned. Keep builds working without CI secrets. |
| `eb92cc44` | 74 | Add a manual release workflow with artifacts and checksums. Build, test and store versioned artifacts. |
| `b4ddc873` | 47 | Add a launcher icon and a strict release network config. Add icons and block release cleartext. |
| `07dc2f50` | 83 | Document the single host production deployment. Describe build, secrets, health and rollback. |
| `af1c0267` | 62 | Document CI and release workflow behavior. List real checks, signing secrets and missing gates. |
| `a04a8cfe` | 65 | Document versioning, release approval and rollback. Define versions, checks and rollback limits. |
| `43b1c06a` | 58 | Document monitoring signals and privacy limits. Describe health, logs, metrics and missing tracing. |
| `3e169ba8` | 47 | Document alert severity and required alerts. Define thresholds without claiming rules exist. |
| `6d4e7cf1` | 85 | Add operations runbooks for common failures. Cover health, database, storage, backup and abuse. |
| `b4c033a3` | 64 | Record measured performance baselines and missing load tests. Separate build timings from API measurements. |
| `deeab2f9` | 48 | Document API compatibility and version rules. State additive rules, breaking options and base URL limits. |
| `b24a94ca` | 53 | Document disaster recovery steps and limits. Cover backup scope, key loss and restore drills. |
| `4d2601b9` | 66 | Document Android release build, signing and hardening. List inputs, commands, permissions and limits. |
| `152d3c1f` | 73 | Add the Google Play release preparation checklist. List assets, data safety inputs and blockers. |
| `575d8359` | 42 | Update README product, status and stack sections. Replace stale notes with real capabilities and limits. |
| `06e7a719` | 35 | Update README prerequisites, environment and Android startup. Document real setup values and offline use. |
| `13a6826e` | 59 | Update README backend, database and test instructions. Document startup, health, migrations and checks. |
| `b50aefa8` | 54 | Update README release, deployment and documentation sections. Document artifacts, deployment and docs. |
| `a7368510` | 6 | Merge the shutdown timeout into the Spring config block. Fix the duplicate YAML key found by the build. |
| `a604f5ce` | 3 | Correct the unsigned release APK file name. Document actual signed and unsigned outputs. |
| `68f443d4` | 38 | Record the Prompt 20 production readiness pass. Add observed checks, artifacts and blockers. |
| `494c33be` | 28 | Update security status after the production readiness pass. Record new controls and open limits. |
| `9da869c6` | 74 | Add the final report product status section. State capabilities, gaps, defects and initial verdict. |
| `610d2b66` | 43 | Add final report architecture and reliability sections. Describe final architecture and recovery limits. |
| `1eb9098f` | 71 | Add final report security, performance, deployment and release sections. Separate measured results from gaps. |

## Final verdict justification

Choose **READY FOR INTERNAL TESTING** for these verified reasons:

- Local Android features build, pass all unit tests and pass lint.
- Backend builds and passes all tests, including embedded PostgreSQL integration tests.
- Unsigned release APK and AAB build. A temporary key proved the signing path.
- Static deployment, environment, logging and hardening checks pass.

The project is not ready for closed testing because these risks are still open:

- No Android login, registration or onboarding flow, so account creation, sync setup
  and privacy preferences cannot be completed in the app.
- Android sync covers documents only and backend automation is not connected to the app.
- RLS and the least privilege database role are not active at runtime.
- No real email, MFA, OIDC or account recovery exists.
- No device acceptance run, live deployment, real scanner run or load test was done.
- Release API URL is a placeholder and Play Store assets and policies are missing.

Do not claim production readiness from compilation or tests alone.
