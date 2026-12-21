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
