# Security audit logging

## 1. Storage

- Table: `security_audit_events`, created by Flyway migration V10.
- Columns: event id (UUID), account id (nullable), actor id (nullable), action, resource
  type, resource id, outcome, correlation id, source address, user agent, detail, created
  timestamp.
- A PostgreSQL trigger raises an error on every UPDATE and DELETE. Audit rows are append
  only through the application database role.
- `AuditRetentionJob` runs daily at 03:15 and calls `purge_security_audit_events` for rows
  older than `KEEPSAKE_AUDIT_RETENTION_DAYS` (default 365 days). The function keeps rows
  younger than 30 days and rejects recent cutoffs. Normal DELETE still fails.
- The repository exposes only append and query operations for owned reads.
  `GET /api/v1/account/audit` exports the caller's events with `Cache-Control: no-store`.
  There is no API to edit audit events.
- Table indexes support account and time queries.

## 2. Recorded events

| Area | Action name | Outcome |
|---|---|---|
| Registration | `AUTH_REGISTERED` | SUCCESS |
| Failed login | `AUTH_LOGIN_FAILED` | FAILURE |
| Login | `AUTH_LOGIN_SUCCEEDED` | SUCCESS |
| Token refresh | `AUTH_REFRESHED` | SUCCESS |
| Refresh token reuse or invalid token | `AUTH_REFRESH_REJECTED` | DENIED |
| Logout | `AUTH_LOGOUT` | SUCCESS |
| Password reset request | `AUTH_PASSWORD_RESET_REQUESTED` | SUCCESS |
| Password reset | `AUTH_PASSWORD_RESET` | SUCCESS |
| Revoke one session | `SESSION_REVOKED` | SUCCESS |
| Revoke all sessions | `SESSIONS_REVOKED` | SUCCESS |
| Session list | `SESSIONS_LISTED` | SUCCESS |
| Document read | `DOCUMENT_ACCESSED` | SUCCESS |
| Document soft delete | `DOCUMENT_DELETED` | SUCCESS |
| Upload start | `UPLOAD_STARTED` | SUCCESS |
| Upload complete | `UPLOAD_COMPLETED` | SUCCESS |
| Download creation | `DOWNLOAD_CREATED` | SUCCESS |
| Document download | `DOCUMENT_DOWNLOADED` | SUCCESS |
| Data export | `DATA_EXPORTED` | SUCCESS |
| Audit export | `AUDIT_EXPORTED` | SUCCESS |
| Account deletion | `ACCOUNT_DELETED` | SUCCESS |

- Failed authentication records the supplied account reference when it is known and
  avoids storing the submitted email in free detail text where not needed.
- Authentication events record device id, device name and client version where provided.
- Document read and delete events include the document id, not the title, content or
  extracted text.

## 3. Not recorded in audit

Audit rows never contain passwords, access tokens, refresh tokens, encryption keys,
document content, OCR text or extracted field values. The detail field is used only for
structured non sensitive context such as a rejection reason code.

## 4. Correlation and actor

- Each request has a correlation id in the MDC set by the request filter. Audit rows use it
  as the correlation id. A generated id is used when no request correlation exists, for
  example during a scheduled task.
- The actor is the authenticated account id. For anonymous login failures the actor may be
  empty while the account reference is filled when known.

## 5. Separation from diagnostics

Security audit events are stored in their own table with their own repository. Ordinary
application logs are separate and follow the project logging rules: no secrets, no
document text and no full request bodies.

## 6. Gaps

- There is no alerting or log shipping. Audit rows older than the retention period are
  purged by the scheduled job.
- Storage upload and download, session listing and audit export are audited. Key
  rotation, permission changes and some security setting changes are still not audited.
- Audit rows stay after account deletion until the retention job removes them. A legal
  retention policy is a deployment decision.
- The append only trigger stops UPDATE and DELETE, but a table owner or superuser can
  disable triggers. Use a least privilege application role in production.
