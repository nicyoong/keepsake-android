# Keepsake on-device database

Room over SQLite, file `keepsake.db`, owned by `:core:database`. Domain code never
sees SQLite types: repositories in this module map entities to `:core:model` types
and the `:domain` interfaces expose flows and suspend functions.

## Schema version

- Version 3, from `AppDatabase.VERSION`. Version 2 added the processing columns and version 3 adds `extracted_pages`, each through a forward migration.
- Schema export is on. The generated JSON lives in `android/core/database/schemas/`
  and is git ignored, because generated JSON is large and rebuilt by every build.
- There is no destructive fallback. `KeepsakeMigrations.ALL` is the only migration
  source and is empty at version 1, because no build with an earlier schema shipped.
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
| `relationships` | directed links between two entities |
| `tags` | user tags with normalized names |
| `document_tags` | which tags are applied to which documents |
| `processing_jobs` | background work with attempts and error text |
| `sync_operations` | local outbox of changes waiting for the optional server |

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
- `relationships`: document id, source entity and target entity.
- `processing_jobs`: document id, status and creation time.
- `sync_operations`: status plus creation time for draining, and entity type plus
  entity id for coalescing.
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
stays at version 1. No column was added in Prompt 07.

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

## Limitations

1. Room 2.6.1 has no partial indexes, so a content hash lookup filters tombstones in
   SQL instead of relying on an index predicate.
2. There is no full-text index in version 1. FTS5 arrives with the search milestone.
3. Embeddings are not stored yet. Chunks record only the model name that will produce
   them, so re-embedding stays possible.
4. Documents that predate this milestone cannot be migrated, because no earlier
   shipped schema exists. A development install is cleared instead.

## Processing output (Prompt 08)

- `processing_jobs` gained `stage`, `started_at`, `completed_at`, `error_category` and
  `recoverable` in version 2. The stage is the processing state machine value, the
  category groups the failure for the UI and `recoverable` decides whether the worker
  retries. One `EXTRACT` job per document keeps the attempt count and the last error.
- `extracted_pages` (version 3) stores one row per page: document id, page number, the
  normalized text and the `TextSource` that produced it. A unique index on
  `(document_id, page_number)` means a repeated extraction replaces a page instead of
  duplicating it.
- `document_chunks` keeps the existing columns. `char_start` and `char_end` are
  page-local offsets into the normalized text of the chunk's page, `char_end` exclusive.
- Pages and chunks are replaced in one Room transaction, and the job and document rows
  are updated after it commits. A failed run therefore never leaves half of the output
  behind, and a retry produces the same chunk ids for the same text.
