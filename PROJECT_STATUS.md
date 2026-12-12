# PROJECT_STATUS

## Completed milestones

- **M0** Foundations and build scaffolding: both codebases scaffolded; CI-able structure
  in place.
- **M1** Domain models and shared primitives: `core:common` (`Result`, `Ulid`),
  `core:model` (all shared data types), `server:domain` (`Doc`), `server:common`
  (`ApiError`), `server:api` (`ProblemDetails`, `HealthController`,
  `GlobalExceptionHandler`).
- **M2** Design system in `core:ui`: semantic color tokens (light and dark),
  `KeepsakeColorScheme`, `KeepsakeTypography`, `KeepsakeShapes`, `Dimens`,
  `KeepsakeTheme`, and the full reusable component set (foundation, input,
  content, and feedback) with Compose previews and a developer showcase screen.
  Token, contrast, and Compose UI unit tests pass.
- **Prompt 04** Application shell and navigation: type safe Navigation Compose
  routes, a reusable `KeepsakeShell`, the five primary destinations, a home
  screen with honest empty states, and placeholder screens for the remaining
  four destinations.
- **Prompt 05** Local persistence: Room at version 1 with 11 tables and 10 DAOs,
  document, tag, processing job and sync outbox repositories over `:domain`
  interfaces, document and processing use cases, Hilt wiring, and a tested
  `docs/DATABASE.md`.
- **Prompt 06** Document library: a database backed library screen with search,
  the six sort orders, composable type, status and date filters, list and grid
  views, selection with confirmed bulk delete, a typed document detail destination
  and the tests that cover each layer.
- **Prompt 07** Document ingestion: PDF, PNG and JPEG import through the system
  picker, private storage with streamed SHA-256, duplicate rejection, a WorkManager
  validation stage with retry and unique work, startup reconciliation and a per-file
  import sheet shared by the library, the home quick action and share intents.
- **Prompt 08** Document processing: a domain pipeline that normalizes pages, chunks
  text with page-local offsets and records a validated state machine, PDFBox embedded
  text with per-page ML Kit OCR for scanned pages and images, a unique WorkManager
  worker with retry and startup reconciliation, and a detail screen that shows the real
  extracted text, the processing status, errors and a retry.
- **Prompt 09** Document intelligence: a local evidence backed classifier and metadata
  extractor for 14 categories, exact values with source spans and field confidence,
  date and amount parsing, conservative entity recognition, schema versions 4 to 7,
  atomic publication that preserves user review across reprocessing, and a detail
  intelligence section with evidence and review actions.
- **Prompt 10** Full text search: SQLite FTS5 through a bundled SQLite driver because
  the platform build has no FTS5, a derived index of document text and metadata, a safe
  query parser with phrases, prefixes and exclusions, BM25 ranking with bounded
  snippets, SQL filters, keyset pagination, query history, index maintenance on every
  content change, a debounced search screen, and navigation to the matching page with
  a highlighted phrase.
- **Prompt 11** Timeline and event intelligence: a read model that aggregates the
  events of several documents in a bounded window, four distinct timing shapes so a
  date only event never becomes an instant, temporal SQL queries, a month calendar and
  event list with detail, editor, filter and settings sheets, persisted reminders with
  per category lead policies, WorkManager scheduling with unique work, notifications
  that hide details by default, reconciliation at startup, boot, time and time zone
  changes, schema version 10, migration 9 to 10, and tests at every layer.

- **Prompt 12** Local knowledge graph: a domain model that reuses entities, documents
  and events, typed directed relationships with endpoint types and provenance, evidence
  backed extraction from published fields and events, conservative resolution with
  aliases and reversible audited merges, bounded cycle safe traversal, node profiles
  and explained related documents, a Compose canvas with a synchronized accessible
  relationship list, search filters by entity and relationship type, timeline cross
