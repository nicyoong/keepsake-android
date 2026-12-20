# Prompt 20 integration gap report

This report records the verified gaps found before Prompt 20 changes.
It is based on code and configuration inspection, not on a full device run.

## Verified integration gaps

1. Android has no login, registration, onboarding or privacy preference screen.
   `core/network` has auth DTOs, an encrypted token store and an auth interceptor, but
   no feature or ViewModel calls login, register or refresh. The backend auth routes
   cannot be reached from the app UI.
2. Android sync records and applies documents only. Entities, events and relationships
   exist on the backend and in wire models, but the Android recorder and pull handlers
   do not cover them.
3. Android automation is local. The backend automation API exists, but `KeepsakeApi`
   has no automation endpoints and the Android app does not call them.
4. Health has one public route, `GET /api/v1/health`, that returns a static body without
   checking the database. There is no separate liveness or readiness route.
5. Release signing is not configured. `signingConfig = null`, the release base URL is a
   placeholder, and no release build or signed artifact was verified.
6. CI runs backend build and tests, Android debug build and `:app:testDebugUnitTest`
   only. It does not run Android lint, all Android module unit tests, instrumentation
   tests, release build checks or formatting and static analysis checks.
7. Deployment covers local development only. The compose file publishes PostgreSQL and
   the backend on host ports, has no backend health check, no storage volume, no resource
   limits and no production environment template.
8. Observability is partial. Logback writes console and JSON file logs with a correlation
   id. It has no service name, trace id or explicit outcome field, and no log rotation was
   verified. No Prometheus registry or tracing backend is configured.
9. Security follow-ups remain open: the server connects as the table owner so row level
   security is bypassed, the least privilege role is not used, real email delivery, MFA
   and email verification are missing, and local database metadata is not encrypted.
10. Operational docs required for release are missing: production deployment, release
    process, CI/CD, monitoring, alerting, operations runbook, performance baseline,
    disaster recovery, API compatibility, Android release and Play Store checklist.
11. README and PROJECT_STATUS contain stale statements, including that no business
    features exist and that the Android token store is in memory.
12. Play Store preparation is incomplete. There is no launcher icon resource, no store
    listing text, no privacy policy file, no data safety worksheet and no verified
    release bundle.
13. No backend load test, throughput baseline, failure injection suite or full
    acceptance run exists in the repository. Existing Android host benchmarks are not
    backend capacity results.
14. Room schema export is ignored by Git, so migration JSON is not committed for review.

## What can be fixed and verified in this workspace

- Add separate liveness and readiness endpoints with a database check and tests.
- Add graceful shutdown and bounded request and database timeout settings with tests.
- Strengthen logging fields and add an operations prefix check.
- Add release signing support from external environment values without a keystore.
- Extend CI with Android lint and all unit test tasks, plus release build checks.
- Add production deployment templates, checks and monitoring and alerting docs.
- Update README and status docs and add short release and operations guides.

## What cannot be verified here

- No physical Android device, signing key, Play Console account or live deployment.
- No live email, OIDC, scanner or AI provider service.
- No Docker daemon, so container build and compose runtime are text checked only.
- No load test against a production-like host is claimed.
- Full login, onboarding, multi-entity sync and backend automation integration from
  Android UI stay open and must be implemented in follow-up work.
