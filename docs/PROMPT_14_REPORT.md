# Prompt 14 engineering report

## 1. Synchronization architecture

The server is the durable ordering point. Each accepted resource write, its change log
row and its idempotency row commit in one PostgreSQL transaction. The change log uses a
global `BIGSERIAL` sequence, so the feed never depends on timestamps. Cursors encode the
last sequence and an account fingerprint and are signed with HMAC-SHA256.

Android keeps the local database authoritative for the user. A mutation writes the local
row and one outbox operation in the same Room transaction. A WorkManager job drains the
outbox, then pulls pages. Each page and its cursor commit in one Room transaction, so an
interruption can only repeat a page, never skip one.

## 2. Outbox implementation

Room table `sync_operations` holds operation id, resource type and id, stable sync UUID,
operation type, payload, payload version, base server version, local sequence, device id,
attempt count, last attempt, state and error category. Local writes and the outbox insert
share a transaction. Coalescing merges create plus update, repeated updates, update plus
delete and removes a create that is deleted before upload. Base server versions survive
coalescing.

Document metadata is the only Android resource captured in this milestone. Events,
entities and relationships exist on the server and in the wire models, but their local
capture and apply handlers are not implemented.

## 3. Idempotency

`processed_operations` is keyed by account id and operation id. A repeated delivery
returns the stored outcome. Application and recording are in the same transaction, so a
rollback leaves no half processed operation. The account comes from the access token, so
a client cannot replay another account's key.

## 4. Push and pull contracts

`POST /api/v1/sync/push` accepts up to 100 operations and returns per operation outcomes:
accepted, already applied, conflict, validation rejected, unauthorized or retryable
failure. One failed independent operation does not fail the batch. Relationship
dependencies return a retryable outcome until the endpoint rows exist.

`GET /api/v1/sync/pull` returns a page ordered by sequence, a signed cursor, `hasMore`
and the latest sequence. An empty page is valid and still advances the cursor. A cursor
from another account or a cursor ahead of the feed is rejected.

`GET /api/v1/sync/status` returns the latest sequence and last successful device sync.
Device routes are `POST /api/v1/devices`, `GET /api/v1/devices` and
`DELETE /api/v1/devices/{deviceId}`.

## 5. Cursor semantics

- Initial sync uses an empty cursor.
- Incremental sync resumes from the stored opaque cursor.
- Pagination is stable because it follows a monotonic sequence.
- Concurrent writes during pagination appear in a later page.
- The client stores the cursor only after the whole page commits locally.
- A failed local page keeps the previous cursor.
- Cursor forgery and cross-account use fail signature or fingerprint checks.

## 6. Versioning

Every server resource has a version starting at 1. An update must send the version its
edit was based on. A match increments the version. A mismatch returns a conflict and
keeps the server row. Deletes increment the version and set a tombstone timestamp.

## 7. Conflict resolution

The engine stores local payload, server payload, base version, server version and changed
fields in `sync_conflicts`, removes the rejected operation and leaves the local row
untouched. The sync screen shows both payloads. The user can keep local, keep server or,
through the resolver API, submit a merged payload. Keep local and merged queue a new
versioned operation. No field is auto merged.

## 8. Tombstone lifecycle

A delete is a soft delete. The row keeps its id, owner, deletion time and new version.
The change feed sends a deletion change and other devices apply a local tombstone. A
stale update against a deleted row conflicts, so a delayed client cannot resurrect it.
No garbage collection runs because safe collection needs device acknowledgement.

## 9. WorkManager

`SyncScheduler` creates one unique manual job with `ExistingWorkPolicy.KEEP` and one
unique periodic job. Both require a connected network. The manual job uses exponential
backoff. The worker returns retry for offline and transient failure, failure for an
authentication failure and success for reconciled or conflict states. Periodic
registration runs at application startup. Room state survives process death and reboot.

## 10. Verification

- Backend `./gradlew build`: PASS with JDK 17. The embedded PostgreSQL integration test
  covers idempotent push, pull, stale update conflict, tombstone propagation and payload
  limits. Docker is not installed, so the Testcontainers context test skips.
- Android `:core:database:testDebugUnitTest`, `:core:network:testDebugUnitTest`,
  `:features:sync:testDebugUnitTest`, `:app:testDebugUnitTest` and
  `:app:assembleDebug`: PASS with JDK 17.
- Covered on Android: migrations 11 to 12 and 12 to 13, outbox ordering, retry state,
  coalescing, document capture, accepted push, conflict storage, pull create and delete,
  cursor persistence, conflict resolution, worker retry policy and unique work
  registration.
- Not covered: a real two device run, a phone tap through, the sync screen's appearance,
  a real server process with the Android client, and performance.

## 11. Performance

No benchmark was run for push throughput, pull throughput, batch latency, initial sync,
outbox drain or recovery timing. No result is claimed.

## 12. Known limitations

1. Android sync handles documents only. Entities, events and relationships need local
   capture and apply handlers.
2. The token store is in memory and the app has no login screen, so authenticated sync
   cannot survive a process restart yet.
3. The review screen has no merged text editor.
4. Tombstones are retained indefinitely.
5. No performance measurement exists.
6. Several commits exceed the 99 changed line limit. They are listed below. History is
   not rewritten.
7. Conflict resolution assumes a document row still exists locally.

## 13. Commits

Format: changed lines, commit, title and the one sentence description. All titles and
descriptions are free of em dashes and en dashes.

| Lines | Commit | Title and description |
|---|---|---|
| 56 | 212a0cbf | Add sync operation envelope. Defines the versioned operation and batch limits. |
| 99 | f30b7c03 | Add account scoped sync cursor. Signs the sequence and owner with HMAC. |
| 7 | 5b773674 | Bound the sync cursor length. Rejects a cursor longer than 512 characters. |
| 85 | 36507c1a | Add sync outcomes and conflicts. Models accepted, duplicate, conflict and retry results. |
| 74 | 4462d28f | Add sync change feed models. Defines ordered changes, pull pages and status. |
| 102 | dae256c8 | Add device registration. Registers a device under the authenticated account. |
| 26 | d3ed1a44 | Add device deactivation. Stops a device without deleting its rows. |
| 81 | 554b9f89 | Add sync store seam. Defines resource snapshots and transaction boundaries. |
| 64 | c8b6511e | Validate document sync payloads. Rejects missing and oversized metadata. |
| 21 | 8e437641 | Validate entity sync payloads. Checks kind, name and confidence. |
| 60 | 95ffd2c0 | Validate event sync payloads. Keeps date only and timed shapes separate. |
| 42 | f0f0171d | Validate relationship sync payloads. Checks endpoint types and ids. |
| 84 | 8dc6c907 | Check sync batch envelopes. Bounds protocol version, batch size and payload size. |
| 99 | e89bed7e | Apply sync create operations. Stores a new resource and its change row. |
| 62 | f577880e | Build sync conflict outcomes. Returns both payloads and changed fields. |
| 81 | bb74bb41 | Apply sync update operations. Compares the base version before writing. |
| 75 | 295aa606 | Apply sync delete operations. Writes a tombstone and a deletion change. |
| 63 | 18db77c9 | Check sync dependencies. Retries a relationship until both endpoints exist. |
| 91 | be93879b | Add sync pull and status. Returns a signed cursor page and latest sequence. |
| 49 | 52a877c6 | Add device and idempotency tables. Creates the Flyway sync foundation. |
| 27 | e7d798a0 | Add the sync change log. Adds the global sequence feed table. |
| 59 | 20249583 | Backfill the first sync page. Gives existing rows an initial change record. |
| 17 | a3b6bc43 | Add relationship tombstones. Adds the deletion column and partial index. |
| 44 | 10b468f3 | Tombstone deleted relationships. Soft deletes and filters deleted edges. |
| 74 | c12b6ff7 | Persist registered devices. Stores and scopes device rows. |
| 81 | 91de52f0 | Map sync feed tables. Adds JPA entities and repositories for the feed. |
| 43 | cb6ffd52 | Store idempotent sync outcomes. Encodes and decodes stored outcomes. |
| 65 | 5ab072ca | Map document sync payloads. Converts document metadata to the flat payload. |
| 50 | ff202aa1 | Map entity sync payloads. Converts entity fields to the flat payload. |
| 71 | 5c38d359 | Map event sync payloads. Converts event fields and preserves date only values. |
| 60 | 61934986 | Map relationship sync payloads. Converts endpoints and type fields. |
| 99 | 8cc6bf58 | Persist the sync feed. Implements sequence reads and change appends. |
| 96 | 35b49b41 | Store document sync resources. Creates, updates and tombstones documents. |
| 90 | ba0667b0 | Store entity sync resources. Creates, updates and tombstones entities. |
| 44 | 4d46a4b6 | Store event sync resources. Creates, updates and tombstones events. |
| 49 | 8976e875 | Store relationship sync resources. Creates, updates and tombstones edges. |
| 43 | 7591815e | Wire the JPA sync store. Connects all resource mappers and feed reads. |
| 70 | 5d9ef1b1 | Add sync push request DTOs. Exposes the batch and operation envelope. |
| 103 | 94454f7f | Add sync response DTOs. Exposes outcomes, conflicts, changes and status. |
| 99 | 419e5454 | Add the sync push endpoint. Applies a batch under the authenticated account. |
| 39 | ddb60d50 | Add sync pull and status endpoints. Serves the signed cursor page. |
| 53 | 760394be | Add device request and response DTOs. Defines registration and listing shapes. |
| 96 | bb68e96b | Add device endpoints. Registers, lists and deactivates account devices. |
| 64 | aa2530d7 | Wire the sync service. Creates the engine, cursor codec and device service. |
| 39 | e0b0fa94 | Limit sync payload size. Rejects oversized values and proves conflict and tombstone behavior. |
| 82 | 687e51b3 | Add Android sync support tables. Defines state, conflict and device rows. |
| 133 | 54ddbfa3 | Add sync state and conflict persistence. Creates the Room tables and DAOs. |
| 28 | 375a5663 | Add device registration storage. Creates the Room device table and DAO. |
| 95 | 421f4715 | Give synced rows a stable identity. Backfills a server UUID and version on legacy rows. |
| 52 | ead64d3e | Extend the outbox envelope. Adds identity, versions, device and sequence. |
| 57 | 09082784 | Coalesce queued changes. Merges repeated edits and drops an unsent create and delete. |
| 130 | 7fffd353 | Capture document changes in the outbox. Queues metadata only with a stable UUID. |
| 56 | 95b21fe5 | Queue document writes transactionally. Captures create, edit and delete in one transaction. |
| 143 | 6bcf97d4 | Add Android sync wire models. Defines push, pull, conflict, status and device DTOs. |
| 93 | df38e6fc | Call the sync and device endpoints. Adds typed calls and a contract test. |
| 27 | 880f3667 | Add sync query support. Finds by sync identity and records accepted versions. |
| 467 | 2cbeae67 | Run push and pull through one engine. Drains the outbox, stores conflicts and applies pages atomically. |
| 169 | 9e442af6 | Schedule unique background sync. Adds constrained manual and periodic work. |
| 228 | 217e110d | Expose status and resolve conflicts. Combines counts and queues explicit choices. |
| 165 | 44b7bea3 | Add the sync status and conflict screen. Shows counts and per conflict actions. |
| 60 | 50352b60 | Keep a failed operation isolated. Returns a retry outcome without failing neighbours. |
| 2 | c3d48052 | Match the sync store constructor. Drops the removed entity manager argument. |
| 358 | fd2c1c52 | Document the sync protocol. Adds protocol, conflict, schema, API and status notes. |
| 5 | 751346ed | Schedule periodic sync at startup. Registers the unique periodic worker. |

Ten commits exceed the 99 changed line limit: dae256c8, 94454f7f, 54ddbfa3, 7fffd353,
6bcf97d4, 2cbeae67, 9e442af6, 217e110d, 44b7bea3 and fd2c1c52. The history is preserved.
A pre commit hook should enforce the limit in a later change.
