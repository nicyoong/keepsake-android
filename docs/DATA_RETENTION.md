# Data retention

This document states how long classes of data live and what deletion means.

## 1. Server data

| Data | Retention |
|---|---|
| Accounts and profile | Until account deletion |
| Document metadata, versions, fields, evidence, entities, relationships, events | Until document or account deletion |
| Conversations and messages | Until conversation or account deletion |
| Automation rules, runs and reminders | Until rule or account deletion |
| Sync records and idempotency keys | Until account deletion |
| Auth sessions | Until revoked, expired or account deletion |
| Refresh tokens | 30 days or until revoked or account deletion |
| Security audit events | Kept after account deletion, then purged after 365 days by default |
| Encrypted object files | Until document or account deletion |

Server data uses explicit deletion. There is no scheduled purge job for inactive accounts
and no automatic expiry of documents or conversations.

## 2. Android data

- Local rows live until the user deletes the item, logs out where the flow clears local
  data, or uninstalls the app.
- No automatic local document or conversation expiry is implemented.
- The encrypted token record is removed on logout and on undecryptable ciphertext.
- Temporary import files are removed after processing.

## 3. Logical and physical deletion

### Documents on the server

`DELETE /api/v1/documents/{id}` is a logical soft delete. It sets the deleted marker and
records an audit event. Active reads and listings exclude the document. The stored binary
and metadata rows are not physically erased by a document soft delete. They are removed by
account deletion.

### Conversations, automation and reminders

Deletes remove the owned records in the database. Derived data is deleted in the same
transaction where relationships exist.

### Account deletion

`DELETE /api/v1/account` is a physical deletion of application data:

1. Collect the account's object keys from document versions.
2. Delete each owned object file. If any file delete fails, abort with 503
   `DELETION_INCOMPLETE` before deleting any metadata.
3. Delete relationships, events, documents, extracted data and other owned rows.
4. Delete the user row. Auth sessions, refresh tokens, sync rows, automation rows and
   notifications cascade.
5. Audit events remain.

### What is not deleted

- Security audit events keep the account reference for accountability.
- Server logs and request logs age out by deployment policy only.
- Backups and replicas are not deleted by the API. A backup restore brings back data that
  existed at backup time. Backup retention and expiry are deployment procedures.
- Offline copies on other devices are not erased remotely.
- Sync cannot recreate deleted server data unless a client still holds it and pushes it as
  a new write. A deletion tombstone beyond the soft delete marker is not implemented.

## 4. Search and vector indexes

- There is no separate server search index or vector index. Text search runs on local Room
  rows, so deleting the row removes it from search.
- If a server search index is added later, it must implement the same deletion lifecycle.

## 5. Backup expiry

`scripts/backup.sh` keeps the newest copies and prunes older backups by a retention count.
A daily systemd service and timer config exist in `deploy/`. The timer is not installed or
run here, so no live backup schedule exists. The procedure and its limits are in
`docs/BACKUP_AND_RECOVERY.md`.
