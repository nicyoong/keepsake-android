# Keepsake server security model

This document describes the security foundation and the choices that
are deliberately deferred. The Android app still keeps document content on the device;
the server stores metadata only.

## 1. Identity model

The initial server is self contained. Accounts register with an email and a password,
and the server issues its own tokens:

- Access token: a signed JWT (HS256) with the account id in `sub`, the email, the
  issuer and a 15 minute expiry.
- Refresh token: an opaque random 256 bit value. Only its SHA-256 hash is stored.
  It expires after 30 days, rotates on use and is revoked on logout and deactivation.

This is not an OAuth 2.1 or OpenID Connect implementation and it does not pretend to be
one. The trade-offs:

- Simple to run and test with no external identity provider.
- One shared HMAC secret must be rotated and protected. It is not a public key and
  cannot be verified by a third party.
- The migration path is Spring Security's resource server: replace the decoder with an
  issuer URI and JWK set, keep the `sub` claim as the account id, and keep the same
  authorization checks. An OIDC provider can then own passwords, MFA and recovery.

## 2. Password handling

- Argon2id through `Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8()`.
- The password is never stored in plaintext, never returned and never logged.
- Policy: 12 to 128 characters with at least one letter and one digit. The policy is
  checked before hashing.
- Login returns one generic message for a wrong password, an unknown email and a
  deactivated account.
- No custom cryptography is implemented. Hashing, signing and random values come from
  Spring Security, Nimbus and the JDK.

## 3. Authorization and tenancy

Every protected resource is owned by one account. The account id comes from the signed
token subject through `Authentication.userId()`. A request field never supplies the
owner.

- Every repository read is scoped by owner: `findByIdAndOwnerId`,
  `findAllByOwnerIdAndDeletedAtIsNull`.
- Every service method takes the caller id and checks ownership before a write.
- A record of another account is a 404, so the caller learns nothing about it.
- A relationship checks both endpoints and the optional source document. A foreign or
  missing endpoint is a 403 with `RELATIONSHIP_ENDPOINT_NOT_OWNED`, so a foreign id is
  never echoed back.
- Deactivation revokes all of the account refresh tokens. A deactivated account cannot
  log in or refresh.

The tests prove the boundary:

- `DocumentServiceTest`, `EntityServiceTest`, `EventServiceTest` and
  `RelationshipServiceTest` show that another owner gets not found or forbidden.
- `EmbeddedPostgresApplicationTest` registers two accounts against a real PostgreSQL
  schema and checks that the second account cannot read the first document and cannot
  create a relationship with the first account endpoints.

## 4. Transport and browser policy

- Production assumes HTTPS. The backend sets
  `server.forward-headers-strategy=framework` so a load balancer can terminate TLS.
- CORS allows only the origins in `KEEPSAKE_ALLOWED_ORIGINS`. The default is empty in
  the production profile and two local origins in the local profile. Wildcards are not
  used.
- CSRF is disabled because the API is stateless and token authenticated, not cookie
  authenticated.
- Sessions are stateless. No server side HTTP session is created.

## 5. Abuse protection

- `AuthRateLimitFilter` limits register, login and refresh per client address to 10
  attempts per minute by default. Counters are stored in PostgreSQL, so all nodes share
  the same limit. It returns 429 `RATE_LIMITED` with `Retry-After`.
- `ApiQuotaFilter` limits each account to 300 API requests per minute by default with
  the same database counters. It returns 429 when the account exceeds its quota.
- A size filter limits declared JSON and form bodies to the configured maximum and
  returns 413. Upload routes keep their own part limits. DTO fields have explicit length
  limits.

## 6. Input and data safety

- Jakarta Validation on every request DTO; the service repeats the important rules so a
  non HTTP caller cannot bypass them.
- Spring Data JPA uses parameter binding. No SQL string is built from user input.
- Responses use dedicated DTOs. JPA entities, password hashes and normalized lookup
  keys are not serialized.
- Unknown JSON fields are rejected by Jackson's default configuration.
- The error handler logs only the exception class and the correlation id. It never
  returns internal exception text.

## 7. Logging and secrets

- Passwords, bearer tokens, refresh tokens and document content are never logged.
- The request correlation id is safe to log and to return.
- Secrets come from environment variables: `DATABASE_PASSWORD`,
  `KEEPSAKE_JWT_SECRET`, `KEEPSAKE_JWT_KEY_ID`, `KEEPSAKE_JWT_PREVIOUS_SECRETS`,
  `KEEPSAKE_SYNC_CURSOR_SECRET`, `KEEPSAKE_SYNC_CURSOR_KEY_ID`,
  `KEEPSAKE_SYNC_PREVIOUS_CURSOR_SECRETS`, `KEEPSAKE_STORAGE_ENCRYPTION_KEY`,
  `KEEPSAKE_STORAGE_ENCRYPTION_KEY_ID`, `KEEPSAKE_STORAGE_PREVIOUS_ENCRYPTION_KEYS`,
  `KEEPSAKE_SCANNER_HOST` and `KEEPSAKE_PASSWORD_RESET_OUTBOX`. The repository contains
  no real secret. The local profile placeholder is a development value.
- `.env` and log directories are ignored by Git.

## 8. Operational endpoints

- Public: `/api/v1/health`, `/actuator/health` and `/actuator/info`.
- Exposed: health, info and metrics only.
- OpenAPI and Swagger UI routes need a valid access token. The production profile
  disables both routes.
- A deployment should keep actuator and documentation routes behind the network
  perimeter.

## 9. Residual risks

1. The server stores metadata in plaintext. End to end encryption of synced objects is
   still a later milestone, as designed in `docs/08-sync.md`.
2. Access tokens use one active signing key. Key ids and a previous key list support
   rotation, but no third party verifies the HMAC tokens.
3. Rate limits and API quotas use shared PostgreSQL counters. They are not edge limits.
4. Password reset uses a local outbox notifier only. There is no real email delivery,
   MFA, email verification or account recovery yet.
5. A deactivated account keeps its rows until account deletion. Account export and
   physical deletion now exist and are audited.
6. Refresh token reuse detection revokes the whole auth session.
7. PostgreSQL row level security policies now exist for the four owned tables. They are
   not enforced yet because the server still connects as the table owner and does not
   set the `keepsake.account_id` setting. The least privilege runtime role is prepared
   but not switched on.
8. Android Room data is not encrypted with a separate database key.
9. Uploaded documents pass a ClamAV INSTREAM scan before publishing. There is no
   parser sandbox.
10. Backup and restore scripts, checksums, retention and systemd timer config exist. No
    live scheduled backup or deployment restore was run.
11. Secret, dependency CVE and container CVE scanner scripts exist with fake tests.
    CI runs the dependency CVE scan after installing osv-scanner. No lockfile exists and
    the workflow was not run on a runner yet.
12. Security audit events cover uploads, downloads, session listing and self service
    export. Some security setting changes are still not audited.

## 10. Synchronization boundaries

- Push, pull, status and device routes all resolve the account from the access token.
- A client supplied owner id is never trusted. Resource lookups include the owner id.
- A device id must belong to the account. It is an identifier, not a credential.
- Cursors and idempotency keys are account scoped. A forged or cross-account cursor is
  rejected.
- Relationship endpoints must belong to the same account before a row is written.
- Conflict responses contain only the caller's server row and the caller's payload.
- Push payloads are validated for type, size and shape before a write.
- Synchronization logs count requests, outcomes and latency. They do not log payloads or
  document content.
## 11. Assistant privacy and instruction injection

- Assistant processing is local and deterministic by default. Remote processing is
  off in `AiProcessingPolicy` until the user enables it and sees the disclosure.
- `PolicyGuard` filters excluded documents and sensitive categories before evidence
  reaches generation or a provider.
- Every repository and retrieval query uses the active account id. Account ids are
  checked before reads and writes.
- `GroundedAnswerValidator` rejects fabricated citations, wrong pages, mismatched
  document versions and claims without valid citations.
- `EvidenceBoundary` marks retrieved document text as untrusted data and separates it
  from instructions. Instruction injection phrases are detected and never executed.
- `ProviderGateway` enforces provider allowlist policy, budgets, rate limits,
  timeouts and retries. Provider responses are parsed as data and validated.
- Telemetry stores counts, latency and status values without document text or
  snippets.
- Database errors and unknown provider output fall back to a clear error or the
  deterministic local answer path.

Residual risks: local hashing embeddings are lexical and versioned, not a trained
semantic model. A configured remote provider receives selected snippets when the
user enables it, so transport security and provider retention remain deployment
responsibilities. No physical device run was done for this milestone.


## Automation boundary

- Every automation store and repository call carries the account id. Rules, events,
  reminders, notifications, suggestions, executions, and audits are filtered by account.
- Event payloads accept only small reference and code fields. Content keys are rejected
  and payload size is bounded. Document text never enters events or audit rows.
- Rule actions are a closed set. Rules cannot call the network, run code, or delete data.
- Notifications hide details by default and require the notification permission on
  Android. Notification bodies contain no document text.
- Assistant suggestions are proposals only. A rule is created only after explicit user
  approval, and uncertain or unconfirmed facts require review.

## Prompt 19 security architecture

This section lists the controls added and the documents that describe them.

- Access tokens carry an audience and a session id. A session guard checks the session
  and account state on every authenticated request.
- Refresh tokens rotate atomically. Reuse or an invalid refresh token revokes the whole
  session. Sessions store device context and can be listed, revoked singly or revoked
  all. See `docs/AUTHENTICATION.md`.
- Security audit events are stored append only with a database trigger, correlation id
  and outcome. See `docs/SECURITY_AUDIT.md`.
- Storage encryption uses key ids and a key ring configured from the environment, so key
  rotation keeps old objects readable. See `docs/ENCRYPTION_ARCHITECTURE.md` and
  `docs/KEY_MANAGEMENT.md`.
- Account metadata export and account deletion routes are authenticated and audited.
  Deletion removes owned object files before database rows. See
  `docs/DATA_EXPORT_AND_DELETION.md`.
- Android token storage uses an Android Keystore AES-256-GCM key, app backup and device
  transfer are disabled, and the main window uses FLAG_SECURE. See
  `docs/ANDROID_SECURITY.md`.
- Threat model, privacy, retention, AI privacy, API security and incident response are in
  `docs/THREAT_MODEL.md`, `docs/DATA_PRIVACY.md`, `docs/DATA_RETENTION.md`,
  `docs/AI_PRIVACY.md`, `docs/API_SECURITY.md`, `docs/INCIDENT_RESPONSE.md` and
  `docs/BACKUP_AND_RECOVERY.md`.
