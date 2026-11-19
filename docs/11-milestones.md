# Keepsake — 20-Milestone Implementation Backlog

**Ordering principle:** one linear, low-risk path for a single advanced developer. Each
milestone is **shippable** (app + server both buildable/testable), leaves the system
demonstrable, and defers cross-cutting work until its dependencies exist. **Do not
implement a milestone early** (Engineering Rule 15).

Each milestone lists **Goal**, **Modules touched**, **Requirements**, and **Done-when**.

---

### M0 — Foundations & build scaffolding
- **Goal:** Both codebases compile; CI runs; conventions from `03`/`04` are in place.
- **Modules:** Android root + `:core:common` + `:core:model` + `:core:ui`; server root +
  `:server:common` + `:server:domain` + `:server:app`; Gradle wrappers; `build-logic`.
- **Requirements:** NFR-MAINT-1/2/3.
- **Done-when:** `./gradlew build` green on both; empty app + `@SpringBootApplication`
  boots; ktlint/detekt clean; no dead code.

### M1 — Domain models & shared primitives
- **Goal:** `core:model` types (`Document`, `Chunk`, `Entity`, `Span`, `Relation`,
  `Citation`, `Answer`, `Result<T>`, ULID/Instant helpers) + `server:domain` mirrors.
- **Modules:** `:core:model`, `:core:common`, `:server:domain`, `:server:common`.
- **Requirements:** FR-* type basis.
- **Done-when:** unit tests on `Result`, ULID monotonicity, checksum helpers; compiles
  both sides from one source of truth.

### M2 — Room schema + FTS5 (client persistence shell)
- **Goal:** `AppDatabase` v1: entities/DAOs for `Document`, `Chunk`, `Entity`, `Tag`,
  `Relation`, `Citation` + FTS5 virtual table; migrations.
- **Modules:** `:core:database`.
- **Requirements:** FR-SEA-1; NFR-REL-1.
- **Done-when:** Room tests insert/query; FTS5 query proven to hit the virtual table;
  migration test passes.

### M3 — Ingestion pipeline v1 (on-device)
- **Goal:** parse → extract → chunk state machine on device, persisted `IngestJob`,
  `IngestWorker` (WorkManager), resumable + idempotent.
- **Modules:** `:domain` (`IngestDocument`), `:features:ingest`, `:core:database`.
- **Requirements:** FR-ING-1..6, FR-EXT-1/2; NFR-REL-1.
- **Done-when:** import a real fixture doc end-to-end to `ready`; kill mid-import →
  resumes; re-import unchanged → no-op.

### M4 — Extraction & entity normalization
- **Goal:** entity + fact extraction; alias → canonical `Entity`; user-reviewable.
- **Modules:** `:domain`, `:core:database` (entity tables).
- **Requirements:** FR-EXT-2/3/4.
- **Done-when:** fixture entities collapse to one canonical record; confidence recorded;
  user can confirm/split.

### M5 — Search (FTS + semantic)
- **Goal:** unified hybrid search over FTS5 + on-device vectors; filters; provenance.
- **Modules:** `:core:database`, `:core:local` (vector store), `:domain` (`SearchCorpus`),
  `:features:search`.
- **Requirements:** FR-SEA-1..4; NFR-PERF-2.
- **Done-when:** query returns ranked, filterable, provenance-labeled results; empty/error
  states render; p95 < 200 ms on 5k-doc fixture.

### M6 — Organization: tags & graph
- **Goal:** tags on docs/entities; relationship graph; browse by source/type/tag/entity/date.
- **Modules:** `:domain`, `:core:database`, `:features:graph`, `:features:library`.
- **Requirements:** FR-ORG-1..3, FR-DEC-1.
- **Done-when:** graph query returns neighbors; "related" surfaces shared entities.

### M7 — Grounded answers v1
- **Goal:** `GroundedAnswer` use-case: retrieve + ground + **every claim cites a span**;
  "no evidence" path; streaming.
- **Modules:** `:domain`, `:features:answer`, `:core:local` (on-device model).
- **Requirements:** FR-ANS-1..5.
- **Done-when:** answer shows only cited claims; unresolvable claims not shown; user can
  open exact source span.

### M8 — Privacy: local-only guarantee + delete
- **Goal:** prove core features work with zero network; verifiable local delete + export.
- **Modules:** `:core:database`, `:core:local`, `:domain`, `:features:*`.
- **Requirements:** FR-PRV-1/3/4; NFR-SEC-1/3.
- **Done-when:** airplane-mode demo of all features; delete removes files; PII-in-logs
  test green.

### M9 — Server foundations
- **Goal:** Spring Boot app boots; Postgres + Flyway v1; pgvector; security (JWT, no anon).
- **Modules:** `:server:app`, `:server:security`, `:server:persistence`.
- **Requirements:** NFR-SEC-5.
- **Done-when:** Testcontainers Postgres+pgvector; Flyway applies; unauthenticated route
  returns 401; `/health` ok.

### M10 — E2E crypto + vault
- **Goal:** device key pair (Keystore-wrapped); envelope encryption; `Vault` +
  `EncryptedObject`; prove server cannot decrypt.
- **Modules:** `:server:sync`, `:server:persistence`, `:core:network`.
- **Requirements:** NFR-SEC-2; `08-sync` §2.
- **Done-when:** commit a ciphertext; server-side test asserts un-decryptable with only
  server material.

### M11 — Sync protocol (pull/commit)
- **Goal:** `POST /sync/pull`, `/sync/commit`; vector clock; idempotency; conflicts list.
- **Modules:** `:server:api`, `:server:sync`, `:core:network`.
- **Requirements:** NFR-REL-3; `06-api-contracts` §3.3.
- **Done-when:** two simulated devices converge; duplicate commit accepted once.

### M12 — Sync convergence soak
- **Goal:** offline/online churn test; no split-brain; checksum quarantine.
- **Modules:** `:server:sync`, `:features:sync`.
- **Requirements:** `08-sync` §5/§7; NFR-REL-3/4.
- **Done-when:** convergence test green across churn scenarios; corruption re-syncs.

### M13 — Conflict resolution UI
- **Goal:** user-visible conflict UI (keep local / take remote / merge fields).
- **Modules:** `:features:sync`.
- **Requirements:** NFR-REL-3.
- **Done-when:** a conflict is resolved by the user; a newer-vector op writes; converges.

### M14 — Hosted ingestion
- **Goal:** server `:server:ingest` worker runs the same pipeline; API `POST /documents`.
- **Modules:** `:server:ingest`, `:server:api`.
- **Requirements:** `07-ingestion`; FR-ING-*.
- **Done-when:** a fixture doc ingested via API reaches `ready`; resumable on restart.

### M15 — Cross-device semantic search (optional vectors in sync)
- **Goal:** replicate embeddings as E2E BLOBs (opt-in); server-side pgvector query.
- **Modules:** `:server:persistence` (vector index), `:server:api`.
- **Requirements:** FR-SEA-2 (server variant).
- **Done-when:** a device's semantic query hits server pgvector; opt-in gate respected.

### M16 — Export / delete (server)
- **Goal:** open-format export; verifiable hard delete; proof token.
- **Modules:** `:server:api`, `:server:sync`.
- **Requirements:** FR-PRV-3/4; `06` §3.4.
- **Done-when:** export manifest decodable; delete returns count + proof; rows gone.

### M17 — Answer audit & provenance polish
- **Goal:** one-tap citation resolution to exact span; confidence display; reproducibility.
- **Modules:** `:features:answer`, `:core:ui`.
- **Requirements:** FR-ANS-5; NFR-USR-2.
- **Done-when:** every claim resolves to a visible span; stale citation handled.

### M18 — Performance & on-device tuning
- **Goal:** cold start < 2 s; search p95 < 200 ms; ingest throughput target; streaming.
- **Modules:** `:core:local`, `:features:*`, `:domain`.
- **Requirements:** NFR-PERF-1..4.
- **Done-when:** benchmarks on a mid-range device meet targets; streamed first token < 3 s.

### M19 — OpenAPI + docs sync + hardening
- **Goal:** generate + check-in `openapi/v1.json`; CI drift gate; PII-in-logs + security
  tests; final review of all docs vs code.
- **Modules:** `:server:api`, CI config, all docs.
- **Requirements:** NFR-MAINT-2; `09` §4; `10` gates.
- **Done-when:** OpenAPI no-drift; security tests green; docs match implementation.

### M20 — Release v1 (GA on-device + optional sync)
- **Goal:** stabilize v1; tag; release notes; ADRs current; backlog of **deferred** items
  (multi-user, CRDTs, iOS, model serving) recorded but **not** implemented.
- **Modules:** release packaging both sides.
- **Requirements:** PRD §4 scope honored; Rule 15.
- **Done-when:** both apps ship a clean v1 build; all 10 gates green; no out-of-scope
  features crept in.

---

## Milestone → requirement trace (quick view)

| FR/NFR | Milestones |
|---|---|
| FR-ING-* | M3, M14 |
| FR-EXT-* | M3, M4 |
| FR-ORG-* / FR-DEC-* | M6 |
| FR-SEA-* | M5, M15 |
| FR-ANS-* | M7, M17 |
| FR-PRV-* | M8, M16 |
| NFR-PERF-* | M18 |
| NFR-REL-* | M3, M8, M12, M13 |
| NFR-SEC-* | M8, M9, M10, M19 |
| NFR-USR-* | M5, M7, M13, M17 |
| NFR-MAINT-* | M0, M19 |
