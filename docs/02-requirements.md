# Keepsake — Functional & Non-Functional Requirements

This is the authoritative, testable requirements list. PRD `01` is the narrative; this file
is what tests and acceptance criteria map to. Each requirement is **traceable**: the
milestone backlog (`11-milestones.md`) references these IDs.

## 1. Functional requirements

### 1.1 Ingestion
- **FR-ING-1**: The app can import a document selected from device storage (SAF / user-picked
  file) into the local corpus.
- **FR-ING-2**: Supported formats in v1: PDF, DOCX, XLSX, PPTX, TXT, MD, CSV, and image
  (JPG/PNG) where on-device OCR is available. Unsupported formats are rejected with a clear
  reason.
- **FR-ING-3**: Every import records a **stable document identity** (content hash + original
  name) and an import state: `queued → parsing → extracted → embedded → ready` (or `failed`).
- **FR-ING-4**: Import is **idempotent**: re-importing unchanged content is a no-op;
  changed content re-processes only the delta.
- **FR-ING-5**: Ingestion is **resumable and safe under process death**: state is persisted
  to Room; a killed mid-import job resumes without duplicating work or losing data.
- **FR-ING-6**: Batch import is supported; per-document state is independent (one failure
  does not poison the batch).

### 1.2 Extraction
- **FR-EXT-1**: Extract raw text to **chunks** with stable positions (page/section/offset).
- **FR-EXT-2**: Extract entities (person, organization, date, amount, location, generic)
  and attach them to the chunks where they occur.
- **FR-EXT-3**: **Normalize entities** to a canonical record so "ACME Inc", "Acme", "acme
  corp" collapse to one entity (best-effort, user-reviewable).
- **FR-EXT-4**: Extract key facts / summaries per document (short, structured), usable by
  retrieval and by "what's in this doc".

### 1.3 Organization
- **FR-ORG-1**: Users can tag documents and entities; tags are user-defined strings.
- **FR-ORG-2**: A **relationship graph** links entities across documents (e.g., Person A
  → works at → Org B, derived from extracted relations / co-occurrence).
- **FR-ORG-3**: Users can browse by source, type, tag, entity, and date.

### 1.4 Search
- **FR-SEA-1**: **Full-text search** over extracted text (FTS5 on-device; FTS or pg in the
  server variant) with filters (type, tag, entity, date).
- **FR-SEA-2**: **Semantic search** via vector similarity over chunk embeddings.
- **FR-SEA-3**: Results are a **unified, re-ranked** list (hybrid) with per-result
  provenance (which document/chunk matched and why).
- **FR-SEA-4**: Search works fully **offline** from on-device storage.

### 1.5 Evidence-based answers
- **FR-ANS-1**: The user can ask a natural-language question; the system returns an answer
  composed **only** of claims grounded in retrieved chunks.
- **FR-ANS-2**: **Every claim carries a citation** to (document, chunk, span) and a
  confidence value. A claim with no citation is not shown as grounded.
- **FR-ANS-3**: If the corpus does not contain enough evidence, the system says so and
  returns the best partial evidence — it does **not** fabricate.
- **FR-ANS-4**: Answers **stream** progressively (no blocking).
- **FR-ANS-5**: Each answer is **reproducible/auditable**: the user can open the cited
  source and see the exact span that grounded a claim.

### 1.6 Discovery
- **FR-DEC-1**: For any document or entity in view, surface **related documents** (shared
  entities / semantic similarity) and **related entities** (graph neighbors).

### 1.7 Privacy & data control
- **FR-PRV-1**: Default is **local-only**; no network is required for core features.
- **FR-PRV-2**: Optional server sync is **opt-in**, encrypted, and **fully reversible**.
- **FR-PRV-3**: The user can **export** their entire corpus (documents, extractions,
  tags, graph) in an open format.
- **FR-PRV-4**: The user can **permanently delete** their data locally and (if synced)
  remotely; deletion is verifiable (not just hidden).

## 2. Non-functional requirements

### 2.1 Performance
- **NFR-PERF-1**: Cold start < 2 s (mid-range device).
- **NFR-PERF-2**: On-device search p95 < 200 ms for a corpus ≤ 5,000 documents.
- **NFR-PERF-3**: Answer generation streams first token < 3 s on-device (small model) —
  no indefinite spinner.
- **NFR-PERF-4**: Ingestion throughput target: a 20-page PDF fully `ready` in < 30 s
  on a mid-range device, measured on the device.

### 2.2 Reliability
- **NFR-REL-1**: 0 data loss under mid-process-death ingestion.
- **NFR-REL-2**: Ingestion is idempotent (FR-ING-4).
- **NFR-REL-3**: Sync is **at-least-once** with **convergence** (no split-brain after
  offline/online churn); conflicts are user-visible, not silently dropped.
- **NFR-REL-4**: Corruption is detectable via checksums on stored artifacts; a failed
  integrity check triggers re-sync or re-ingest, not a silent read of bad data.

### 2.3 Security & privacy
- **NFR-SEC-1**: Data at rest is encrypted (Room encryption key; server at-rest on
  encrypted volumes).
- **NFR-SEC-2**: Data in transit uses TLS; server sync is **end-to-end encrypted**
  (device holds keys; server cannot read plaintext).
- **NFR-SEC-3**: **Zero PII in logs, crash reports, or ANR traces.**
- **NFR-SEC-4**: Secrets never live in plaintext in the app image; per-process keys are
  wrapped by the platform keystore.
- **NFR-SEC-5**: AuthN/AuthZ for the server variant is explicit; anonymous read/write is
  never allowed.

### 2.4 Usability
- **NFR-USR-1**: Every screen handles **loading, empty, error, and success** states.
- **NFR-USR-2**: Citations are **one tap** away and resolve to the exact source location.
- **NFR-USR-3**: Reversible destructive actions confirm before commit (except "undo").

### 2.5 Maintainability & operability
- **NFR-MAINT-1**: Clean architecture; business logic testable without UI/Android
  framework.
- **NFR-MAINT-2**: Docs stay synchronized with implementation (this blueprint is the
  contract; ADRs record deviations).
- **NFR-MAINT-3**: CI runs unit + integration tests on both codebases and gates merges.

## 3. Acceptance notes

- Each FR/NFR is **verifiable**: FRs map to functional tests in `10-testing-strategy.md`;
  NFRs map to performance/soak/security tests.
- Where a requirement is intentionally **out of scope for v1**, it is recorded in an ADR
  (`12-adrs/`) rather than silently dropped — this satisfies the rule "never silently
  remove functionality".
