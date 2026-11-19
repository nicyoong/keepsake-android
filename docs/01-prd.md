# Keepsake — Product Requirements Document (PRD)

## 1. Vision & positioning

Keepsake is a **personal information intelligence platform**: a private, offline-first
knowledge layer on top of the documents and notes you already own. Unlike generic note apps,
Keepsake treats every import as a **first-class source of evidence** — it extracts structured
information, links entities to each other, and answers questions by **citing the exact
document and location** where the answer came from.

The core promise: *your information, privately held, structured, connected, and queryable by
evidence.*

## 2. Problem statement

- Personal knowledge is fragmented across PDFs, office docs, notes, and emails, and is
  hard to search or reason across.
- Existing solutions push data to the cloud, break privacy expectations, and give opaque
  "the model says" answers with no way to verify provenance.
- When a user asks a question, they need **proof** (the source and the exact span), not a
  guess.

## 3. Target users & primary scenarios

| Persona | Scenario |
|---|---|
| Knowledge worker | Imports contracts, reports, specs; asks "what did I commit to on X?"; gets a cited answer. |
| Researcher / student | Builds a personal literature corpus; discovers which sources agree / disagree. |
| Power individual | Consolidates personal records (financial, health, legal) into one private, searchable place. |

Primary jobs-to-be-done:

1. **Ingest** — get documents into Keepsake from the device (and, later, sync).
2. **Extract** — pull out entities, key facts, dates, people, organizations, amounts.
3. **Organize** — tag, tag-graph, and link knowledge; group by source/type/date.
4. **Search** — full-text + semantic search across the whole corpus.
5. **Connect** — discover relationships between entities across documents.
6. **Retrieve with evidence** — ask a question; receive an answer **with citations** back
   into the source document and exact location.

## 4. Scope (v1 — explicit, bounded)

### In scope
- Android app (Compose, Material 3) for import, browse, search, and cited answers.
- Local, private-by-default storage: Room + FTS5; on-device embedding + retrieval so the
  **core product works with no server** (see `08-sync.md` for the optional backend).
- Document ingestion from device files (PDF, DOCX, XLSX, PPTX, plain/Markdown, images with
  OCR where supported).
- Evidence-based retrieval: answers always carry source + span + confidence.

### Out of scope (deferred, recorded in ADRs)
- Multi-user / sharing, team workspaces, collaboration.
- Real-time sync across devices, conflict-free replicated types (CRDTs).
- Web/iOS/other clients, plug-in market, fine-tuned private model serving.
- Public multi-tenant SaaS billing.

## 5. Functional requirements (summary — full list in `02-requirements.md`)

- **FR-Ingest**: import documents from device storage; track import state; re-import on
  source change.
- **FR-Extract**: extract entities and key facts; normalize entities (one canonical entity
  per real-world thing).
- **FR-Organize**: tag documents and entities; build a relationship graph between entities.
- **FR-Search**: full-text search over extracted text + semantic (vector) search; unified,
  ranked, filterable results.
- **FR-Answer**: ask a natural-language question; receive an answer grounded in the corpus
  with **per-claim citations** (document, page/section, span) and a confidence signal.
- **FR-Discover**: surface related documents and entities for the item in view.
- **FR-Privacy**: local-first storage; optional, explicit, encrypted server sync; the user
  can export and fully delete their data.

## 6. Non-functional requirements (summary — full list in `02-requirements.md`)

- **Privacy-first**: the default experience stores nothing off-device. Cloud sync is
  opt-in, end-to-end encrypted, and reversible (full export + delete).
- **Offline-first**: all core features work with no network.
- **Performance**: cold start < 2s; search returns in < 200 ms on-device; answer generation
  streams (no "spinner of doom").
- **Security**: at rest (encrypted DB), in transit (TLS + E2E for sync), and in use
  (per-process secrets, no plaintext in logs/ANR files).
- **Reliability**: ingestion is idempotent and resumable; sync is at-least-once with
  convergence; corruption is detectable (checksums).
- **Maintainability**: clean, testable, documented; single-developer-friendly; no premature
  microservices.

## 7. Success criteria

| Metric | Target |
|---|---|
| On-device search latency (corpus ≤ 5k docs) | p95 < 200 ms |
| Answer citation accuracy (every claim has a resolvable citation) | 100% of claims cite a source |
| Cold start | < 2 s |
| Ingest reliability | 0 data loss on process death mid-import |
| Sync convergence | no split-brain after 24h of offline+online churn |
| Privacy | 0 PII in logs / crash reports; full local deletion achievable |

## 8. Assumptions & constraints

- **Single Android client first**; server is a single deployable (modular monolith), not a
  microservice cluster.
- **One advanced developer** is the intended implementer — designs must avoid
  multi-team coordination and exotic tooling.
- **Evidence-based AI** means retrieval + grounded generation: the system never invents
  facts; every assertion maps to a stored span. This is a hard constraint, not a feature.
- Default build targets **Android 14+ (API 34)**, min **Android 10 (API 29)**.

## 9. Glossary

- **Document** — an imported source file and its extracted content.
- **Chunk** — a bounded unit of extracted text with a stable position (page/section/offset).
- **Entity** — a normalized real-world thing (person, org, date, amount, …) extracted from
  documents.
- **Span** — a precise location in a chunk (character offsets) that serves as evidence.
- **Citation** — (document, chunk, span, confidence) that grounds one claim of an answer.
- **Corpus** — the user's full set of ingested documents.
- **On-device model** — local embedding model + optional small LLM used for retrieval/grounding.
