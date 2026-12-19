# Data export and deletion

## 1. Account metadata export

- Route: `GET /api/v1/account/export`, authenticated as the account owner.
- Format: JSON object with `format` value `keepsake-export-v1`, a generated timestamp,
  account metadata and arrays of owned records.
- Included: account id and email, documents and versions, extracted fields, entities,
  relationships, timeline events, automation rules and reminders, and counts for items
  that are not exported.
- Excluded: binary document content, OCR page text, conversations, messages, password
  hashes, refresh tokens, sessions and encryption keys.
- Limits: at most 100 pages of 100 rows. If the export exceeds the bound, the endpoint
  returns 503 with code `EXPORT_TOO_LARGE` instead of exhausting server memory.
- The export is synchronous. Every call requires a fresh authenticated request. There is
  no download URL, no public link and no stored export file.
- Response headers set `Cache-Control: no-store`.
- An audit event `DATA_EXPORTED` is written with the actor, account and outcome.
- The Android app has no export download UI yet.

## 2. Export security properties

- Authorization uses the token subject. No account id parameter is accepted.
- The response is protected in transit by TLS in production.
- The archive is not encrypted by the application. It relies on TLS and the client device.
  Encrypted export archives with a user passphrase are not implemented.
- Integrity of the export is provided by TLS and JSON structure. There is no detached
  signature and no attachment manifest yet.

## 3. Account deletion

- Route: `DELETE /api/v1/account`, authenticated as the account owner.
- Steps:
  1. Load owned object keys from document version rows.
  2. Delete each owned object file from the storage provider.
  3. If any object delete fails, return 503 `DELETION_INCOMPLETE` and change nothing else.
     The caller can retry.
  4. Delete owned relationships, events, documents, extracted data and other rows in a
     transaction.
  5. Delete the user row. Dependent auth, sync, storage session, automation and
     notification rows cascade.
- After deletion the old access token fails in the session guard because the session and
  user are gone. Refresh tokens are gone with the cascade.
- Audit events remain and keep the deleted account reference.
- The operation is audited as `ACCOUNT_DELETED`.
- The Android app has no account deletion UI yet.

## 4. Deletion semantics and limits

- Account deletion is physical for application rows and owned object files in the live
  database and live storage root.
- It is not a secure erase. Filesystem blocks, database free pages, write ahead logs,
  replicas, snapshots and backups may retain old bytes. No crypto shredding is implemented
  because there is one global storage key ring, not a per account key.
- Backups, replicas, read replicas and object storage versioning are deployment concerns.
  The API does not reach them.
- Deleted documents (soft delete) still keep their rows and object files until account
  deletion. A dedicated hard delete for one document is not implemented.

## 5. Tests

Integration tests cover export authorization and content, export size bound, deletion with
object cleanup, deletion failure abort, cascade cleanup, audit records and rejection of
the old token after deletion. Tests use synthetic accounts and documents only.
