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
- **Application shell and navigation**: type safe Navigation Compose
  routes, a reusable `KeepsakeShell`, the five primary destinations, a home
  screen with honest empty states, and placeholder screens for the remaining
  four destinations.
- **Local persistence**: Room at version 1 with 11 tables and 10 DAOs,
  document, tag, processing job and sync outbox repositories over `:domain`
  interfaces, document and processing use cases, Hilt wiring, and a tested
  `docs/DATABASE.md`.
- **Document library**: a database backed library screen with search,
  the six sort orders, composable type, status and date filters, list and grid
  views, selection with confirmed bulk delete, a typed document detail destination
  and the tests that cover each layer.
- **Document ingestion**: PDF, PNG and JPEG import through the system
  picker, private storage with streamed SHA-256, duplicate rejection, a WorkManager
  validation stage with retry and unique work, startup reconciliation and a per-file
  import sheet shared by the library, the home quick action and share intents.
- **Document processing**: a domain pipeline that normalizes pages, chunks
  text with page-local offsets and records a validated state machine, PDFBox embedded
  text with per-page ML Kit OCR for scanned pages and images, a unique WorkManager
  worker with retry and startup reconciliation, and a detail screen that shows the real
  extracted text, the processing status, errors and a retry.
- **Document intelligence**: a local evidence backed classifier and metadata
  extractor for 14 categories, exact values with source spans and field confidence,
  date and amount parsing, conservative entity recognition, schema versions 4 to 7,
  atomic publication that preserves user review across reprocessing, and a detail
  intelligence section with evidence and review actions.
- **Full text search**: SQLite FTS5 through a bundled SQLite driver because
  the platform build has no FTS5, a derived index of document text and metadata, a safe
  query parser with phrases, prefixes and exclusions, BM25 ranking with bounded
  snippets, SQL filters, keyset pagination, query history, index maintenance on every
  content change, a debounced search screen, and navigation to the matching page with
  a highlighted phrase.
- **Timeline and event intelligence**: a read model that aggregates the
  events of several documents in a bounded window, four distinct timing shapes so a
  date only event never becomes an instant, temporal SQL queries, a month calendar and
  event list with detail, editor, filter and settings sheets, persisted reminders with
  per category lead policies, WorkManager scheduling with unique work, notifications
  that hide details by default, reconciliation at startup, boot, time and time zone
  changes, schema version 10, migration 9 to 10, and tests at every layer.

- **Local knowledge graph**: a domain model that reuses entities, documents
  and events, typed directed relationships with endpoint types and provenance, evidence
  backed extraction from published fields and events, conservative resolution with
  aliases and reversible audited merges, bounded cycle safe traversal, node profiles
  and explained related documents, a Compose canvas with a synchronized accessible
  relationship list, search filters by entity and relationship type, timeline cross
  links, schema version 11 and migration 10 to 11, and a host benchmark.
- **Offline first synchronization**: a transactional Room outbox with
  coalescing, a globally ordered PostgreSQL change feed, HMAC signed account scoped
  cursors, idempotent batched push, optimistic concurrency, tombstone deletes,
  dependency retries, device registration, a WorkManager worker with unique manual and
  periodic jobs, a status and conflict review screen, and document capture and pull on
  Android. The backend handles documents, entities, events and relationships; the
  Android engine currently captures and applies documents only.
- **Backend foundation and Android API client**: a Kotlin and Spring Boot
  modular monolith with a Flyway owned PostgreSQL schema, Argon2id passwords, HS256
  access tokens, hashed and rotating refresh tokens, account scoped authorization,
  document, entity, event and relationship APIs under `/api/v1`, one error body with a
  correlation id, OpenAPI, a Docker Compose stack and an inert Retrofit client in
  `core:network` plus the Android to backend mapping.

## Secure document storage and transfer

- **Implemented.** A storage provider seam with a durable filesystem provider, server
  generated account scoped object keys, resumable multipart upload sessions with per part
  checksums, AES-256-GCM encryption of every part with session bound associated data,
  final size and SHA-256 verification, immutable document versions, transactional quota
  reservations, short lived authenticated downloads with one byte range, cleanup of
  expired sessions, retry of interrupted finalization, and binary availability metadata
  on the change feed.
- **Android.** Room version 14 with durable transfer and completed part tables, a
  `DocumentTransferEngine` that resumes upload parts and download byte ranges, verifies
  the source file before upload, verifies the downloaded size and SHA-256, promotes a
  download atomically and updates the document row. A WorkManager worker and scheduler
  run transfers on a connected network.
- **Not implemented.** No S3 or MinIO provider, no MinIO integration test, no Android
  transfer screen with progress, retry, cancel, storage display or version history,
  no Android Keystore document key and no end to end encryption, storage key ring
  rotation but no key recovery for a lost key, no orphan object scanner, no version
  retention deletion, no separate upload or download transfer limit and no automatic
  download from the change feed. Each account has a general API request quota and
  uploads pass a ClamAV scan before publish.
  No server restart test during upload and no large file throughput measurement were
  run. Downloads use the current version only. Historical versions are available
  only through the API.

## Cross document reconciliation

- **Implemented.** A pure domain comparison reports shared identifiers, conflicting
  amounts in the same currency and conflicting dates across two analyzed documents. Both
  sides keep their document id, field id, value, currency and evidence, rejected fields
  are ignored and no field is edited.
- **Persistence.** Room version 15 adds `reconciliation_findings` through migration 14
  to 15, with foreign keys to both documents. `RoomReconciliationRepository` upserts
  findings and reads the findings of one document.
- **Trigger.** `ReconcileDocumentPair` loads both analyses and records findings.
  `ReconcileRecentDocuments` compares a newly analyzed document with up to five recent
  documents and skips a failing pair. `DocumentProcessingWorker` calls it when analysis
  succeeds.
- **Document detail.** The detail screen shows related findings with the kind, message,
  both values and the other document title, and an honest empty state.
- **Not implemented.** No UI to resolve a finding, no deletion of stale findings after a
  re-analysis, no cross document findings list across the whole library and no evidence
  columns copied into the finding row. No performance benchmark was run.

## Cross document reconciliation verification

- **Domain tests: PASS on JDK 17.** `:domain:testDebugUnitTest` runs 403 tests, 0
  failures, including the reconciliation models, comparison rules, pair use case, pair
  order and recent document limit.
- **Database tests: PASS on JDK 17.** `:core:database:testDebugUnitTest` runs 243 tests,
  0 failures, including migration 14 to 15, the finding DAO, mapping and repository.
- **Processing tests: PASS on JDK 17.** `:core:processing:testDebugUnitTest` runs 16
  tests, 0 failures.
- **Library tests: PASS on JDK 17.** `:features:library:testDebugUnitTest` runs 51 tests,
  0 failures, including the detail ViewModel findings load and Compose section test.
- **App tests: PASS on JDK 17.** `:app:testDebugUnitTest` runs 32 tests, 0 failures.
- **Debug build: PASS on JDK 17.** `:app:assembleDebug` succeeds with the AAR metadata
  excludes recorded above.
- **Emulator run.** On a headless `Medium_Phone_API_37.0` emulator, two imported PDF invoices
  finished extraction and analysis. The library held 2 documents and the database held 3
  findings. The detail screen listed one shared identifier, one conflicting amount and one
  conflicting date, with both values and the other document title. The empty state was not
  viewed on the emulator.
- **Upgrade crash fixed.** An existing database crashed at startup because older migrations
  did not override `migrate(SQLiteConnection)` for the bundled driver. A shared migration base
  now runs on both paths and migration 5 to 6 creates the missing
  `index_extraction_runs_documentId` index. A schema 13 database upgraded to 15 on the
  emulator. Upgrades from before schema 13 still fail validation on `sync_operations.syncId`.

## Backend decisions

- **Modular monolith, feature packages.** Six Gradle modules keep the dependency rule
  enforceable and packages group each feature by API, service, domain and persistence.
  No microservice and no second domain model exists.
- **Spring Boot 3.4.1 on Java 17 bytecode.** Spring Boot 4 was not stable with the
  selected security, springdoc and Kotlin libraries. The host runs JDK 17, so source and
  bytecode target 17 while the Docker image uses Java 21.
- **Flyway owns PostgreSQL.** Hibernate is set to `validate`. UUID primary keys,
  foreign keys, partial unique indexes, check constraints for event shape and
  relationship endpoints, and soft delete timestamps are in one migration file.
- **Self contained identity, documented exit.** Argon2id passwords, short lived HS256
  JWTs and opaque refresh tokens stored only as SHA-256 hashes. Refresh rotates on use.
  The OIDC migration path is in `docs/SECURITY.md`; no fake OAuth exists.
- **Ownership at the service boundary.** Every read is scoped by owner and a foreign id
  is a 404. A relationship checks both endpoints and returns 403 when either is not
  owned, so a foreign id is never confirmed.
- **One error body.** Controllers and security filters both write `ErrorResponse` with
  a code, message, optional field errors, status, timestamp and correlation id.
- **Dates stay dates.** The event table has a check constraint for the date-only shape
  and the service never converts a civil date to a UTC instant.
- **Android stays offline first.** `core:network` is provided by Hilt but no feature
  calls it. Room repositories are unchanged and no sync is triggered.

## Backend verification

- **Backend build: PASS on JDK 17.** `./gradlew build` builds every module and the
  boot jar, and runs all tests.
- **Backend unit tests: PASS.** Domain services, JWT issuing and expiry, Argon2 encoder,
  password policy, refresh rotation and revocation, rate limiter, DTO validation and
  all controllers.
- **Database integration: PASS without Docker.** `EmbeddedPostgresApplicationTest`
  starts an embedded PostgreSQL server, runs the real Flyway migration, validates the
  JPA mappings and passes registration, duplicate email, login, refresh rotation,
  logout, public health, account isolation and cross-account relationship rejection.
- **Testcontainers test: SKIPPED.** No Docker CLI exists on this host, so
  `ApplicationContextTest` skips cleanly as designed.
- **Android network tests: PASS.** 9 tests cover DTO decoding, document and entity
  mapping, bearer header presence and absence, 200, 401, 500 and unreachable server
  results.
- **Android app: PASS.** `:app:assembleDebug` succeeds and `:app:testDebugUnitTest`
  stays green with the network module linked.
- **Docker Compose: NOT EXECUTED.** Docker is absent on this host. The compose file
  parses and defines the database and backend services, and the Dockerfile is present.

## Backend limitations

1. No synchronization, no upload and no download exist yet. The server stores metadata
   only and the Android client is not called by any feature.
2. Entity and event client ids are not mapped to server ids yet; only documents keep a
   `client_id`.
3. Access tokens use HS256 with a key id and a previous key list for rotation. There is
   no MFA, MFA is tracked in the security remediation status.
4. Auth rate limits and per account API quotas use shared PostgreSQL counters.
5. Pagination is page and size, not a keyset cursor.
6. Docker Compose and the container image were not run on this host because Docker is
   not installed. The database path is proven with embedded PostgreSQL instead.
7. Swagger UI and OpenAPI require an access token and are disabled by the production
   profile.

## Knowledge graph decisions

- **The graph is a view, not a store.** Entities, documents and events keep their rows
  and ids; only relationship and audit tables are new. This keeps the existing entity
  registry, search index and timeline as the single source of truth.
- **Endpoint ids carry their kind.** `document:<id>` and `event:<id>` are prefixes from
  `GraphNodeIds`; an entity id is unchanged. A selection can therefore open a document,
  an entity profile or a timeline event without a lookup table.
- **Direction is explicit and typed.** Source and target plus an enum type describe the
  sentence. `RELATED_TO` is the only symmetric meaning, and it still stores an ordered
  pair, so the unique triple index prevents duplicates.
- **Machine and user provenance are separate columns.** A reprocessing run deletes only
  machine rows, and confirming or rejecting flips the row to `USER`, which is why a user
  decision survives the next publication.
- **Merges are plans, not destructive edits.** The serialized `MergeRecord` stores every
  previous endpoint and the dropped rows, so undo restores the graph and the audit trail
  records both actions. Nothing is auto-merged.
- **Traversal is bounded and deterministic.** A visited set, depth, node and edge caps,
  and a stable sort mean a cycle cannot loop and the same database draws the same graph.
  Profiles and related documents use direct queries, not a full graph load.
- **The layout is computed, not simulated.** A deterministic radial layout replaces a
  physics loop, so the main thread never runs an animation and the list is always the
  complete accessible view.
- **The graph stays local.** No graph database, no cloud processing, no model generated
  explanation and no sync payload in this milestone.

## Search decisions

- **Bundled SQLite is the only way to get FTS5.** The Android platform SQLite build
  rejects `USING fts5`, which was confirmed against the provider. Room 2.7.1 opens the
  database with `BundledSQLiteDriver` (SQLite 3.46.0), and host tests use the JVM build
  of the same library so the same engine runs in unit tests.
- **The index is derived, not canonical.** `search_index` stores its own copy of chunk
  text because `snippet` needs the values. It can always be rebuilt from `text_chunks`
  and `documents`, and `rebuild()` does that.
- **No FTS triggers.** Metadata text is generated in Kotlin, which a SQL trigger cannot
  do, so `DocumentIndexer` is called by the repositories and the processing worker after
  every change to searchable content. A soft deleted document leaves the index.
- **One row per chunk plus metadata rows.** Ranking is per index row, so a document can
  match through several chunks or its title. The repository collapses rows to one result
  per document over a bounded ordered window, and the SQL order is the visible order.
- **Quoted terms only.** The parser never passes user text into SQL syntax; every term
  is quoted, every value is bound, and the supported syntax is phrase, prefix, exclusion
  and implicit AND. A rejection is a message, not a database error.
- **Keyset pagination.** The cursor is `(score, rowid)` and the query asks for rows after
  it, so no `OFFSET` scan grows with the result count. A document can repeat across a
  page boundary through a different chunk and is deduplicated in the ViewModel.
- **History is text only.** It stores the query and a normalized form so a repeat moves
  to the front, and it stores no result, snippet or document id.
- **Room stays at 2.7.1.** Room 2.8.5 crashes its KSP processor under Kotlin 2.0.20 and
  KSP 1.0.25, so upgrading Room is a separate task, not part of this milestone.

## Timeline decisions

- **Aggregation is a read model.** `events` keeps one row per document event. The
  aggregator merges rows by category, local day, local time and normalized title over a
  bounded query window, so a re-run cannot duplicate an event, an edit to one document
  cannot rewrite another, and two documents that disagree about a date stay two rows.
- **Dates stay civil dates.** `EventTiming` has date only, timed, duration and uncertain
  shapes. A date only event is stored as a local civil date and is never turned into a
  UTC midnight instant, and a timed event records its zone.
- **Event links are explicit.** `event_documents` records every document that supports
  an event with its role and evidence span, written by the intelligence publisher in the
  same transaction as the event, and cascading on delete.
- **Reminders are persisted intent, not delivery.** The `reminders` table records
  `SCHEDULED`, `DELIVERED`, `CANCELLED` or `FAILED`, and a row becomes `SCHEDULED` only
  after WorkManager accepts the unique work. Without notification permission the rows
  stay `SCHEDULED` and are reconciled when permission arrives, so the app never claims
  the OS accepted something it did not.
- **WorkManager, not exact alarms.** Unique work named `keepsake.reminder.<id>` with a
  per event tag, a six hour grace period for a late trigger, and reconciliation at
  startup and on boot, time change, time zone change and package replacement.
- **Policy defaults live in code.** `reminder_policies` stores only a per category
  override, so changing a default reaches every category the user did not edit.
  Appointments lead by one day and on the day; other deadlines by 30, 14, 7 and 1 days
  at 09:00 local. A timed event fires at its own time of day and a past trigger is never
  planned.
- **Notifications hide details by default.** `ReminderVisibility` reads
  `NotificationPreferences`, the collapsed text only says a reminder is due, and the
  pending intent is immutable and explicit.

## Search limitations

1. Ranking is BM25 only. There is no recency boost, personalization or semantic search.
2. A document edited between two pages can shift its score, so a page boundary can skip
   or repeat a row. Repeats are removed; a skip is possible.
3. Metadata is one generated searchable line. Tags, people and dates are searchable as
   words, not as structured filterable fields.
4. Prefix indexes exist for two and three characters only.
5. Index maintenance runs on the calling coroutine, so a large import or edit pays for
   its own indexing. There is no separate index queue.
6. No emulator was available for this milestone. The search UI and the detail highlight
   are covered by Robolectric Compose tests and a debug build, not by an on-device run.
7. The bundled SQLite library adds several megabytes to the APK.

## Persistence decisions

- **Schema replaced in place.** The pre-release scaffold database was still version 1
  and no build had shipped it, so the schema was replaced at version 1 rather than
  adding migrations for tables no user has. `fallbackToDestructiveMigration` is gone:
  a breaking change now needs a real migration. A development device keeps the old
  file, so uninstall the app before installing this build.
- **ERD names win.** Where `docs/05-database-erd.md` and the early notes disagreed, the
  ERD names are kept and mapped at the entity boundary: `name` is the original file
  name, `type` is `DocType`, `state` is `IngestState`. `title` is added as the user
  facing title and defaults to the file name.
- **Chunk columns.** `seq`, `page`, `text`, `charStart` and `charEnd` from the ERD
  became `chunkIndex`, `pageNumber`, `content`, `startOffset` and `endOffset`,
  which say what they mean without a comment.
- **Sync metadata everywhere.** Mutable rows carry `updatedAt`, `version` and
  `syncStatus`, and deletes are tombstones. `sync_operations` is a real outbox
  table, so phase two sync has somewhere to drain from without touching domain code.
- **Uniqueness and indexes.** Unique indexes cover the natural keys (document id plus
  version number, document id plus chunk order, entity kind plus normalized name, tag
  name). The content hash index is deliberately non-unique because deduplication is a
  repository rule, so a tombstoned document cannot block a fresh import.
- **Schema export is git ignored.** Room writes JSON to `android/core/database/schemas`.
  The generated file is large, so it stays out of the repository, and the version plus
  the migration registry are the reviewable source of truth.
- **DI and seams.** `DatabaseModule` owns the database instance and every repository.
  Domain code depends only on `:domain` interfaces, so domain tests use fakes and
  Room tests use in-memory databases.

## Library decisions

- **Categories are the type filter.** `DocType` is the only category the schema
  stores, so the category chips and the type filter are one dimension. File format
  and type mean the same thing here, which is stated in the filter dialog.
- **Pagination is a growing query, not Paging 3.** The project has no Paging 3
  dependency, so the view model keeps a visible row count and asks the database for
  one more page at a time. Sorting and filtering therefore stay in SQL.
- **Sorting is SQL.** Each order is a `CASE` expression inside the page query, so
  the screen never sorts what it received and a large library costs one page.
- **Search is `LIKE` for now.** The escaped pattern is honest about version 1 having
  no FTS index. The search milestone replaces the scan, not the query object.
- **Tags stay off the rows.** A row shows type, size, date, name and processing
  state; tags appear on the document detail, which is where the tag repository is
  already observed.
- **One state object per screen.** `LibraryUiState` holds documents, total, query,
  view mode and selection, and `LibraryUiEvent` carries outcomes that must be shown
  once. Compose reads a single immutable value.

## Document intelligence decisions

- **Pure domain engine.** Classification, extraction, validation, events and entity
  recognition live in `:domain` with no Android dependency. Room mapping and
  publication live in `:core:database`, so the same engine can run in a JVM test.
- **Evidence or nothing.** A field keeps its exact text, a normalized value, the page,
  chunk id, offsets and the source line. If the span cannot be mapped the field is
  UNVERIFIED and the screen says so; no offset is invented.
- **Confidence is a category.** HIGH, MEDIUM, LOW and UNVERIFIED follow fixed rules,
  not a calibrated probability. Category HIGH additionally needs a score of at least
  8, a margin of at least 4 and two signals. A provider result is capped at MEDIUM and
  always requires review.
- **Money and dates.** Amounts use BigDecimal and reject more than two decimals. Date
  only values stay `LocalDate`; ambiguous numeric dates such as `04/05/2026` are marked
  for review and parsed day first only as a fallback.
- **No entity merging by similarity.** A normalized exact name and kind is reused from
  the existing `entities` table. Similar names create separate records, and no second
  entity representation was added.
- **Atomic publication.** One transaction deletes machine fields and events, rebuilds
  document entity links and writes the analysis and a run row. Rows with a user review
  status are kept and a colliding machine field is skipped, so confirming a value and
  reprocessing does not lose the confirmation.
- **Failures keep history.** A failed analysis appends an `extraction_runs` row with a
  stable error code and leaves the previous published result untouched.

## Document intelligence limitations

1. Classification and extraction are deterministic heuristics. There is no trained or
   downloaded model, and the provider seam is not connected to a provider.
2. Entity evidence is not persisted per entity. Entities keep a canonical name, a
   mention count and confidence; field and event evidence is stored per row.
3. The intelligence section lists values and supports review, but it has no filter,
   search or grouped amount view.
4. Validation covers date order, amount consistency, completeness and duplicate
   values. Cross field rules beyond those categories are not implemented.
5. Analysis runs on the device after text extraction. A very large document increases
   the worker duration because no incremental or background-only analysis queue exists.

## Ingestion decisions

- **No schema change.** The version 1 tables already carry the content hash, private
  path, type, state and processing job the pipeline needs, so the schema stays at
  version 1 and DATABASE.md documents the fields instead of adding columns.
- **Content wins over names.** `FileSignature` reads only the leading bytes and picks
  the extension, so a renamed executable with a PDF name is rejected. A declared MIME
  type that contradicts the bytes is rejected too.
- **Deduplication is by SHA-256.** The hash is computed during the copy and compared
  under one mutex with the insert, so concurrent imports of the same bytes produce one
  document and one file. A tombstoned document does not block a reimport.
- **Failure order is explicit.** A duplicate or failed insert deletes the staged or
  promoted copy before the result returns, so no orphan file or record survives a
  recoverable failure.
- **Work is a thin adapter.** The worker reads only the document id, delegates to
  `ValidateIngestedDocument` and maps the shared attempt policy to success, retry or
  failure. It is idempotent because a finished job is not validated again.
- **One import flow.** The library, the home quick action and shared intents all end
  in the same `ImportViewModel` and engine. The home action only opens the library
  with the picker requested.

## Ingestion limitations

1. Only PDF, PNG and JPEG are accepted. DOCX, XLSX, PPTX, TXT, Markdown and CSV have
   `DocType` values but no importer yet.
2. The worker validates storage integrity only. OCR, text extraction, chunking and
   embedding arrive with later milestones.
3. There is no physical delete of a document file yet. Soft delete tombstones the
   record and the file stays in private storage until a cleanup milestone owns it.
4. Share intents that arrive while the activity is already running are queued but do
   not navigate to the library.
5. The import limit is a fixed 100 MiB per app build. It is configurable in
   `ImportRules` but there is no settings screen.

## Library limitations

1. The library shows a page at a time; there is no windowed list that keeps scroll
   position across a query change.
2. Search is a substring match on the title and file name. Extracted text is not
   searched until the FTS index lands.
3. Importing, OCR, text extraction and cloud sync are out of scope for this
   milestone and are not simulated in the interface.

## Design system decisions (M2)

- **Module.** The design system stays in `:core:ui`, the module named by
  `docs/03-android-architecture.md`. No parallel `core:designsystem` module exists.
- **Theme strategy.** `KeepsakeTheme(darkTheme = null)` follows the system setting.
  Passing `true` or `false` forces a theme. The app root owns the theme; components
  and the scaffold do not wrap content in a second `KeepsakeTheme`.
- **Semantic colors.** Material roles cover the common cases. Tokens without a
  Material role (success, warning, info, disabled, selected, focus, border, text
  tiers) live in `KeepsakeSemanticColors` and are read through `KeepsakeTheme.colors`.
- **Contrast.** The muted bronze is a fill (`accent`); interactive primary uses the
  darker `accentText` value. Light secondary text was darkened from `#777870` to
  `#676860`. Unit tests enforce AA contrast for the primary text and semantic pairs.
- **Spacing, shape, and elevation.** Spacing follows a 4dp scale from 4dp to 48dp.
  Corner radii are 4dp, 6dp, 8dp, 12dp, and 16dp plus a pill radius. Elevation tokens
  stay low (0dp to 3dp) so hierarchy comes from spacing and borders.
- **Typography.** One system sans family with display, headline, title, body, label,
  and caption styles. Values use `sp`, so system font scaling applies.
- **Icons.** Material Icons Extended is the only icon source, exposed through
  `KeepsakeIcons`. Navigation uses outlined glyphs at rest and filled glyphs when
  selected.
- **Components.** Components are stateless apart from transient visual state. Click
  handling, selection, and visibility are caller-owned. Every component supports
  light and dark themes, has a sensible default, and exposes accessibility semantics.
- **Navigation.** Five primary destinations: Home, Library, Search, Timeline, and
  Assistant. `KeepsakeDestinations.primary` holds the labels and icon pairs.
- **Showcase.** `DesignSystemShowcase` is an internal developer screen, currently
  wired into `MainActivity` for review. It is not a product screen.

## Application shell decisions

- **Navigation.** Navigation Compose 2.8.5 with `@Serializable` route objects in
  `Routes.kt` and a `TopDestination` catalog that pairs each route with a label
  and its outlined and filled icons. `KeepsakeNavHost` maps the current
  back stack entry to a tab and owns the `NavHost`; screen composables stay out
  of the catalog.
- **Tab switching.** Selecting a tab pops back to the graph start destination with
  `saveState = true`, uses `launchSingleTop`, and restores state on return, so
  revisits keep their scroll position and duplicate entries are avoided. System
  back returns to the start destination (Home) and then leaves the app.
- **Shell.** `KeepsakeShell` composes `KeepsakeScaffold`, a brand top bar, the
  bottom navigation, and a padded content container. It takes the selected
  destination and a callback, so it holds no navigation state or feature logic.
- **Edge to edge.** `MainActivity` calls `enableEdgeToEdge()` and the Material 3
  scaffold applies system bar insets to the top and bottom bars and content.
- **Home.** `HomeScreen` is stateless and reads an immutable `HomeUiState` from
  `HomeEntry`, which collects `HomeViewModel.uiState` with
  `collectAsStateWithLifecycle`. Quick actions: Search is live, while Import and
  Capture are disabled and labelled "Coming soon" because capture does not exist
  yet. Recent activity and the overview render empty states and neutral zeros;
  no documents or analytics are fabricated.
- **Destinations.** Library, Search, Timeline, and Assistant share
  `PlaceholderScreen`, which states each purpose and renders an empty state.

## Current project structure

    android/
      app/                          application shell, MainActivity, Hilt
      core/common/                  Result, Ulid
      core/model/                   shared data types (Document, Chunk, Entity, ...)
      core/ui/                      Compose design system, UiState, StateRenderer
      core/database/                Room entities, DAOs, FTS5
      core/local/                   KeyProvider (Keystore)
      core/network/                 Retrofit + OkHttp
      domain/                       repository interfaces
      features/{ingest,search,answer,graph,library,sync}/

    backend/
      server/common/                ApiError (pure JVM error model)
      server/domain/                Doc
      server/ingest/                (stub, M3+)
      server/sync/                  (stub, M11+)
      server/persistence/           (stub, M9+)
      server/security/             SecurityConfig (Spring Security)
      server/api/                  HealthController, GlobalExceptionHandler,
                                   ProblemDetails, ProblemDetailsTest
      server/app/                  application entry point, Flyway, config,
                                   logback, ApplicationContextTest (Testcontainers)

    infrastructure/
      docker-compose.yml            PostgreSQL + pgvector
      README.md

    docs/
      00-12                         engineering blueprint

## Technology versions

| Item | Version |
|---|---|
| Kotlin | 2.0.20 |
| KSP | 2.0.20-1.0.25 |
| Android SDK (compile/target) | 37 |
| Android SDK (min) | 29 |
| Android Gradle Plugin | 8.7.3 |
| Jetpack Compose BOM | 2024.12.01 |
| Hilt | 2.53.1 (via KSP) |
| Room | 2.7.1 |
| SQLite (bundled driver) | 3.46.0 via androidx.sqlite 2.5.1 |
| Spring Boot | 3.4.1 |
| Kotlin (backend) | 2.0.21 |
| PostgreSQL | 16 |
| pgvector (image only) | 0.1.6 |
| Flyway | 10.20.1 |
| springdoc OpenAPI | 2.7.0 |
| Gradle (backend) | 9.0.0 |
| Gradle (Android) | 8.14 |
| Target JDK | 17 |
| Backend runtime image | Java 21 |

## Build verification results

### Backend

- **Compile: PASS.** `gradle :server:app:assemble` builds the bootJar on Temurin JDK 17.
- **Unit tests: PASS.** `:server:api:test` and `:server:app:test` run. The `:server:app`
  DB test skips cleanly when Docker is absent. `tools/run-tests.ps1 -Suite backend` exits 0.

### Android

- **Unit tests: PASS on JDK 17.** `gradlew :app:testDebugUnitTest` is green: 5 tests,
  0 failures. Hilt and Room both run through KSP (Hilt was migrated from kapt to KSP
  because kapt does not support Kotlin 2.0+). The host's SDK platform folder
  `android-37.0` was normalized to `android-37` (folder copy plus patched
  `package.xml`) so AGP can resolve it. The AAR metadata check task is excluded from
  test runs via `-x checkDebugAarMetadata -x checkReleaseAarMetadata`.
- **App shell tests: PASS on JDK 17.** `gradlew :app:testDebugUnitTest` runs 31
  tests with 0 failures: navigation catalog, shell selected state and tab taps,
  navigation host tab switching and back handling, home header, quick action
  states, activity empty state and rows, overview zeros, screen rendering in
  light and dark, and the shared placeholder.
- **Design system tests: PASS on JDK 17.** `gradlew :core:ui:testDebugUnitTest`
  runs 16 tests with 0 failures: token consistency, light and dark contrast, and
  Robolectric Compose tests for selection, click, dialog, search, text field,
  navigation, and theme switching. Compose tests use `createComposeRule` with
  `AndroidJUnit4` and `robolectric.properties` pinned to SDK 34.
- **Debug build: PASS on JDK 17.** `gradlew :app:assembleDebug` succeeds with
  `-x checkDebugAarMetadata -x checkReleaseAarMetadata` because of the host SDK
  folder naming issue above.
- **Visual verification: PASS for the application shell.** The app was installed on the
  `Medium_Phone_API_37.0` AVD. All five destinations, tab switching, the home
  screen, and system back were checked in light theme, and the home screen was
  checked in dark theme. No overflow, clipping, or system bar overlap appeared.
  The design system showcase pass was not re-run.
- **Persistence tests: PASS on JDK 17.** `:core:database` runs 55 tests, `:domain` 8,
  `:core:model` 9 and `:app` 31, all with 0 failures. They cover DAO queries, cascade
  deletes, unique constraints, repository mapping, use cases and the docs guard.
- **Debug build: PASS on JDK 17.** `gradlew :app:assembleDebug` succeeds with the AAR
  metadata excludes recorded above.
- **Install and launch: PASS for local persistence.** The app was uninstalled, because the
  version 1 schema changed, then installed on `Medium_Phone_API_37.0`. `MainActivity`
  resumed with no crash in logcat.

### Known host limitations

1. **JDK 17/21 required.** The system default JDK is Java 25, which AGP 8.7.3 and Kotlin
   2.0.20 reject. A full Temurin 17 install now exists at
   `C:\Program Files\Eclipse Adoptium\jdk-17.0.21.9-hotspot` and is used by
   `tools/run-tests.ps1`.
2. **Android SDK platform naming.** The installed platform folder was `android-37.0`;
   AGP expects `android-37`. A copy of the folder was created and its `package.xml`
   patched so both names resolve. A clean SDK Manager install of the platform would
   normalize this permanently.
3. **FTS5 needs the bundled driver.** The platform SQLite build has no FTS5, so the
   app ships `androidx.sqlite:sqlite-bundled` and `SearchIndexSchema` owns the virtual
   table DDL. Room still cannot describe an FTS5 table as an entity.
4. **No Docker installed.** The Testcontainers-based Postgres integration test skips
   cleanly; the compose file in `infrastructure/` is valid but not executed here.
5. The `tools/` directory (portable JDK 17, Gradle 9.0.0, and `run-tests.ps1`) is
   local-only and is not committed.
6. **Unsupported compile SDK warning suppressed.** AGP 8.7.3 only understands SDK
   levels below 37. `android.suppressUnsupportedCompileSdk=37` keeps the warning out
   of builds while the host SDK platform is normalized. Remove it after upgrading AGP.

## Timeline limitations

1. There is no emulator or device on this host. Notification delivery, reboot, time
   zone change and permission revocation are covered by unit tests over the WorkManager
   test harness, the worker and the receiver, not by an on device run.
2. An aggregate event has no stable id, so a reminder always belongs to the canonical
   event row that produced it.
3. There is no recurrence rule. A monthly obligation needs a new event each month.
4. There is no external calendar integration in either direction.
5. Reminder leads are whole days. Hour level precision is not offered.
6. A notification only opens the event. There is no inline complete action.
7. Reconciliation runs at startup and on platform broadcasts, not continuously.

## Delivery status

The planned milestones are complete on Android and the backend. Limitations are
recorded in the sections above and in the feature guides under `docs/`.

## Search verification

- **Domain tests: PASS on JDK 17.** `:domain:testDebugUnitTest` runs 303 tests, 0
  failures, including the parser, snippet parser, filter, request and use case suites.
- **Database tests: PASS on JDK 17.** `:core:database` runs 173 tests, 0 failures,
  including FTS creation, writing, ranking, filters, keyset pagination, history,
  maintenance, migrations 7 to 8 and 8 to 9, and the benchmark.
- **Search feature tests: PASS on JDK 17.** `:features:search` runs 16 tests, 0
  failures, covering the ViewModel and Robolectric Compose screen tests.
- **Library tests: PASS on JDK 17.** `:features:library` runs 49 tests, 0 failures,
  including the new match range suite.
- **Debug build: PASS on JDK 17.** `:app:assembleDebug` succeeds with the AAR metadata
  excludes recorded above.
- **Benchmark, host JVM with bundled SQLite:** 1,000 documents and 3,000 chunks
  produced 6,000 records in 1,349 ms; 20 mixed queries averaged 6 ms; 20 keyset pages
  took 77 ms; a rebuild took 1,308 ms.
- **Not verified on a device.** No emulator was available, so search was not tapped
  through on a phone and the benchmark is a host number.

## Persistence limitations

1. **No migration from the scaffold schema.** Version 1 was replaced in place, so a
   development database file from an earlier build cannot be opened and the app is
   uninstalled instead. This is safe only because no build shipped user data.
2. **Exported schema JSON is local.** `android/core/database/schemas` is git ignored,
   so the version number and the migration registry carry the review burden. A
   published build should commit the JSON for migration tests.
3. **No full-text search and no embeddings yet.** `text_chunks` stores text and the
   model name only, and FTS5 arrives with the search milestone.
4. **Device coverage.** Persistence was checked with Robolectric tests and one phone
   AVD launch. Large corpus performance and a real device database were not measured.

## Application shell limitations

1. **Device coverage.** Visual checks ran on one phone AVD only. Small screens,
   tablets, landscape, and maximum font scaling were not exercised on a device.
2. **Home navigation in tests.** `HomeEntry` resolves its ViewModel through Hilt.
   The navigation host tests start on Library so they can run under Robolectric
   without a Hilt test application; home rendering is tested stateless instead.
3. **Quick actions.** Import and Capture are intentionally disabled until the
   capture milestone; the settings action is likewise marked coming soon.

## Knowledge graph verification

- **Domain tests: PASS on JDK 17.** `:domain:testDebugUnitTest` runs 390 tests, 0
  failures, including the graph model, traversal, extraction, resolution, profile,
  related document and layout suites.
- **Database tests: PASS on JDK 17.** `:core:database:testDebugUnitTest` runs 221 tests,
  0 failures, including the graph DAOs, the 10 to 11 migration, repository reads,
  editor writes, merge and undo, publisher preservation and the graph benchmark.
- **Graph feature tests: PASS on JDK 17.** `:features:graph:testDebugUnitTest` runs 12
  tests, 0 failures, covering the ViewModel and Robolectric Compose screen.
- **Library tests: PASS on JDK 17.** `:features:library:testDebugUnitTest` runs 49
  tests, 0 failures, including the document detail action.
- **App tests: PASS on JDK 17.** `:app:testDebugUnitTest` runs 32 tests, 0 failures,
  including the new graph navigation route.
- **Debug build: PASS on JDK 17.** `:app:assembleDebug` succeeds.
- **Benchmark, host JVM with bundled SQLite:** 500 documents, 300 entities and 1,800
  stored edges gave 500 node lookups in 446 ms, 100 direct edge reads in 57 ms, 20
  bounded depth 3 traversals in 257 ms, 20 related document reads in 925 ms and 20
  layouts in 2 ms.
- **Not verified on a device.** No emulator was available, so the canvas was not tapped
  through and the benchmark is a host number.

## Synchronization verification

- **Backend build: PASS on JDK 17 with embedded PostgreSQL.**
  `./gradlew build` completes, including Flyway V1 to V5, Hibernate validation, the
  domain and API suites and the embedded PostgreSQL sync integration tests. Docker is
  not installed, so the Testcontainers context test skips as before.
- **Android build: PASS on JDK 17.** `:core:database:testDebugUnitTest`,
  `:core:network:testDebugUnitTest`, `:features:sync:testDebugUnitTest`,
  `:app:testDebugUnitTest` and `:app:assembleDebug` all succeed.
- **Protocol tests.** Push is idempotent and pull returns the change, a stale update
  returns a conflict with both payloads, a delete propagates a tombstone, payload size
  limits reject an oversized value, and one failed operation does not fail its
  neighbour.
- **Android tests.** Migration 11 to 12 adds state, conflict and device tables.
  Migration 12 to 13 backfills sync identities. Outbox ordering, retry state,
  coalescing, document capture, push acceptance, conflict storage, pull create and
  delete, cursor persistence, conflict resolution, worker retry policy and unique
  WorkManager registration are covered.
- **Not verified on a device.** No emulator is available. The sync screen was not
  viewed, manual sync was not tapped on a phone, and no real two device run happened.

## Synchronization limitations

1. **Documents only on Android.** Entity, event and relationship sync exists on the
   backend and in the wire models, but the Android recorder and pull application only
   handle documents. A full corpus sync needs the other three handlers.
2. **In memory tokens.** The token store is still in memory and there is no login UI in
   this milestone, so sync cannot be exercised across an app restart from the phone.
3. **No merged editor.** `resolveMerged` exists, but the screen offers only keep local
   and keep server.
4. **No tombstone collection.** Tombstones are retained indefinitely. Safe collection
   needs device acknowledgement.
5. **No performance measurement.** No benchmark was run for push, pull, initial sync or
   outbox drain. No number is claimed.
6. **Several commits exceed 99 lines.** The permanent rule is enforced by review, not a
   hook. The repository history contains the exceptions and they are not rewritten.

## Knowledge graph limitations

1. **No device run.** The canvas, touch targets, frame time and the relationship
   actions were verified by Robolectric Compose tests and a debug build only.
2. **Rule based extraction only.** Only the relationship types named in
   `RelationshipExtraction` are produced; there is no model, no learning and no
   general relation extraction.
3. **Related documents are recomputed.** The bounded explanation search is the slowest
   read in the benchmark and has no cache.
4. **Polymorphic endpoints cannot use a foreign key.** Integrity depends on the
   publisher, the delete hook, the unique triple index and the integrity report, not on
   a database constraint.
5. **Layout density.** The deterministic layout is readable at the default caps but a
   dense neighbourhood is crowded, so the accessible list is the complete view.
6. **Local only.** Relationships, aliases, merges and audits are not synced or shared.
7. **Search uses the graph as a filter only.** There is no ranking by graph distance
   and no graph wide query language.
## Intelligent assistant

- **Completed on branch `feature/intelligent-assistant`.** Grounded natural language
  assistant over local documents with typed query understanding, explicit retrieval
  planning, structured evidence, FTS keyword search, versioned hashing embeddings,
  graph and timeline evidence, conflict detection, deterministic grounded answers,
  citation validation, conversation persistence, streaming events, optional provider
  seam, privacy controls, Compose UI and navigation wiring.
- **Room schema.** Version 17 adds assistant conversation, message, citation,
  feedback, execution, policy and embedding tables with migrations 15 to 16 and
  16 to 17 and migration and DAO tests.
- **Tests observed.** Android targeted suites passed: domain assistant 80 tests,
  features answer 11 tests, database assistant and indexer 12 tests, search suites
  passed, full app unit tests 33 tests passed, `:app:assembleDebug` passed. Backend
  `./gradlew test` passed with 407 tests and 2 skipped; `./gradlew build` passed.
  Database and app test tasks used exclusions for the local AAR metadata compileSdk
  mismatch in this environment.
- **Evaluation observed.** Synthetic five case corpus measured answer correctness
  1.0, evidence recall 1.0, citation precision 1.0, unsupported claim rate 0.0,
  conflict detection accuracy 1.0, follow up resolution accuracy 1.0 and about
  17 ms average pipeline latency in the latest run. These numbers describe only the
  synthetic corpus and are not a claim about real document accuracy.
- **Emulator check.** The debug APK ran on headless `Medium_Phone_API_37.0`. A
  synthetic PDF was imported, a question returned a grounded answer with one
  citation, the evidence panel opened the cited document detail, Chats kept the
  conversation after force stop, and the privacy settings panel rendered. Logcat
  showed no crash. This covers one emulator and one synthetic file, not a physical
  phone or large files.
- **Known limits.** Synthetic evaluation covers five cases only. Local semantic
  retrieval uses lightweight hashing embeddings. Remote provider tests use fake
  providers only. Assistant history stays on the device. Privacy and provider guards
  use deterministic checks, not a formal security audit. Latency was measured only
  in the JVM evaluation.
- **Rule exceptions.** Eight commits exceed 99 changed lines and history was not
  rewritten: `6d84bac0` (104 lines), `eaa74f0a` (100), `d7fec868` (101),
  `be1bdace` (104), `46a475f4` (170), `80eb095a` (227), `2b36f392` (102) and
  `d0f7841d` (101).


## Automation engine milestone

- **Delivered.** Typed domain events and normalizer, rule models, validators, matcher,
  templates, deterministic schedule calculation, reminder lifecycle, notification
  privacy and delivery policy, workflow state machine with retry and audit, planner,
  engine, manager, and assistant suggestion bridge on Android and backend. Android Room
  version 18 persistence, WorkManager worker, notification channel, Compose automation
  screen, and home entry. Backend Flyway migration V7, JDBC stores, REST controllers,
  scheduled job, service wiring, and embedded PostgreSQL integration test.
- **Checks observed.** Focused Android domain tests passed 53 tests. Focused backend
  domain tests passed 27, persistence tests passed 5, API tests passed, and app job and
  automation API integration tests passed. Android database migration and Room store
  tests passed. Android automation UI test and notification test passed.
- **Not checked.** No full Android debug build or install was run in this milestone.
  No physical device or emulator run was done for the automation screen or worker.
- **Known limits.** Notification delivery is best effort through WorkManager and is not
  an exact alarm. Assistant suggestions are produced by the domain bridge from verified
  evidence and wait for approval; the assistant screen does not yet create them
  directly. Backend notification dispatch marks records dispatched without claiming
  delivery.

## Security and privacy architecture (prompt 19)

- Authentication: access tokens carry an audience and session id. A session guard checks
  session and account state on every authenticated request. Refresh tokens rotate
  atomically; reuse or an invalid token revokes the whole session.
- Sessions: device context is stored at login. Users can list sessions, revoke one session
  or revoke all sessions. Logout revokes the session.
- Audit: `security_audit_events` is append only with a database trigger. Login, refresh,
  reuse rejection, logout, session revocation, document read and delete, export and
  account deletion are audited.
- Storage: object encryption uses a versioned key ring with a primary key id and previous
  keys configured from the environment. Unknown key ids fail closed.
- Export and deletion: account metadata export and physical account deletion endpoints are
  authenticated and audited. Deletion removes owned object files before database rows.
- Android: tokens are encrypted with an Android Keystore AES-256-GCM key and stored in
  private preferences. Backup and device transfer are disabled. The main window sets
  FLAG_SECURE.
- API hardening: security headers, request size limits, fixed error messages and the
  audience check are in place.
- Documentation: threat model, encryption, key management, authentication, authorization,
  Android security, API security, privacy, retention, export and deletion, audit, AI
  privacy, backup and recovery, incident response, dependency security and the security
  engineering report are in `docs/` and `SECURITY_ENGINEERING_REPORT.md`.

### Security decisions

- Reuse the existing Spring Security JWT and Argon2id stack. No second auth system.
- Store only refresh token hashes. Bind tokens to a database session.
- Keep one global storage key ring. Per account keys and key derivation are not built.
- Export metadata synchronously within a bound. Binaries and conversations are excluded.
- Encrypt Android tokens with Keystore. Do not add a second token store library.

### Security verification

- Backend `./gradlew build` passed after the final code commit.
- Android app debug build, full app unit tests, core database tests and core network tests
  passed on this host with the AAR metadata check exclusions described below. The stale
  `HomeQuickActionsTest` was updated to the four implemented tiles.
- `scripts/check_dependency_hygiene.sh` passed.
- `BackupRestoreIntegrationTest` passed with embedded PostgreSQL 14.15 and matching
  PostgreSQL 14.15 `pg_dump` and `pg_restore`: database dump, object storage copy, restore
  into a new server with a rotated key ring, login, document read, binary download and
  audit row checks. This is a synthetic test, not a deployment restore.
- `:app:connectedDebugAndroidTest` passed 2 of 2 tests on the headless
  `Medium_Phone_API_37.0` emulator: Keystore token encryption and disabled backup. No
  physical device test exists.

### Security limitations

- PostgreSQL row level security is not implemented. `deploy/postgres/least_privilege.sql`
  prepares a least privilege `keepsake_app` role but the server is not switched to it.
- Android Room data is not encrypted with a separate application key.
- Uploaded documents pass a ClamAV INSTREAM scan before publish. Production requires
  scanner config and fails closed. No parser sandbox exists.
- Backup and restore scripts, checksums, retention and a systemd timer config exist. The
  timer is not installed or run here. No live point in time recovery or deployment
  restore was run.
- Secret scanning runs as a repository script and CI step. No CVE scanner, dependency
  lockfile or container scan exists.
- Password reset exists with a local outbox notifier. No real email delivery, MFA,
  account recovery, OIDC provider or Android session management UI exists.
- Audit covers uploads, downloads, session listing and self service export. A daily
  retention job purges rows older than 365 days by default with a 30 day minimum.
  Key rotation and some security setting changes are not audited.
- Rooted or compromised devices are not fully protected.

## Prompt 20 production readiness pass

Date: 2026-12-21. Branch: `prompt-20-production-readiness`. Nothing was pushed.

- Added public liveness and database readiness endpoints with no failure detail.
  Readiness returns 503 when the database check fails.
- Added graceful shutdown, pool timeouts, health probe settings and a static config
  check. Fixed a duplicate YAML key found by the full backend build.
- Extended logs with service, trace, operation and outcome fields and added a rolling
  JSON log policy.
- Added a production compose template, an environment example with empty secrets,
  static checks and a readiness container health check.
- Added external Android release signing and version inputs, fixed R8 optional PDFBox
  handling and a lint false positive, added adaptive launcher icons and a strict
  release network security config.
- Extended CI with all Android module tests, lint, release build and config checks.
  Added a manual release workflow with optional protected signing and SHA-256 files.
- Added operations, release, monitoring, alerting, performance, API compatibility,
  disaster recovery, Android release and Play Store guides and updated README.
- Integration gap report: `docs/INTEGRATION_GAP_REPORT.md`.
- Final report and verdict: `docs/FINAL_ENGINEERING_REPORT.md`.

### Observed checks

- `cd backend && ./gradlew build --console=plain`: BUILD SUCCESSFUL.
- Backend test result files: 145 files, 509 tests, 0 failures, 3 skipped.
- Android `testDebugUnitTest` plus lint, debug, release and bundle tasks: BUILD
  SUCCESSFUL with AAR metadata exclusions. 545 result files, 1,571 tests, 0 failures.
- All `scripts/test_*.sh`, dependency hygiene, secret scan and container hardening
  checks passed on this host.
- Release APK and AAB built locally. Unsigned APK is about 62 MB; AAB is about 34 MB.
- A temporary test keystore produced a V2 signed APK and `apksigner verify` passed.
  The test key was removed. The final artifact is unsigned because no real key exists.
- No Docker daemon, device, emulator, live backend, Play Console or scanner was used.
- Known blockers: no Android login or onboarding UI, document only Android sync,
  inactive row level security and least privilege database role, placeholder release
  API URL, no real email, MFA or OIDC, and no full acceptance run on a device.
