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
