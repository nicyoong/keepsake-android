# Keepsake — Android Architecture (Kotlin, Jetpack Compose, Clean Architecture)

## 1. Goals & principles

- **Clean Architecture + MVVM + Hilt**, exactly as required.
- Android and backend responsibilities stay separate (the app has a **local-first** data
  layer; the network/data source is optional and isolated behind a repository interface).
- Business rules (extraction orchestration, ranking, grounding, sync state machine) live in
  **domain**, with **no Android/Jetpack imports** so they are JVM-testable (JUnit 5).
- Dependency rule enforced by module boundaries: `presentation → domain ← data`.

## 2. Module layout (Gradle multi-module)

```
keepsake-android/
  settings.gradle.kts            # includes all modules
  build-logic/                   # convention plugins (android, kotlin, hilt, compose, ktlint)
  :app                           # application shell: application class, nav graph, manifest, theme
  :core:ui                       # Compose design system (Material 3), shared composables, theme, state helpers
  :core:database                 # Room entities/DAOs, FTS5, AppDatabase
  :core:network                  # Retrofit + OkHttp + Ktor clients, E2E crypto, DTOs (server variant)
  :core:local                    # on-device storage repos (document store, vector store, keychain/keystore)
  :core:common                   # result types, ids, hashing, time, logging, error model (pure JVM)
  :core:model                    # shared Kotlin data models (Document, Chunk, Entity, Span, Citation, Answer)
  :domain                        # use-cases + repository interfaces + rules (pure JVM, no Android)
  :features:ingest              # presentation + viewmodels for import
  :features:search             # presentation + viewmodels for search
  :features:answer             # presentation + viewmodels for cited answers
  :features:graph              # presentation + viewmodels for relationship discovery
  :features:library            # presentation + viewmodels for corpus browse
  :features:sync               # presentation + viewmodels for optional sync
```

> A single-developer note: the module count is intentional but **modest** — each `core:*`
> is a small leaf module; `domain` has zero Android deps. This keeps dependency cycles
> impossible and lets business logic be unit-tested on plain JUnit 5 without Robolectric.

## 3. Layer responsibilities

| Layer | Module(s) | Responsibility | Depends on |
|---|---|---|---|
| Presentation | `:features:*`, `:core:ui`, `:app` | Compose UI, navigation, state rendering, user intents | domain, core:ui |
| ViewModel | `:features:*` | Hold a `StateFlow` of UI state; map use-case results to UI states; **no** Android/DB logic | domain |
| Use-cases | `:domain` | Orchestrate one capability (`ImportDocument`, `SearchCorpus`, `GroundedAnswer`, `FindRelated`) | repository interfaces |
| Repository | `:domain` (interfaces), `:core:*` (impls) | Data access + sync state machine | core:data sources |
| Data sources | `:core:database`, `:core:local`, `:core:network` | Room/FTS, vector store, keychain, HTTP | — |
| Models | `:core:model`, `:core:common` | Plain data types + shared primitives | — |

## 4. Package & naming conventions (source of truth)

```
com.keepsake.app                     # :app
com.keepsake.core.ui                 # design system
com.keepsake.core.database           # Room
com.keepsake.core.network            # server data source
com.keepsake.core.local              # on-device storage data sources
com.keepsake.core.common             # pure primitives
com.keepsake.core.model              # shared models
com.keepsake.domain                  # use-cases + repository interfaces
com.keepsake.domain.model           # (re-exported) shared types
com.keepsake.feature.<name>         # :features:<name>
```

- **Naming**: `PascalCase` types; `camelCase` members; use-case classes are **imperative
  verbs** (`SearchCorpus`, not `SearchCorpusUseCase`); repository interfaces are
  `DocumentRepository`, `SearchRepository`, `AnswerRepository`, `SyncRepository`,
  `GraphRepository`.
- **State types**: UI state is a `sealed interface` (`SearchUiState { Loading | Ready(list) | Empty | Error }`).
- **Result type**: `core:common` defines `Result<T>` (JVM-safe; no `java`-only). Use it in
  use-cases; do **not** use `android.util.Result`.

## 5. State handling (NFR-USR-1)

Every screen renders exactly one of four states; ViewModels expose a single
`StateFlow<UiState<T>>`:

```kotlin
sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data object Empty : UiState<Nothing>
  data class Ready<T>(val data: T) : UiState<T>
  data class Error(val message: UiMessage) : UiState<Nothing>
}
```

`core:ui` provides a generic `Composable` `StateRenderer` that switches over this, so no
screen hand-rolls the four states. Error states include a **retry intent** back to the VM.

## 6. Dependency injection (Hilt)

- `@HiltAndroidApp` on the `KeepsakeApplication`; feature `@HiltViewModel`s.
- **`:domain`** defines `@Binding` interfaces via a `domain-dagger` module in `:app`
  (a single composition root) that binds repository interfaces to their `core:*`
  implementations. This keeps `:domain` free of Hilt/Android.
- Per-process keys (for on-device vector store + E2E) are bound to a
  `KeyProvider` in `:core:local`, backed by **Android Keystore**; wrapped with a
  platform envelope so they are not plaintext.

## 7. Concurrency & data flow

- UI is `StateFlow` (single, immutable, `collectAsStateWithLifecycle`).
- Long-running ingestion is a **WorkManager** job (`IngestWorker`) that calls domain
  use-cases; it is **idempotent** (FR-ING-4) and resumable (FR-ING-5 / NFR-REL-1) and
reports per-document
  progress through a `Flow<IngestProgress>` in the DB, not via the worker.
- Embedding runs on-device via a **small local model** (`:core:local`); the model is
  versioned and cached; a failed embed leaves the chunk `extracted` (not `embedded`) and is
  retried by the worker.

## 8. Navigation

- Type-safe navigation: a `@Serializable` route per destination; `nav-graph` defined in
  `:app`. No string-based navigation.
- Deep links resolve to the same destinations (for cited-source opens).

## 9. Local storage shape (links to `05-database-erd.md`)

Room entities mirror the shared `core:model` types. `DATABASE.md` describes the
database as built: tables, indexes, sync metadata and the migration policy.

### 9.1 Data layer as built (Prompt 05)

- `:core:database` owns `AppDatabase` at version 1 with 11 entities, 10 DAOs, the
  `KeepsakeConverters` date converter and the migration registry.
- Room backed repositories live in the same module and implement the `:domain`
  interfaces: `LocalDocumentRepository`, `RoomTagRepository`,
  `RoomProcessingJobRepository` and `RoomSyncOutboxRepository`.
- `:domain` holds those interfaces, the `OutboxOperation` model and the use cases:
  observe documents, observe recent documents, get by id, save metadata, delete a
  document, and observe unfinished processing work for one document.
- Hilt provides the database, its DAOs and each repository from `DatabaseModule` in
  the singleton component. Nothing else constructs a database instance.
- Observable reads return `Flow`. One time reads and writes are `suspend`, and
  mutations report a boolean or `Result` so every layer can show an honest failure.
- Timestamps are UTC epoch milliseconds. A date only value keeps its own column
  instead of a truncated timestamp, so a timezone change cannot move it to another
  day.
- Soft delete is the only removal path for user data. `deletedAt` marks the tombstone,
  active queries filter it out, and the queued `sync_operations` row carries the
  delete for a future sync worker.
- FTS5 and the vector sidecar are not part of version 1. Search arrives in its own
  milestone, which adds a Room `@Fts5` entity next to `text_chunks`.

## 10. Offline-first boundary

- The **default** data path is local: `DocumentRepository` → Room/FTS/vector store.
- The **optional** server data source (`:core:network`) sits **behind** the same
  repository interfaces and is only active when the user opts into sync (`08-sync.md`).
- No feature is blocked on the network; `SyncRepository` is the only place the app
  touches the wire.

## 11. Testing seams

- `:domain` is pure JVM → JUnit 5 + MockK for repository interfaces.
- ViewModels: `:features:*` with `MockK` on use-cases; `runTest` for `StateFlow`.
- Compose UI tests: key screens with `createAndroidComposeRule` (Robolectric), asserting
  the four states render.
- See `10-testing-strategy.md` for the full matrix.

### 9.2 Library feature as built (Prompt 06)

- `:features:library` owns the destination: `LibraryScreen` renders an immutable
  `LibraryUiState`, `LibraryViewModel` owns the query, and `LibraryEntry` collects the
  state with `collectAsStateWithLifecycle` and turns one shot events into messages.
- `:domain` owns `LibraryQuery` (search, sort, filter, date range), the six sort
  options, the date presets and the page size bounds. `ObserveLibraryPage`,
  `ObserveLibraryCount` and `DeleteDocuments` are the use cases the screen calls.
- `DATABASE.md` describes the SQL behind the page and the count. The screen never
  sorts a full collection in memory: every order and filter is a query parameter.
- Pagination is a growing `LIMIT`: the view model keeps a visible count and raises it
  by one page, and `LibraryUiState.canLoadMore` hides the control at the total.
- Category chips are shortcuts for the single `LibraryFilter.type` dimension, because
  `DocType` is the only category in the schema. Type and file format are the same
  filter and the filter dialog is the one place that composes type, status and date.
- Selection is a set of document ids in the view model. Bulk delete asks for
  confirmation, then reports the outcome as a `LibraryUiEvent`.
- `DocumentDetailScreen` shows one document with its tags, its metadata and an
  explicit notice when the stored file is not on the device.

### 9.3 Ingestion as built (Prompt 07)

- `:domain` owns the pipeline: `FileSignature` detects PDF, PNG and JPEG from leading
  bytes, `ImportRules` applies the size limit and MIME agreement, `IngestDocument`
  stages, hashes, deduplicates and inserts, and `ValidateIngestedDocument` verifies
  the stored copy. Android types stay in `:features:ingest`.
- `PrivateDocumentStorage` writes `files/keepsake/staging/{id}.part` while a
  `StreamingCopy` hashes the stream, then renames it to
  `files/keepsake/documents/{id}/original.{ext}`. Paths that escape the root are
  refused, and a failed or cancelled copy is deleted.
- Duplicate detection compares SHA-256, not the file name, and runs under one mutex
  with the insert so two simultaneous imports of the same bytes cannot both succeed.
- `DocumentValidationWorker` is a Hilt `CoroutineWorker` with unique work per
  document, exponential backoff and a storage-not-low constraint. It reads only the
  document id from input data, calls the validation use case and returns success,
  retry or failure from the shared policy.
- `KeepsakeApplication` supplies the Hilt worker factory and runs
  `ReconcileIngestion` on a background scope: stale staging files are removed and
  documents still queued from an interrupted run are scheduled again.
- The library header opens the system picker for PDFs or images and shows the
  per-file import sheet. The home quick action navigates to the library with the
  picker open, and shared content is queued by `MainActivity` and imported by the
  same view model.

### 9.4 Text processing as built (Prompt 08)

- `:domain` owns the pipeline and knows nothing about Android: `DocumentTextExtractor`
  produces an `ExtractedDocument` of pages, `TextNormalizer` cleans each page,
  `TextChunker`/`ChunkPlanner` cut page text into chunks and `ExtractionCommitter`
  stores pages and chunks in one transaction before recording the result.
  `ProcessingCoordinator` drives one attempt and `ProcessingStateRecorder` writes the
  document state and the job row together.
- `:core:processing` holds the Android implementations: `PdfBoxTextSource` reads
  embedded text page by page with PDFBox-Android, `AndroidPdfPageRenderer` renders a
  page through `PdfRenderer` only when OCR is needed, `ImageLoader` samples and rotates
  a photo with `ExifInterface`, and `MlKitOcrReader` wraps ML Kit text recognition.
  Hilt provides every stage, so each is replaced in tests with a fake.
- A PDF page is OCRed only when its embedded text has fewer than 24 letters or digits
  (`EmbeddedTextPolicy`). A digital PDF therefore runs no OCR, a scanned one runs OCR
  on every page and a mixed one only on its image pages. Pages keep their original
  numbers and order; `TextSource` records EMBEDDED or OCR per page.
- The bundled Latin ML Kit model (`com.google.mlkit:text-recognition`) is used instead
  of the downloaded model: the first scan works offline without a download and the
  trade-off is a larger APK. `MlKitException.UNAVAILABLE` is reported as a recoverable
  OCR failure rather than pretending OCR worked; a failure on one page falls back to
  its embedded text.
- Offsets are page-local: `charStart` is inclusive and `charEnd` exclusive into the
  normalized text of `page`. Chunks never cut a word and prefer a paragraph, then a
  line, then a space break. Chunk ids are `"$documentId:c$index"`, so a retry replaces
  the same rows instead of adding a second set.
- Stages are QUEUED, PROCESSING, EXTRACTING_TEXT, RUNNING_OCR, CHUNKING, COMPLETED,
  FAILED, CANCELLED and NEEDS_REVIEW. `ProcessingStage.canMoveTo` rejects invalid
  transitions, every stage carries a progress value for the UI, and a document with
  no text, or output cut at a page or chunk limit, ends in NEEDS_REVIEW rather than
  COMPLETED.
- `DocumentProcessingWorker` is a Hilt `CoroutineWorker` with one unique work name per
  document (`process-$documentId`), only the document id in its input data, exponential
  backoff and a storage-not-low constraint. It retries only recoverable errors and only
  while attempts remain. `KeepsakeApplication` calls `ReconcileProcessing` at startup,
  which reschedules queued or interrupted extraction jobs.
- `ValidateIngestedDocument` starts extraction after a stored file passes validation,
  and `RetryProcessing` queues a finished job again from the detail screen.
- `DocumentDetailScreen` shows the processing stage and progress, the error and error
  category, a retry control when the run can be retried, and the real extracted text
  per page with its page number and an OCR mark. It never invents text and does not
  highlight search matches.
- Known limits: ML Kit and `PdfRenderer` need a device or emulator and are not covered
  by JVM tests; OCR runs one page at a time, up to 200 OCR pages and 500 pages per
  document, with a 1600 px render width and a 40 megapixel image cap.

### 9.5 Document intelligence as built (Prompt 09)

- The whole engine is pure Kotlin in `:domain` under `com.keepsake.domain.intelligence`
  and uses no Android API. `RuleBasedClassifier` scores 14 categories from weighted
  signals and returns a category, confidence, method, a review flag and signal names
  only. `DocumentAnalyzer` runs classification, type specific extractors, validation,
  event extraction and entity recognition and returns a fully built
  `DocumentIntelligence` before anything is persisted.
- Extractors are separate classes for common metadata, document date, contact and
  currency, invoice, receipt, contract, contract parties, financial statement, bank
  statement and insurance. `IntelligenceComponents` supplies the default list, so a
  stage is replaced in a test without touching the coordinator. A provider seam exists
  for a future local model; provider output is capped at MEDIUM confidence and always
  requires review.
- Every field records its printed value, a normalized value, the currency when known,
  a field confidence, the extraction method and evidence. Evidence is a page, a chunk
  id, start and end offsets into the chunk text and the source line. When a span cannot
  be mapped the field is marked UNVERIFIED instead of receiving a guessed offset.
- Confidence rules are documented on `Confidence`: HIGH needs a strict pattern, exact
  evidence and no validation conflict, MEDIUM allows one weakening factor, LOW covers
  heuristics and ambiguity, and UNVERIFIED means no evidence. Money is parsed with
  BigDecimal only; dates stay `LocalDate` unless the source states an instant, and an
  ambiguous numeric date is reported for review rather than silently reordered.
- `EntityNormalizer` and `PersonOrgRecognizer`/`LocationProductRecognizer` produce
  people, organizations, locations and products. Resolution reuses an entity only on
  an exact kind and normalized name; similar names are not merged.
- `RoomIntelligenceRepository` publishes in one transaction and preserves every row
  whose review status is not MACHINE, including a user corrected category. Fields,
  events, entities and runs are mapped by files next to the repository, and the
  detail screen shows the category, review flag, issues, fields with evidence, dates,
  amounts and entities. Confirm, edit, reject and uncertain call `ReviewField`, and the
  category picker calls `CorrectDocumentCategory`.
- `DocumentProcessingWorker` runs `AnalyzeDocument` after a successful processing
  attempt. The detail screen can run it again, which publishes under the next
  extraction version and keeps user reviewed values.
- Known limits: the classifier and extractors are deterministic heuristics with no
trained model, entity evidence is not stored per entity, and the UI does not filter
or search extracted fields yet.

### 9.6 Full text search as built (Prompt 10)

- Search contracts live in `com.keepsake.domain.search` with no Android dependency:
  `SearchQueryParser` and `SearchTokenizer` build a `ParsedSearchQuery`, `SearchFilter`
  holds the filter dimensions, `SearchDocuments` validates a request, `SearchPage`
  carries results plus a keyset cursor, `SnippetParser` turns marked source text into
  `SnippetSegment` values, and `SearchRepository` and `SearchHistoryRepository` are the
  data seams. `DocumentIndexer` lets a writer signal that a document changed.
- The engine is SQLite FTS5 through `BundledSQLiteDriver`, because the Android platform
  provider does not compile FTS5. `SearchIndexSchema` owns the virtual table and the key
  map; `SearchQueryBuilder` quotes every term and binds every value, so no user text
  reaches SQL syntax. `RoomSearchRepository` runs the page query, collapses duplicate
  documents over a bounded candidate window and paginates by `(score, rowid)`.
- Ranking is `bm25` with body, title, filename and metadata weights of 1, 8, 4 and 3,
  ascending, with rowid as the tie break. Snippets come from `snippet` bounded to twelve
  tokens, and Compose renders the parsed segments rather than HTML.
- `SearchIndexWriter` maintains the derived index from document text and metadata and
  is called after import, extraction, rename, tag changes, field review, category
  correction and soft delete. The processing worker depends on the interface, whose
  default implementation does nothing.
- `features:search` is a stateless `SearchScreen` over an immutable `SearchUiState`. The
  ViewModel debounces typing by 250 ms, cancels an outdated query with `collectLatest`,
  keeps paging state and forwards one event per opened result. The screen renders
  initial, history, invalid, error, loading, no result and result states, a filter
  dialog and a load more control.
- Opening a result navigates to `DocumentDetailRoute(documentId, page, chunkId,
  highlight)`. The detail screen shows a banner and marks the phrase in the extracted
  text of that page with `matchRanges`, which is pure and tested for case, repeats and
  Unicode offsets. There is no PDF viewer and no highlight is invented.
- Known limits: BM25 only, no recency or semantic boost, a page boundary can skip a row
  when the index changes, the candidate window is bounded, and no device measurement
  exists. The benchmark and its numbers are recorded in `docs/SEARCH.md`.

### 9.7 Timeline and reminders as built (Prompt 11)

- **Two new modules.** `:core:reminders` holds the Android delivery layer and
  `:features:timeline` holds the screen and its ViewModel. `:domain` owns the timeline
  rules and has no Android dependency; `:app` wires both modules and routes reminder
  intents into navigation.
- **Aggregation is a read model.** `TimelineEventDao` returns the rows of a bounded
  window and `EventAggregator` merges those whose category, local day, local time and
  normalized title agree. Stored events stay one per document, so a re-run cannot
  duplicate them and conflicting dates remain visible.
- **Date only events never become instants.** `EventTiming` distinguishes date only,
  timed, duration and uncertain timings. Date only events keep a civil date, a timed
  event keeps its zone, and a duration keeps its own end columns.
- **Reminders are rows plus unique work.** `ReminderPlanner` derives triggers from the
  policy and the event, `SyncEventReminders` replaces the rows and enqueues unique work
  per reminder, and `ReconcileReminders` repairs the database and the scheduler after
  startup, boot, a time change or a time zone change.
- **Delivery never overclaims.** A reminder is `SCHEDULED` only after WorkManager
  accepts the enqueue, `DELIVERED` only after the notification was posted, and a
  rejection becomes `FAILED` with its reason. Without notification permission the app
  still works and the reminders stay wanted but unscheduled.
- **Immutable state and an injected clock.** `TimelineUiState` is immutable,
  composables only render it, filtering and sorting happen in SQL, and `TimelineClock`
  makes every date decision testable.
- The full subsystem is described in `docs/TIMELINE.md`; its tables are in
  `docs/DATABASE.md`.

### 9.8 Knowledge graph as built (Prompt 12)

- **No graph store.** `:domain/graph` defines the node and relationship model, and
  `:core:database` maps it onto the existing entity, document and event rows plus four
  new tables. There is no second entity registry and no separate graph database.
- **Stable node ids.** Entities keep their storage id; documents and events use
  `document:<id>` and `event:<id>` from `GraphNodeIds`, so navigation needs no mapping
  table and a deleted row cannot leave an ambiguous node behind.
- **Reads and writes are separate.** `GraphRepository` owns node, edge, slice, profile
  and related document reads; `GraphEditor` owns creation, verification, deletion and
  merges. `NoGraphEditor` is the default for read only surfaces.
- **Bounded traversal.** `GraphTraversal` walks breadth first from one root with a
  visited set, a depth cap, node and edge caps, deterministic ordering and a truncation
  flag. A screen never loads the whole graph.
- **Evidence backed extraction.** `RelationshipExtraction` turns the published field
  occurrences and event links of one document into typed edges. Co-occurrence alone
  produces nothing, and every machine edge keeps its document id and confidence.
- **Conservative resolution, reversible merges.** Exact names and aliases resolve;
  similar names are suggestions. A merge writes an `entity_merges` row with the full
  previous plan, rewrites endpoints, moves aliases, soft deletes the source and appends
  a `graph_audit` row, so undo restores the earlier graph.
- **User decisions survive.** Publication deletes only machine edges and inserts the
  new ones in the existing transaction. Confirming, rejecting, editing or creating an
  edge writes provenance `USER`, which the next publication preserves.
- **Schema version 11.** Migration 10 to 11 copies `relationships` into
  `graph_relationships`, creates `entity_aliases`, `entity_merges` and `graph_audit`,
  and drops the old table only after the copy.
- **Accessible visualization.** `GraphLayoutEngine` produces a deterministic radial
  layout, `GraphCanvas` draws it once per state change, and a synchronized relationship
  list names both ends, the direction, the evidence and the document for assistive
  technology. Selection opens profiles and edge actions; every write reloads the slice.
- **Search and timeline reuse it.** `SearchFilter.entityId` and `relationshipType`
  compile to `EXISTS` subqueries over `graph_relationships` and `document_entities`, and
  a graph event opens the existing timeline event. No parallel search or event model.
- The full subsystem, its benchmark numbers and its limits are recorded in
  `docs/KNOWLEDGE_GRAPH.md`; its tables are in `docs/DATABASE.md`.

### 9.9 Android networking foundation as built (Prompt 13)

- **`core:network` is opt in.** The module builds a Retrofit client with OkHttp, Kotlin
  serialization and an `AuthInterceptor`. The Hilt module provides the client but no
  feature calls it. Import, browsing, search, the timeline and the graph never wait for
  a network call, and no Room repository was replaced.
- **Wire models are separate.** `DocumentDto`, `EntityDto`, `EventDto`,
  `RelationshipDto` and the auth models live in `core:network`. They are not Room
  entities and never reach Compose. `RemoteMapping` maps a document and an entity to
  the shared `core:model` types; events and relationships stay DTOs until the sync
  milestone owns their local mapping.
- **Tokens stay in memory.** `TokenStore` has an in-memory implementation in this
  milestone. The access token is added as a bearer header only when present; the value
  is never logged. No token is written to disk yet.
- **Errors never escape.** `ApiCaller` turns a response into `Success`, `HttpError`
  with the server code and correlation id, or `ConnectionError` with a stable reason.
  A `401` is an `HttpError`, a dead socket is `ConnectionError("offline")`, and neither
  is thrown into a ViewModel.
- **Base URL per build.** Debug uses `http://10.0.2.2:8080/` for the emulator and the
  debug manifest allows cleartext. Release uses an HTTPS placeholder and keeps
  cleartext disabled. No production credential is committed.
- The server contract is in `docs/API.md`. Its build and test results are in
  `PROJECT_STATUS.md`.

## Binary transfers (Prompt 15)

- Room version 14 adds `local_transfers` and `transfer_parts`. A transfer row is the
  durable unit of work: direction, state, remote document id, session id, expected size,
  checksum, part size, part count and bytes transferred.
- `DocumentTransferEngine` reads a local document row, checks the source size and SHA-256
  before upload, sends missing parts only, and completes the session. A source that
  changed during the upload is never reported as uploaded.
- Downloads create a fresh short lived download id per run, resume from the current
  temporary file length with a `Range` request, verify size and SHA-256, then rename the
  temporary file into `keepsake/downloads/{documentId}/v1.bin` and update the document
  row in one Room write.
- `TransferWorker` runs with a connected network constraint and exponential backoff.
  `TransferScheduler` keeps one unique job and one periodic job, and the application
  registers the periodic job at startup.
- The transfer engine does not change metadata or delete a local file when a transfer
  fails. Offline document browsing is unchanged.

## Cross document reconciliation (Prompt 16)

- **Findings are observations, not edits.** `ReconcileDocuments` compares two
  `DocumentIntelligence` results and returns `ReconciliationFinding` values for shared
  identifiers, conflicting amounts in the same currency and conflicting dates. Each side
  keeps its document id, field id, value, currency and evidence; rejected fields are
  ignored and neither value is marked correct.
- **Comparison is conservative.** `ReconcileRecentDocuments` compares a newly analyzed
  document with at most five recent documents, skips a pair with no stored result and
  catches a failing pair so reconciliation never fails the processing job.
- **Persisted through a repository.** `ReconciliationRepository` records findings and
  reads those for one document. Room version 15 adds `reconciliation_findings`, and both
  sides cascade with their documents. `ReconcileDocumentPair` loads both analyses and
  records the result.
- **Runs after analysis.** `DocumentProcessingWorker` calls `ReconcileRecentDocuments`
  only when `AnalyzeDocument` succeeds. Hilt provides the repository and both use cases
  from `IntelligenceModule`.
- **Visible on the document detail.** `DocumentDetailViewModel` loads the findings for
  the open document and the titles of the other documents. `DocumentReconciliationSection`
  lists each kind, message and both values with their document labels, and shows an empty
  state when there is no finding. Nothing is auto-corrected from this section.
