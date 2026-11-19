# Keepsake on-device database

Room over SQLite, file `keepsake.db`, owned by `:core:database`. Domain code never
sees SQLite types: repositories in this module map entities to `:core:model` types
and the `:domain` interfaces expose flows and suspend functions.

## Schema version

- Version 1, from `AppDatabase.VERSION`.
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
