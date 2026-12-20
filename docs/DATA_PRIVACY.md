# Data privacy

This document lists personal data categories, where they live and which controls exist.
It is an engineering description, not legal advice or a compliance claim.

## 1. Data inventory and classification

| Data | Class | Where it lives |
|---|---|---|
| Identity and account records | Confidential | Local Room database, backend PostgreSQL |
| Uploaded documents and page images | Highly sensitive | App private storage, encrypted object storage |
| OCR text, extracted fields, evidence | Highly sensitive | Local Room database, backend metadata |
| Entities, relationships, timeline events | Highly sensitive | Local Room database, backend metadata |
| Conversations and messages | Highly sensitive | Local Room database |
| Automation rules, reminders, notifications | Confidential | Local Room database, backend scheduled rows |
| Email and password hash | Confidential | Backend PostgreSQL |
| Tokens and session metadata | Secret | Android Keystore protected preferences, backend hashed rows |
| Security audit events | Confidential | Backend append only audit table |
| Diagnostics and logs | Internal | Process logs, without document text or tokens |

## 2. Processing location

- Document import, OCR, extraction and the default assistant run on the device.
- The backend stores metadata, encrypted document parts, sessions, sync state and audit
  events when the user enables server sync.
- Remote AI processing is off by default and is used only after explicit user opt in. The
  data sent then is limited by the provider policy and the remote toggle.
- No third party analytics, advertising or crash reporting SDK is included.
- The app sends no telemetry. Backend logs contain identifiers, routes, status codes and
  correlation ids, not document content.

## 3. User controls

- Data export: `GET /api/v1/account/export` returns a bounded JSON metadata export for the
  authenticated account. The endpoint is audited and sets `Cache-Control: no-store`.
- Audit log export: `GET /api/v1/account/audit` returns the caller's audit events with
  `Cache-Control: no-store`.
- Account deletion: `DELETE /api/v1/account` deletes owned object files and account data.
- Session management: list sessions, revoke one session or revoke all sessions.
- AI preference: remote processing toggle and provider disclosure. Local assistant works
  without remote processing.
- Document deletion: soft delete on the server marks a document deleted and removes it from
  active reads. Local delete removes the document row and stored file on the device
  subject to the existing local lifecycle.
- Automatic document retention rules and conversation retention settings are not yet
  implemented as user preferences.

## 4. Consent and disclosure

- Remote AI use requires the user to enable it and accept the shown provider disclosure.
- The disclosure states which provider receives content and that content leaves the
  device. It makes no claim about provider retention or training beyond what is configured
  and documented.
- Permissions are limited to internet and network state. File access goes through the
  system picker, so the app gets only the file the user chooses.

## 5. Data minimization

- The export contains account metadata, document metadata, extracted fields, entities,
  relationships, events, automation rules and reminders. It excludes binary document
  content, conversations, password hashes, tokens and encryption keys.
- Logs must not include document text, personal identifiers beyond opaque ids, tokens,
  passwords or keys.
- Prompts to a remote provider are minimized by the request builder and exclude
  configured sensitive categories. Prompt content is not logged.

## 6. Open items

- No documented retention preference UI for conversations or documents.
- No export of original document binaries or conversations yet.
- Local Room database is not separately encrypted.
- The audit log retains account references after account deletion.
- Legal review of notices, consent text and retention periods is outside this milestone.
