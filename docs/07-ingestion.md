# Keepsake — Document Ingestion & Processing Design

Ingestion turns a raw file into a **structured, searchable, evidence-ready** document.
The pipeline is the **same logical state machine on-device and on-server** (server runs it
as a worker); the difference is where the heavy work executes (ADR-006).

## 1. Pipeline stages

```
file → parse → extract → chunk → (embed) → index → ready
        │        │        │       │        │      │
     (PDF,   (text,   (bounded (vector  (FTS +  (state=ready)
     office)  entities, spans) chunks)  store)   |
                                                    │
                              IngestJob persisted at every stage
```

### 1.1 Parse
- PDF (text + layout), DOCX/XLSX/PPTX (OOXML → text + structure), TXT/MD/CSV, images
  (on-device OCR where available).
- Output: ordered **text blocks** with page/section context.
- Failures: `state=failed` + `reason`; the rest of the batch continues (FR-ING-6).

### 1.2 Extract
- **Entities**: person, org, date, amount, location, generic. Each occurrence becomes a
  **Span** (chunk-relative offsets) and links to a normalized `Entity`.
- **Facts / summary**: a short structured summary (FR-EXT-4) stored on `Document.summary`.
- **Normalization**: alias → canonical `Entity` (FR-EXT-3), user-reviewable; confidence
  recorded.

### 1.3 Chunk
- Bounded, overlapping chunks with **stable positions** (page, section, `charStart`,
  `charEnd`). Chunk identity = (documentId, seq). This is what citations resolve to.

### 1.4 Embed (optional stage)
- On-device default: small local model (ADR-006) → vector stored as a binary BLOB.
- Server variant: pgvector (or delegated to device). A chunk can be `extracted` **without**
  `embedded` — semantic search degrades gracefully to FTS.

### 1.5 Index
- FTS5 (client) / GIN+tsvector (server); vector index where embedded.

## 2. Ingest state machine

```
queued → parsing → extracted → embedded → ready
   │        │         │          │
   └────────┴─────────┴──────────┴──→ failed (with reason; resumable)
```

- `IngestJob` row is written **before** work starts and updated at every transition, so
  a killed process resumes from the last completed stage (FR-ING-5 / NFR-REL-1).
- **Idempotency key** = `contentHash`. Unchanged content = no-op; changed content re-runs
  only the delta stages (FR-ING-4).

## 3. Execution model

| Surface | Executor | Notes |
|---|---|---|
| On-device | **WorkManager** `IngestWorker` (periodic, chained per doc) | progress via `Flow<IngestProgress>` in Room |
| On-server | Spring `@Async` queue **or** Quartz; persisted state for restart | per-doc independent |

- **Batching**: one job = one document; batch = N jobs. Per-doc isolation guarantees one
  failure never blocks others (FR-ING-6).
- **Concurrency**: bounded (device: 1–2 in flight; server: configurable pool).

## 4. Evidence guarantees (feeds FR-ANS-2/5)

- Every extracted fact/entity is stored **with a Span** (chunk-relative offsets).
- Citations resolve `(document, chunk, span)` → the exact text the claim is grounded in.
- A grounding pass (`07` use-case `GroundedAnswer`) will only assert claims whose
  `Citation.resolved == true`; anything else is **not shown as grounded** (FR-ANS-3).

## 5. Formats & capabilities matrix (v1)

| Format | Parse | OCR | Entities | Summary |
|---|---|---|---|---|
| PDF (text) | ✅ | — | ✅ | ✅ |
| PDF (scanned) | — | on-device ✅ | ✅ | ✅ |
| DOCX/XLSX/PPTX | ✅ | — | ✅ | ✅ |
| TXT/MD/CSV | ✅ | — | ✅ | ✅ |
| IMG (JPG/PNG) | — | on-device ✅ | ✅ | ✅ |

Unsupported → rejected with reason at the **parse** gate, no partial state.

## 6. Failure & integrity

- **Checksum** on every stored artifact (NFR-REL-4); a mismatch ⇒ re-ingest/re-sync, not a
  silent bad read.
- **Resumability**: stage-level; no re-do of completed stages.
- **No mock data**: fixtures are real (but small, deterministic) sample documents for
  tests only; production uses user content.
