# Sync protocol

This document describes the synchronization protocol implemented in Prompt 14. The
protocol is account scoped, versioned and idempotent. It transfers metadata only. Binary
document upload and download are out of scope.

## Identity

Every synchronized row has a stable UUID `syncId`. Legacy Room rows receive a UUID in
migration 12 to 13. A row created after that migration receives a UUID on its first
outbox insert. The UUID never changes, so a resource created offline keeps its identity
after upload. The local Room primary key stays separate and may be a ULID.

Server identity is the client supplied UUID. A resource id that already exists under
another account is rejected, never reused.

## Operation envelope

A push operation contains:

| Field | Meaning |
|---|---|
| `operationId` | Globally unique idempotency key, generated on the device |
| `resourceType` | `DOCUMENT`, `ENTITY`, `EVENT` or `RELATIONSHIP` |
| `resourceId` | Stable UUID |
| `operationType` | `UPSERT` or `DELETE` |
| `baseVersion` | Server version the edit was based on, zero for a create |
| `payloadVersion` | Payload schema version, currently 1 |
| `payload` | Flat map of string keys to nullable string values |

The payload never contains file bytes. Document payload fields are `title`,
`originalFilename`, `mimeType`, `fileSize`, `documentType`, `creationDate`,
`lastModifiedAt`, `processingStatus` and `tags`. Event payloads keep `eventDate` as an
ISO date when `allDay` is true.

## Push

`POST /api/v1/sync/push`

```json
{
  "deviceId": "uuid",
  "protocolVersion": 1,
  "operations": [
    {
      "operationId": "uuid",
      "resourceType": "DOCUMENT",
      "resourceId": "uuid",
      "operationType": "UPSERT",
      "baseVersion": 0,
      "payloadVersion": 1,
      "payload": { "title": "Lease" }
    }
  ]
}
```

Limits: at most 100 operations and 200000 payload bytes per batch, at most 512
characters per key or value, at most 64 keys per payload.

Every operation runs in its own server transaction. The resource write, the change log
row and the idempotency row commit together. One invalid or failed operation does not
fail independent neighbours. Operations with a relationship dependency that is not yet
available return a retryable outcome and can be resent later.

Outcome statuses:

- `ACCEPTED`
- `ALREADY_APPLIED`
- `CONFLICT`
- `VALIDATION_REJECTED`
- `UNAUTHORIZED`
- `RETRYABLE_FAILURE`

An `ACCEPTED` outcome carries the new `resourceVersion`. A `CONFLICT` outcome carries
both payloads, both versions, the changed field names and a deletion flag.

## Pull

`GET /api/v1/sync/pull?cursor=...&limit=50`

The response contains `changes`, `nextCursor`, `hasMore` and `latestSequence`. Each
change contains a global `sequence`, resource identity, version, change type, timestamp,
deletion flag and the full payload. Changes are ordered by a PostgreSQL `BIGSERIAL`
sequence, not by `updated_at`, so equal timestamps and clock skew cannot hide a change.

The client applies every change in one page and advances the cursor in the same Room
transaction. A failed transaction leaves the old cursor intact. Pull repeats while
`hasMore` is true, up to a bounded number of pages per run. Initial synchronization is
the same call with an empty cursor.

## Cursor

The cursor is opaque to clients. It encodes the last applied sequence and an account
fingerprint, signed with HMAC-SHA256. Base64url encoding keeps it URL safe. The server
rejects a forged cursor, a cursor from another account and a cursor ahead of the feed.
Cursor length is bounded at 512 characters.

## Versioning and conflicts

A create starts at server version 1. Each accepted update compares the client
`baseVersion` with the current server version. A match increments the version and writes
one change row. A mismatch returns `CONFLICT` and keeps the server row unchanged. Blind
last write wins is never used.

Conflict details are in `docs/SYNC_CONFLICTS.md`.

## Deletion

Delete is a soft delete. The row keeps its id, owner, deletion timestamp and a new
version, and the change feed sends `deleted: true`. A stale update against a deleted row
is a conflict, so a tombstone cannot be resurrected by a delayed client. Tombstones are
never garbage collected without device acknowledgement. The current milestone has no
collector.

## Idempotency

Processed operations are stored by `(accountId, operationId)` with a unique primary key.
A repeated delivery returns the original outcome. Replay under a different account is a
different key and cannot touch the first account's rows. The server ignores any
client-supplied owner.

## Android outbox

Room table `sync_operations` is the transactional outbox. A document create, edit or
delete writes the row and the outbox operation in the same Room transaction. Columns
include the operation id, resource identity, operation type, payload, payload version,
base version, local sequence, device id, attempt count, last attempt, state and error
category.

Coalescing rules:

- create followed by update: one create with the merged payload
- repeated updates: one update with the merged payload
- update followed by delete: one delete using the original base version
- create followed by delete before any upload: both removed
- identical updates: one operation

The base server version is preserved when an update is coalesced. A failed put back into
the queue keeps its attempt count and error category.

## WorkManager

`SyncScheduler` registers one unique one time job and one unique periodic job with a
connected network constraint and exponential backoff. Manual sync uses
`ExistingWorkPolicy.KEEP`, so repeated taps do not create duplicate work. Authentication
failure ends the job as a failure instead of retrying forever. Transient and offline
failures retry. The worker reads and writes all state through the engine and Room, so
process death after a committed page recovers from the last cursor.

## Security

- Every query is scoped by the authenticated account.
- Device ids must belong to the account. A device id is never a credential.
- Cursors and idempotency keys are account scoped.
- Cross-account relationship endpoints are rejected.
- Conflict payloads only contain rows owned by the caller.
- Payloads are validated before any write.

## Known limitations

- Password login UI is not part of the app yet. The current token store is in memory, so
  sync is usable only in a process where authentication already happened.
- Android capture and pull are implemented for documents. Entities, events and
  relationships are implemented on the backend and have DTOs, but the Android engine does
  not yet queue or apply them.
- Binary upload and download are intentionally absent.
- The cursor secret must be configured through `keepsake.sync.cursor-secret`.
- Tombstone retention and garbage collection are not implemented.
