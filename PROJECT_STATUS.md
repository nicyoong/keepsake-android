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
