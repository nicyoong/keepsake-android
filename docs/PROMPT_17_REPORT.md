# Prompt 17 report

Branch: `feature/intelligent-assistant` from `d3b5d903`. Backend unchanged.

## Status

Completed. The assistant answers questions over local documents using deterministic
query understanding, retrieval, grounded generation, citation validation,
conversations, streaming events, a replaceable provider seam, privacy controls,
Compose UI, Room persistence, evaluation metrics and documentation.

## Architecture

- `assistant.domain`: typed queries, retrieval planning, hybrid retrieval, conflict
  detection, answer generation, citation validation, provider contracts, policy,
  conversation management and orchestration.
- `core.database`: Room version 17 assistant tables, DAOs, repositories, structured,
  keyword, semantic and graph evidence sources, embedding indexer and Hilt module.
- `features.answer`: Compose screen, view model, message card, evidence panel,
  conversation panel, privacy settings panel and composer.
- `app`: `AssistantRoute` now hosts `AssistantEntry`; cited documents navigate to
  `DocumentDetailRoute` with page and highlight arguments.
- `SearchIndexWriter` refreshes local chunk embeddings after document indexing and
  removes embeddings for deleted or sensitive documents.

## Query understanding

- Normalizes text with bounded length and detects instruction like phrases without
  executing them.
- Classifies intent deterministically into document search, field lookup, entity
  lookup, timeline, aggregation, comparison, multi document reasoning or general
  information.
- Extracts typed parameters: document categories, allowed field names, closed date
  ranges from explicit or relative phrases, exact amount operators, entity phrases,
  document references and latest only flags.
- Unknown field names are rejected before retrieval.
- Follow up resolver uses only validated conversation context (last cited documents,
  categories, search text) and asks a clarification when a reference is ambiguous or
  missing.

## Retrieval

- `RetrievalPlanner` builds an explicit inspectable plan from typed intent and
  parameters; retrieval strategies are bounded and deduplicated.
- Structured source reads extracted fields and document snapshots with account scope,
  exclusion filters, field allowlist, category, date range and exact amount filters.
- Keyword source reuses the existing FTS5 search index and maps results back to
  documents and chunks.
- Semantic source uses versioned local hashing embeddings over stored chunks and
  cosine similarity; only the active model id is queried.
- Graph source returns timeline events, entity mentions, graph relationships and
  reconciliation findings.
- Evidence ranking applies documented strategy and source weights, keeps the newest
  version and enforces plan limits. Retrieval failures become explicit gaps rather
  than silent empty answers.

## Structured queries

- Field lookups use typed field names, categories, date filters, amount filters and
  latest only selection.
- Financial aggregation sums amounts per currency with exact decimals, duplicate
  prevention and date or amount filtering. Currencies are never mixed.
- Document comparison groups evidence by document and reports the compared label,
  each document value and a deterministic difference summary.
- Every structured result keeps its evidence id, document version and source page or
  field identity.

## Evidence and citation validation

- Every evidence item carries document id, version, title, kind, snippet, source
  type, confidence, verification flag, strategy and optional page, chunk, field,
  value, currency and date fields.
- `CitationSet` assigns stable citation ids in order of first use.
- `GroundedAnswerValidator` checks that each citation matches a retrieved item by
  document id, version, page, field and snippet text. Fabricated citations, wrong
  pages and claims without valid citations are rejected.
- Final persisted answers carry validated citations, claims, gaps, contradictions
  and follow up suggestions. A complete assistant message always carries an answer.
- Provider answers pass through the same parser and validator before delivery.

## Multi document reasoning

- Comparison uses structured fields per document and reports differences without
  hiding either side.
- Aggregation groups amounts by currency and excludes duplicates by document and
  evidence identity.
- Latest only queries keep evidence from the newest document.
- Multi document reasoning keeps document titles and citations beside each claim so a
  user can inspect the source.

## Conflict handling

- `ConflictDetector` compares dates, amounts and identifiers across different
  documents. Currency must match for amount conflicts.
- A conflict keeps both sides visible and prefers neither value. The answer explains
  the disagreement and cites both sources.
- Conflict answers are verified as contradictory rather than silently flattened into
  one fact.

## Conversations

- Conversations, messages, citations and feedback persist in Room by account id.
- Conversation manager creates bounded titles, renames, deletes and clears context
  without deleting history.
- Follow up context is bounded to recent validated turns and last cited document ids.
- Retention cleanup runs on view model start with the account policy retention days.
- View model loads saved conversations offline and shows an offline notice when the
  network is unavailable.

## Streaming

- `AssistantRunner.ask` emits started, retrieval progress, provisional partial text,
  citations, completed, failed and cancelled events.
- Duplicate turns are prevented by client message id. Cancellation is checked between
  stages and persisted as cancelled or failed state.
- The UI marks partial text as provisional until validation finishes. It offers
  cancel, retry after retryable failure and error dismissal.
- Conversation and retrieval state survives screen recreation through Room observables.

## Provider integration

- `AiChatProvider` and `ProviderGateway` define a replaceable provider seam.
- Remote processing is off by default. Policy checks allowlist, budget, rate limit,
  timeout and retry rules before a call.
- Provider output is parsed as structured data and validated. Invalid output falls
  back to the deterministic local answer path or a clear failure.
- Tests cover provider policy, gateway, parser and orchestrator fallback.

## Security and privacy

- Local deterministic answers are the default path.
- `PolicyGuard` filters excluded documents and sensitive categories before evidence
  reaches generation or a provider.
- Account scope checks run on repository and retrieval calls. Cross account rows are
  not returned.
- Prompt injection phrases in document text are marked as untrusted data and never
  executed. `PromptBoundary` separates instructions from evidence.
- Telemetry records counts, latency and status values without document text.
- Remote processing shows a clear disclosure that snippets are sent to the selected
  provider and are not end to end encrypted.

## Evaluation results

The evaluation test runs a deterministic synthetic corpus of 7 evidence items and
5 cases through query understanding, planning, hybrid retrieval, conflict detection,
deterministic generation and validation. It measures only that synthetic corpus.

Observed in the final run:

- Answer correctness: 1.0 (5 of 5 cases).
- Evidence recall: 1.0 (all required evidence ids retrieved).
- Citation precision: 1.0 (10 of 10 citations matched retrieved evidence).
- Unsupported claim rate: 0.0 (0 rejected claims across 10 generated claims).
- Conflict detection accuracy: 1.0 (1 of 1 conflict cases, no false conflicts).
- Follow up resolution accuracy: 1.0 (2 of 2 follow up cases).
- Average pipeline latency: about 17 ms per case in that run. This is a synthetic
  in process measurement and not a device benchmark.

The evaluation covers field lookup, conflict handling, financial aggregation,
excluded document filtering and follow up references. It is a small regression
suite, not a substitute for evaluation on real user documents.

## Test results observed

- `:domain:testDebugUnitTest` with `com.keepsake.domain.assistant.*`: 80 tests in
  41 test classes passed, 0 failures.
- `:features:answer:testDebugUnitTest`: 11 tests in 9 test classes passed, 0
  failures. This covers state, view model, message card, evidence, conversation,
  settings, composer and screen behavior.
- `:core:database:testDebugUnitTest` targeted assistant, DAO, repository, migration,
  embedding indexer and mapper tests: passed.
- `:core:database:testDebugUnitTest` with `com.keepsake.core.database.Search*`:
  passed after the embedding refresh change.
- `:app:testDebugUnitTest`: 33 tests passed, including navigation to the assistant
  destination and cited document route.
- `:app:assembleDebug`: passed.
- Backend `./gradlew test`: 407 tests passed, 2 skipped, 0 failures.
- Backend `./gradlew build`: passed.

The database and app test/build commands used AAR metadata task exclusions because
this environment reports a compileSdk metadata mismatch. This is an environment
workflow detail, not a skipped product test. No physical device or emulator run was
available, so the running app was not visually reviewed or tapped on a phone.

## Known limitations

1. No physical device or emulator verification. Compose screens are covered by
   Robolectric tests and the debug build compiles, but the UI was not viewed on a
   device and screenshots were not taken.
2. The evaluation corpus is small and synthetic. Reported metrics do not represent
   accuracy on real personal documents.
3. Local semantic retrieval uses versioned hashing embeddings. It is lexical and
   lightweight, not a trained multi language embedding model.
4. Remote provider integration is a replaceable seam with fake provider tests only.
   No live provider account, API key or network call was tested. Provider responses
   depend on deployment security and provider retention terms.
5. The backend remains a metadata service. Extracted fields, evidence and assistant
   conversations are local to the Android database. Cross device assistant history
   sync is not implemented.
6. Prompt injection detection is deterministic and heuristic. It blocks known
   instruction like patterns and keeps evidence untrusted, but no formal security
   audit or adversarial red team was done.
7. Latency is measured only in the synthetic JVM evaluation. No device frame time,
   memory or large corpus performance benchmark was run.

## Rule exceptions and history notes

Eight commits exceed the fewer than 100 changed lines rule. History was not
rewritten:

- `6d84bac0` Generate grounded answers deterministically: 104 lines.
- `eaa74f0a` Enforce provider policy, budget, rate limit and retries: 100 lines.
- `d7fec868` Add account scoped conversation repository and manager: 101 lines.
- `be1bdace` Add assistant orchestrator start and duplicate prevention: 104 lines.
- `46a475f4` Add assistant conversation Room schema and migration: 170 lines.
- `80eb095a` Persist assistant conversations and citations in Room: 227 lines.
- `2b36f392` Add keyword evidence source using the existing search index: 102 lines.
- `d0f7841d` Add Room timeline and entity graph evidence source: 101 lines.

During implementation a few commits temporarily contained a failing test fixture or
mock setup that the next commit corrected; the branch was not history rewritten.
All final checks listed above pass. `PR_DESCRIPTION.md` remains untracked. Prompt 18
was not started.
