# Keepsake architecture

## 1. System shape

Keepsake is an offline first Android app with a separate Spring Boot metadata
backend. Documents, extracted text, fields, events, entities, graph rows and local
assistant data stay on the device. The backend stores account and metadata records
and is unchanged by the assistant work.

## 2. Android layers

- `app`: Hilt entry points, navigation and the `AssistantRoute` destination.
- `features/answer`: Compose assistant screen, view model, evidence panel,
  conversation panel, privacy settings panel and message composer.
- `domain`: typed query understanding, retrieval planning, hybrid retrieval,
  conflict detection, answer generation, citation validation, provider contracts,
  policy guard, conversation manager and orchestrator.
- `core:database`: Room schema version 17, DAO and repository implementations,
  structured, keyword, semantic and graph evidence sources, embedding indexer and
  Hilt `AssistantModule`.
- `core:processing` and search maintenance: the search index writer refreshes local
  chunk embeddings after a document is indexed or deleted.

## 3. Assistant request flow

1. `AssistantViewModel` sends a question and a client message id to
   `AssistantRunner` (`AssistantOrchestrator`).
2. `QueryUnderstanding` normalizes text, classifies intent and extracts typed
   parameters. `FollowUpResolver` resolves references from validated conversation
   context.
3. `PolicyGuard` loads the account policy and filters excluded documents and
   sensitive categories before retrieval.
4. `HybridRetriever` runs the explicit `RetrievalPlan` against
   `RoomAssistantRetrievalRepository`, which combines structured fields, FTS keyword
   search, hashing embeddings, timeline and graph sources.
5. `ConflictDetector`, `DeterministicAnswerGenerator`, `FinancialAggregator` and
   `DocumentComparator` produce a candidate answer from retrieved evidence only.
6. `GroundedAnswerValidator` rejects fabricated citations, wrong pages and
   unsupported claims. An optional provider answer passes the same validation and
   falls back to deterministic output on failure.
7. Streaming events reach the view model. Completed messages, citations, executions,
   feedback and policy are stored in account scoped Room tables.

## 4. Provider and privacy boundary

The local deterministic path is the default. Remote processing is off by default in
`AiProcessingPolicy`. When enabled, only selected evidence snippets pass
`ProviderGateway` and `EvidenceBoundary`; provider output is untrusted structured data.
Secrets and sensitive content are not logged. See `AI_PROVIDER_POLICY.md`,
`INJECTION_SECURITY.md`, `CONVERSATION_MODEL.md` and `SECURITY.md`.

## 5. More detail

- `ASSISTANT_ARCHITECTURE.md`: components and orchestration.
- `RETRIEVAL_ARCHITECTURE.md`: retrieval sources and ranking.
- `RAG_PIPELINE.md`: grounding pipeline.
- `CITATION_AND_EVIDENCE.md`: evidence rules and validation.
- `DATABASE.md`: Room tables and migrations.


## 6. Automation

Confirmed document facts and other record changes become durable domain events. A
bounded worker evaluates validated rules against small fact snapshots. Matched rules run
as idempotent workflows that plan reminders and notifications, with bounded retries and
account scoped audit entries. Android runs the same domain engine on Room records through
WorkManager; the backend runs it on PostgreSQL through a scheduled job and REST API.
See `AUTOMATION_ARCHITECTURE.md`, `EVENT_DRIVEN_ARCHITECTURE.md`, `RULE_ENGINE.md`,
`WORKFLOW_EXECUTION.md`, `SCHEDULING.md`, `REMINDERS.md`, `NOTIFICATION_ARCHITECTURE.md`
and `ANDROID_BACKGROUND_EXECUTION.md`.
