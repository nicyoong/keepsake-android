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
