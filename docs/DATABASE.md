# Keepsake on-device database

Room over SQLite, file `keepsake.db`, owned by `:core:database`. Domain code never
sees SQLite types: repositories in this module map entities to `:core:model` types
and the `:domain` interfaces expose flows and suspend functions.

## Schema version

- Version 11, from `AppDatabase.VERSION`. Version 2 added the processing columns, version 3 `extracted_pages`, version 4 `document_analysis`, version 5 `extracted_fields`, version 6 `extraction_runs`, version 7 the event provenance columns, version 8 the FTS5 search index, version 9 `search_history`, version 10 `event_documents`, `reminders` and `reminder_policies` plus the timeline columns on `events`, and version 11 `graph_relationships`, `entity_aliases`, `entity_merges` and `graph_audit` in place of the old `relationships` table. Each step is a forward migration.
- The database is opened with `BundledSQLiteDriver` (SQLite 3.46.0) because the Android platform build does not compile FTS5. Room cannot describe a virtual table, so `SearchIndexSchema` owns the index DDL.
- Schema export is on. The generated JSON lives in `android/core/database/schemas/`
  and is git ignored, because generated JSON is large and rebuilt by every build.
- There is no destructive fallback. `KeepsakeMigrations.ALL` is the only migration
  source and covers every step from version 1 to 11.
- A development device that stored a pre-milestone database must clear storage or
  uninstall the app before installing this build.

## Tables

| Table | Purpose |
|---|---|
| `documents` | imported document metadata, tombstones, sync counters |
| `document_versions` | ordered snapshots of document metadata |
| `text_chunks` | extracted text with order, page and character offsets |
| `entities` | normalized people, orgs, dates, amounts, locations, products, events |
| `document_entities` | which entities were found in which document |
| `events` | extracted events with a date-only value |
| `graph_relationships` | directed links between any two graph nodes, with endpoint types, provenance, verification and evidence |
| `tags` | user tags with normalized names |
| `document_tags` | which tags are applied to which documents |
| `processing_jobs` | background work with attempts and error text |
| `sync_operations` | local outbox of changes waiting for the optional server |
| `document_analysis` | category, category confidence and method, review state and issue JSON |
| `extracted_fields` | one occurrence of one field with value, evidence offsets and review status |
| `extraction_runs` | every analysis attempt with extractor version, counts and error category |
| `events` (version 7) | event type, confidence, verification status and evidence columns |
| `search_index` (version 8) | FTS5 table with a body row per chunk and title, filename and metadata rows per document |
| `search_index_keys` (version 8) | stable record id to FTS rowid map used for cheap per document deletion |
| `search_history` (version 9) | recent queries, one row per normalized query |
| `entity_aliases` (version 11) | one extra name per entity with a unique normalized alias |
| `entity_merges` (version 11) | merge source, target, plan JSON, actor and undo timestamp |
| `graph_audit` (version 11) | append only record of graph writes and merges |

## Indexes

- `documents`: content hash, creation time, processing state and sync status, so
  library and recent queries avoid full scans.
- `document_versions`: document id plus version number, unique.
- `text_chunks`: document id plus chunk order, unique, the pair readers page through.
- `entities`: kind plus normalized name, unique, and each of the two columns on its own.
- `tags`: normalized name, unique, so a tag exists once.
- `document_entities` and `document_tags`: the link target is indexed and the
  composite key covers the document side, so cascade deletes stay cheap.
- `events`: document id, entity id, date-only value and start time.
- `graph_relationships`: a unique `(source_node_id, target_node_id, relation_type)` triple, plus indexes on each endpoint, document id, relationship type and provenance, so a node's edges are a range read and a duplicate publication is an update.
- `processing_jobs`: document id, status and creation time.
- `sync_operations`: status plus creation time for draining, and entity type plus
  entity id for coalescing.
- `document_analysis` is keyed by `documentId`, so one published analysis exists per
  document and an upsert replaces it atomically.
- `extracted_fields`: `(documentId, fieldName, sequence)` is unique, so a repeated
  extraction replaces the same occurrence instead of duplicating it.
- `extraction_runs`: `(documentId, extractionVersion)` is unique, so history keeps one
  row per version and reprocessing increments the version.
- `search_history`: `normalizedQuery` is unique, so a repeated search moves the
  existing row to the front.
- `search_index_keys`: `recordId` is unique and `documentId` is indexed, so a
  document reindex deletes its rows through a lookup.
- The document content hash index is not unique. Deduplication is a repository
  concern, so a soft deleted document does not block a fresh import of the same file.

## Sync metadata

Mutable records carry `updatedAt`, `version` and `syncStatus`. Rows are removed by
writing `deletedAt` as a tombstone, not by a physical delete, so a delete can still
replicate. Local writes set `syncStatus` to `LOCAL`. Each queued change is a
`sync_operations` row holding the entity type, entity id, operation type and a
serialized payload. A sync worker reads only the outbox, so an unreachable server
never blocks the user interface.

## Migrations

`KeepsakeMigrations.ALL` is passed to `Room.databaseBuilder` and is the only place a
schema change is described. `KeepsakeMigrationsTest` walks from version 1 to the
current version and requires a forward path, so bumping the version without a
migration fails the build. Migrations never drop user data: a column that disappears
is copied into its replacement inside one transaction.

Versions 4 to 7 are additive. `document_analysis` is created with a foreign key to
`documents`; `extracted_fields` and `extraction_runs` add their foreign keys and
unique indexes in the same migration. Version 7 adds nullable event provenance columns
and a non-null `verificationStatus` with a legacy default of `UNVERIFIED`, so existing
events stay readable and a machine run writes `MACHINE` explicitly.

## Library queries

The library reads through `DocumentDao.observeLibraryPage`. Filters run in SQL: an
optional type, an optional ingest state, a `createdAt` range and a search pattern read
against the title and the file name. Sorting is a `CASE` expression per option, so the
six orders (recent, oldest, name ascending, name descending, largest, smallest) all
sort in the database. `LIMIT` and `OFFSET` slice the page, and
`DocumentDao.observeLibraryCount` runs the same filters without the slice so the
screen can show a total.

`LibrarySearch.likePattern` escapes `%`, `_` and the escape character, so a literal
underscore in a file name matches itself. Version 1 has no full text index, so a
search reads the document table; FTS5 in the search milestone replaces that scan. No
index changed in this milestone.

## Ingestion records

Import writes the existing `documents` row and one `processing_jobs` row, so the schema
stays at version 1. No column was added during ingestion.

- `storagePath` is relative to the app files directory, for example
  `keepsake/documents/{id}/original.pdf`. An absolute path is never stored or shown.
- `contentHash` and `checksum` both hold the SHA-256 of the stored bytes. The hash is
  computed while the source streams into staging, so a large file is not buffered.
- `mimeType`, `fileSize`, `name`, `type` and `createdAt` describe the verified file.
  `name` is the sanitized original file name and `title` starts as the same value.
- `state` advances from `QUEUED` to `READY` when validation succeeds, or to `FAILED`
  when the stored copy is missing or its hash changed. Both writes bump `version`.
- `processing_jobs` holds one `PARSE` job per import at `$documentId-parse`. The worker
  moves it to `SUCCEEDED` or `FAILED`, and a job that already finished is not run again.

The `contentHash` index is not unique, so deduplication is a repository rule: the
import engine looks up an active document by hash before it promotes the copy. A soft
deleted document therefore does not block a fresh import of the same file.

## Document intelligence

- `document_analysis` stores one published result per document: the 14 category enum,
  category confidence and method, the user or machine status, whether review is
  required, a compact JSON array of issue codes and messages, the extractor version
  and the extraction version. The JSON never contains source text.
- `extracted_fields` stores the exact value as printed, a normalized value, the
  currency when known, HIGH, MEDIUM, LOW or UNVERIFIED confidence, the extraction
  method, the review status and the evidence. Evidence is the page number, chunk id,
  start and end offsets into the chunk text and the exact source line. A missing span
  is stored as null offsets rather than an invented position, and the UI labels it
  unverified.
- `extraction_runs` keeps one row per version, including failures. `status` is
  `SUCCEEDED` or `FAILED`, the counts summarize the result and `errorCategory` is a
  stable code such as `NO_TEXT` or an exception class name. The run never stores
  extracted document text.
- Publishing is one Room transaction. Machine fields and events are deleted, new rows
  are inserted, document entity links are rebuilt and the analysis plus the run row
  are written together. Rows whose status is not `MACHINE` are kept, and a new field
  with the same id is skipped, so a user confirmed or edited value survives a
  reprocessing run. A failed run only appends a run row.
- Entities reuse the existing `entities` and `document_entities` tables. A matching
  kind and normalized name is reused; a similar but different name creates a new
  record. No duplicate entity table exists.

## Search index

- `search_index` is a regular FTS5 table, not an external content table, because
  `snippet` needs the column values. It stores one `body` row per `text_chunks` row
  and one `title`, `filename` and `metadata` row per document. The unindexed payload
  columns are `record_id`, `document_id`, `chunk_id`, `page`, `category` and
  `created_at`.
- Tokenizer: `unicode61 remove_diacritics 2` with prefix indexes for two and three
  characters. Ranking is `bm25` with weights 1.0 for body, 8.0 for title, 4.0 for
  filename and 3.0 for metadata, ascending because BM25 is lower is better.
- `search_index_keys` maps a stable string id such as `documentId:text:chunkId` to
  the FTS rowid. Deleting one document's records is a lookup plus a delete instead of
  a scan.
- `search_history` stores the raw query, a normalized query and a timestamp. It never
  stores a result, snippet or document id.
- The index is derived data. `SearchIndexSchema.populateStatements` fills it from
  `text_chunks` and `documents` during migration 7 to 8, and `rebuild()` truncates and
  repopulates it. `DocumentIndexer` writes the index after import, extraction, rename,
  tag changes, field review, category correction and soft delete.
- Migration 8 creates and populates the FTS tables in one transaction. Migration 9
  creates   `search_history`. Both override `migrate(SupportSQLiteDatabase)` and
  `migrate(SQLiteConnection)` because Room 2.7's driver default throws instead of
  running SQL.
- Migration 9 to 10 adds the timeline and reminder tables and the event columns in one
  transaction. The new event columns are nullable except the flags and timestamps that
  have defaults, so existing rows stay readable. No row is dropped and no event is
  rewritten.
- Migration 10 to 11 creates the graph tables, copies every `relationships` row into
  `graph_relationships` with entity endpoint types, maps the old verification text to
  the new status, creates the indexes and only then drops the old table. It runs in one
  transaction, so a failure leaves version 10 intact. The old table is the only thing
  this migration removes, and its rows are copied first.

## Timeline and reminders

- `events` keeps one row per extracted event. It gained `category`, `ends_on`, `end_at`,
  `all_day`, `event_timezone`, `completed_at`, `dismissed_at`, `user_created` and
  `reminder_lead_days`. `ends_on` and `end_at` keep a duration distinct from the start,
  `event_date` stays the local civil date for a date-only event, and timestamp columns
  are null when the document gave no time of day. A date-only event is never written as
  a UTC midnight instant.
- `event_documents` links one event to every document that supports it: event id,
  document id, role (`PRIMARY` or `SUPPORTING`), the evidence span and the creation
  time. Both foreign keys cascade, and a unique index on `(event_id, document_id)` keeps
  a repeated publication idempotent. The link rows are written by the intelligence
  publisher in the same transaction as the event.
- `reminders` stores one row per planned reminder: id, event id, trigger instant,
  status (`SCHEDULED`, `DELIVERED`, `CANCELLED`, `FAILED`), the lead in days, the work
  name, the last attempt and the failure reason. The status records what the app asked
  for and what the platform accepted, so a reminder the OS never accepted is never
  reported as scheduled.
- `reminder_policies` stores a per-category override of the lead days and the enabled
  flag. Absence means the default in `ReminderPolicy`, so a default change reaches every
  category the user did not edit.
- Indexes: `event_documents(document_id)`, `reminders(event_id)`, `reminders` on
  `(status, trigger_at)` for the due sweep, and `reminder_policies(category)`. The event
  timeline query uses `events(document_id)` and the `events(event_date)` index.
- Room reads and writes these rows through `TimelineEventDao`, `ReminderDao` and
  `ReminderPolicyDao`. Events are filtered and ordered in SQL; the aggregator only
  merges the bounded result window in memory.

## Limitations

1. Room 2.7.1 has no partial index annotation, so a content hash lookup filters
   tombstones in SQL instead of relying on an index predicate.
2. The full text index is derived and updated by `DocumentIndexer`. A write that
   bypasses the repositories will not update it until `rebuild()` runs.
3. Embeddings are not stored yet. Chunks record only the model name that will produce
   them, so re-embedding stays possible.
4. Documents that predate this milestone cannot be migrated, because no earlier
   shipped schema exists. A development install is cleared instead.
5. Entity evidence is not stored per entity. A recognized entity keeps its canonical
   name, mention count and confidence; the field and event evidence is stored per row.
6. The issue JSON is an internal format with no schema version. It is read
   defensively: unreadable content yields an empty issue list.
7. Room 2.8.5 cannot be used yet: its KSP processor crashes with Kotlin 2.0.20 and
   KSP 1.0.25, so the project stays on 2.7.1 with the bundled SQLite driver.
8. Aggregated events are a read model. `events` still holds one row per document, and
   the merge is computed per query window, so no aggregate id is stable across edits.
9. A reminder row describes intent, not delivery. The notification itself lives in the
   system tray and is not stored.
10. There is no schema for recurring events. The columns describe one occurrence; a
   recurrence rule would need its own table.

## Processing output

- `processing_jobs` gained `stage`, `startedAt`, `completedAt`, `errorCategory` and
  `recoverable` in version 2. The stage is the processing state machine value, the
  category groups the failure for the UI and `recoverable` decides whether the worker
  retries. One `EXTRACT` job per document keeps the attempt count and the last error.
- `extracted_pages` (version 3) stores one row per page: document id, page number, the
  normalized text and the `TextSource` that produced it. A unique index on
  `(document_id, page_number)` means a repeated extraction replaces a page instead of
  duplicating it.
- `text_chunks` keeps the existing columns. `charStart` and `charEnd` are
  page-local offsets into the normalized text of the chunk's page, `charEnd` exclusive.
- Pages and chunks are replaced in one Room transaction, and the job and document rows
  are updated after it commits. A failed run therefore never leaves half of the output
  behind, and a retry produces the same chunk ids for the same text.

## Knowledge graph

- `graph_relationships` replaces `relationships` and stores endpoints by node id and
  node type. A document or event endpoint is its prefixed id, an entity endpoint is the
  existing entity id, so the graph adds no id table. The unique triple index makes a
  repeated extraction an update, not a duplicate edge.
- Provenance separates machine edges from user edges. A machine row carries the
  document id and a confidence. Confirming or rejecting a row flips it to `USER`, and
  the publisher deletes only machine rows before it republishes a document, so a user
  decision survives reprocessing.
- `entity_aliases` has a unique normalized alias and a foreign key to the entity, so one
  alias resolves to one entity. `entity_merges` holds the source, the target, the JSON
  plan with every previous endpoint and the undo time. `graph_audit` is append only and
  records create, update, verify, delete, merge and unmerge actions with the actor.
- Endpoints are polymorphic, so SQLite cannot enforce a foreign key on them. Integrity
  is enforced by the publisher, by the document delete hook that removes its edges and
  links, by a unique triple index, and by `GraphIntegrityRepository.report`, which
  counts edges with a missing endpoint in tests and diagnostics. Node reads filter soft
  deleted entities, so a tombstone is never returned.
- Migration 10 to 11 copies the old rows before dropping the old table. It is a forward
  migration with a rollback-free path, like every other step in this file.
- The schema stays local. Relationships, aliases, merges and audits are not part of the
  sync payload in this milestone.

## Server database

PostgreSQL 16 is the server database. Flyway owns the schema in
`server/persistence/src/main/resources/db/migration`. Hibernate runs with
`ddl-auto: validate` and never changes a table. The migration is version 1 because no
server schema shipped before this milestone; the earlier scaffold tables were replaced
in place, like the Android version 1 schema from local persistence.

| Table | Purpose |
|---|---|
| `users` | account identity, normalized email, Argon2 hash, status, timestamps |
| `refresh_tokens` | SHA-256 hash of a refresh token, expiry, revocation and rotation link |
| `documents` | document metadata, optional device `client_id`, tags and soft delete |
| `entities` | normalized entity, kind, aliases, confidence and soft delete |
| `events` | date-only or timed event, category, document link and soft delete |
| `relationships` | directed edge between two owned records, type, confidence and source document |

Constraints and indexes:

- `users.normalized_email` is unique. The status has a check constraint.
- `refresh_tokens.token_hash` is unique with a 64 character SHA-256 hex value, and
  `user_id` and `expires_at` are indexed for revocation and cleanup.
- `documents (owner_id, client_id)` is unique, so a device record cannot be created
twice for one account. The owner and creation time index serves the document list.
- `entities (owner_id, kind, normalized_name)` is a partial unique index where the
  entity is not deleted. A deleted entity does not block a new one with the same name.
- `events` has a check constraint for the two shapes: a date-only event has a civil
  date and no instant; a timed event has a start instant. `end_at` must be after
  `start_at`.
- `relationships` checks the endpoint types, the confidence range and a self link.
  The unique index on owner, both endpoints and type prevents a duplicate edge. The
  endpoints are polymorphic, so SQL cannot enforce a foreign key on them; the service
  checks both records and the database keeps the indexes.
- Every user owned table has a foreign key to `users (id)`. No table stores a file path,
binary content or a password in plaintext.

Differences from Room:

- Server ids are UUIDs. Android ids are strings. A document keeps its Android id in
  `client_id`; entity and event client ids are mapped in a later sync milestone.
- Server timestamps are `timestamptz`. Room timestamps are UTC epoch milliseconds.
- Tags and aliases are `jsonb` arrays on the server and JSON text in Room.
- The server stores only metadata needed for synchronization. It has no chunks, FTS
  index, processing jobs, reminders, aliases or graph audit tables.
- Network edges are a directed row with a type string and two polymorphic endpoints;
  `docs/BACKEND_ARCHITECTURE.md` maps the Android node ids to that row.

## Sync schema

Room version 13 adds `syncId` and `serverVersion` to documents, entities, events and
graph relationships, plus `sync_state`, `sync_conflicts` and `device_registrations`.
`sync_operations` gains `syncId`, `payloadVersion`, `baseServerVersion`, `localSequence`,
`deviceId`, `lastAttemptAt` and `errorCategory`. Migration 11 to 12 creates the support
tables. Migration 12 to 13 backfills stable UUIDs and the outbox columns without deleting
rows.

PostgreSQL Flyway migrations V2 to V5 add `devices`, `processed_operations`,
`change_log` and relationship tombstones. `change_log.sequence` is a `BIGSERIAL` primary
key and the incremental cursor boundary. `processed_operations` is keyed by account and
operation id. No destructive migration is used.

## Server binary storage

Flyway `V6__document_storage.sql` adds seven tables. No earlier table is changed and no
row is deleted.

| Table | Purpose |
|---|---|
| `stored_document` | current storage state and current version per document |
| `document_version` | one immutable verified binary version |
| `upload_session` | multipart session, expected size and checksum, expiry, state |
| `upload_part` | one stored part with plain size, encrypted size, checksum and ETag |
| `download_session` | short lived read authorization |
| `storage_quota` | account limit, used bytes and reserved bytes |
| `storage_reservation` | one quota reservation per upload session with state |

Constraints and indexes:

- `document_version` has a unique object key, a unique `(document_id, version_number)`,
  a positive size check, a lowercase SHA-256 check and a state check.
- `upload_session` has a unique object key, a state check, and a partial unique index on
  `(owner_id, document_id, expected_sha256)` where the state is ACTIVE, so a retry can
  return the same session.
- `upload_part` has a unique `(session_id, part_number)` and a positive part number.
- `storage_quota` forbids negative used or reserved bytes.
- `storage_reservation` allows only RESERVED, CONSUMED or RELEASED.
- Owner and state indexes serve quota and cleanup queries.
- Quota mutations take a pessimistic row lock on `storage_quota`.

Room version 14 adds `local_transfers` and `transfer_parts` through migration 13 to 14.
`local_transfers` stores direction, state, remote document id, session id, expected size,
checksum, part size, part count, bytes transferred, attempts and error category. It is
the durable resume record. `transfer_parts` stores each completed part checksum and ETag
with a composite primary key. Both tables are additive.

## Cross document reconciliation

Room version 15 adds `reconciliation_findings` through migration 14 to 15. Each row is one
finding between two documents: kind (`SHARED_IDENTIFIER`, `CONFLICTING_AMOUNT` or
`CONFLICTING_DATE`), field name and message, and both sides with their document id, field
id, value and optional currency. The primary key is the stable finding id.

The table has foreign keys to `documents` for both sides with `ON DELETE CASCADE`, so a
removed document also removes its findings. Indexes on `leftDocumentId` and
`rightDocumentId` serve the per document query. The `fieldId` on each side references the
stored extracted field, which owns the evidence, so a finding never copies or edits a
field. Findings are upserted, and recording one never changes a source document.
## 17. Assistant tables

Database version 17 keeps all assistant state on the device. `MIGRATION_15_16`
creates the conversation, message, citation and feedback tables.
`MIGRATION_16_17` creates execution, policy and embedding tables.

- `assistant_conversations`: account scoped conversation title, timestamps, summary
  and optional context clear time.
- `assistant_messages`: conversation messages with role, status, client message id
  and validated answer JSON. Deleting a conversation cascades.
- `assistant_citations`: citation rows linked to a message with document id,
  version, page, field, evidence id, snippet, source type and verification flag.
- `assistant_feedback`: one rating per message and account.
- `assistant_executions`: bounded telemetry fields such as intent, provider id,
  counts, latency and validity scores. It stores no document text.
- `assistant_policies`: account policy with remote processing flag, provider id,
  retention days, excluded document ids and sensitive categories.
- `assistant_embeddings`: chunk vectors keyed by chunk id and model id with account
  and document indices.

`SearchIndexWriter` refreshes local chunk embeddings with `AssistantEmbeddingIndexer`
after indexing a document and removes vectors when a document is deleted, tombstoned
or in a sensitive category. Account queries use the active account from
`SyncStateDao`. Schema tests cover both migrations and Room DAO behavior.


## Automation tables (migration V7 and Room version 18)

Backend migration `V7__automation_engine.sql` adds account scoped tables for events,
rules, executions, reminders, notifications, suggestions, and audit entries. Every table
references the owning user. Notifications and suggestions have unique owner and dedupe
key constraints. Event and rule JSON is bounded and never stores document content.

Android Room version 18 adds `automation_records` with a composite primary key of
account, kind, and id, a unique account, kind, and dedupe key index, status, due and
retry timestamps, attempts, sort key, and JSON payload. The migration adds the table and
indexes without destructive steps.
