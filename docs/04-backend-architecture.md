# Keepsake — Backend Architecture (Kotlin, Spring Boot modular monolith)

The server is an **optional** piece of Keepsake: it enables encrypted cross-device sync and
a hosted ingestion/processing pipeline. The **core product is fully functional without it**
(on-device, `03-android-architecture.md`). This keeps the server a **modular monolith** —
one deployable, clearly bounded internal modules, no service mesh, no premature
microservices (ADR-002).

## 1. Goals

- One JVM deployable; clean module boundaries inside the jar.
- Kotlin + Spring Boot + Spring Security + PostgreSQL + Flyway + pgvector (as required).
- **Privacy**: the server stores **only ciphertext** (E2E encrypted) plus opaque sync
  metadata it can never read.
- Evidence-based processing: ingestion workers produce **extracted, chunked, embedded**
  records that the client stores — the server is a **pipeline + encrypted vault**, not a
  knowledge brain (the retrieval/grounding brain is on-device).

## 2. Module layout (Gradle multi-module, one deployable)

```
keepsake-server/
  settings.gradle.kts
  build-logic/                    # conventions (kotlin, spring, ktlint, detekt)
  :server:api                    # REST + OpenAPI controllers, DTOs, error mapping
  :server:domain                 # pure Kotlin: entities, use-cases, repository interfaces
  :server:ingest                 # ingestion pipeline: parse → extract → chunk → embed
  :server:sync                   # sync engine: E2E crypto, CRDT-lite op log, conflict rules
  :server:persistence            # Spring Data JDBC + JPA, pgvector repo, Flyway migrations
  :server:security               # Spring Security config, authN/authZ, key vault
  :server:common                 # ids, time, hashing, error model, Result (pure JVM)
  :server:app                    # composition root: @SpringBootApplication, Hilt-less DI wiring, config
```

> DI note: Spring uses its own DI. `:server:domain` and `:server:common` stay
> **framework-free** (pure Kotlin, JUnit 5) so business logic is testable without Spring.
> Spring beans live only in `:server:api`, `:server:persistence`, `:server:sync`,
> `:server:security`, `:server:app`.

## 3. Dependency rule (enforced by module graph)

```
:server:app  →  (api, ingest, sync, security, persistence)
:server:api  →  domain, common
:server:ingest → domain, common
:server:sync   → domain, common
:server:persistence → domain, common
:server:security → common
:server:domain → common
:server:common → (no internal deps)
```

No module may depend on `api`/`persistence`; `domain` and `common` are leaves. This makes
accidental coupling a build error, not a review complaint.

## 4. Component responsibilities

### 4.1 `:server:api`
- REST controllers, request/response DTOs (Kotlin data classes), **OpenAPI** generation.
- Map exceptions → RFC-7807 problem+json (`:server:common` error model).
- **No business logic** — call domain use-cases.

### 4.2 `:server:domain`
- Entities: `Doc`, `Chunk`, `Extraction`, `SyncOp`, `User`, `Vault`.
- Use-cases: `IngestDocument`, `QuerySync`, `CommitSync`, `ExportCorpus`, `DeleteCorpus`.
- Repository interfaces: `DocRepo`, `ChunkRepo`, `SyncOpRepo`, `VaultRepo`.

### 4.3 `:server:ingest`
- **Parse** (PDF/office/text) → **extract** (entities, facts, summary) → **chunk** →
  **embed** (server-side model or delegated on-device embedding — see ADR-006).
- Runs as **Spring ApplicationEvents + `@Async`** or a **Quartz**-driven queue; per-doc
  state machine `queued→parsing→extracted→embedded→ready|failed`, persisted so a restart
  resumes (NFR-REL-1).
- Idempotent on (content hash) — same as the on-device pipeline (`07-ingestion.md`).

### 4.4 `:server:sync`
- **E2E encryption**: the client encrypts each object with a **device-held key**
  (Keystore-wrapped). The server stores `ciphertext + tag + checksum + op vector clock`;
  it **cannot** decrypt. This is the core privacy property (NFR-SEC-2).
- **Op-based log** (`SyncOp`) with a **vector clock** for convergence; conflicts are
  surfaced, not auto-resolved (NFR-REL-3). At-least-once delivery + idempotent commit.

### 4.5 `:server:persistence`
- **Spring Data JDBC** (not JPA) for most tables — Keepsake's graph is shallow and we
  want explicit SQL + Flyway ownership. JPA reserved for `User`/`Vault` if ORM is needed.
- **pgvector** column on `chunk` for server-side embeddings when used (ADR-006).
- **Flyway** owns all schema migrations in `:server:persistence/src/main/resources/db/migration`
  (`V{n}__*.sql`). The Room migrations in `:core:database` are the **client** mirror.

### 4.6 `:server:security`
- Spring Security: **stateless JWT (RS256)** for API authN; **per-user, per-scope**
  authorization; opaque, per-user **key vault** for sync key material (NFR-SEC-5).
- **No anonymous read/write** (NFR-SEC-5); all routes require auth except
  `/health` and static `/api/openapi.json`.

### 4.7 `:server:app`
- `@SpringBootApplication`, component scan, config (Kotlin `@ConfigurationProperties`),
  OpenAPI endpoint, graceful shutdown.

## 5. Configuration & profiles

| Profile | Purpose |
|---|---|
| `local` | H2 or local Postgres, in-memory vector store, no TLS — dev only |
| `test` | Testcontainers Postgres + pgvector, deterministic crypto fixtures |
| `prod` | Postgres + pgvector, TLS, real JWT keys, rate limits |

`application-{profile}.yml` in `:server:app`. Secrets come from the environment, never
committed.

## 6. Data layer (links to `05-database-erd.md`)

PostgreSQL tables (server) and Room tables (client) share **logical** schema; physical
types differ (pgvector vs binary, timestamptz vs epoch). The shared **domain entities**
in `:server:domain` / `:core:model` are the single source of truth; both sides map to it.

## 7. Observability & ops

- **Micrometer** + OpenTelemetry traces; structured **JSON logs**; **no PII in logs**
  (NFR-SEC-3) — log ids/hashes only, never document content.
- `/actuator/health`, `/actuator/info`; readiness gates on DB + crypto.
- CI: `:server` runs `./gradlew test` (unit) + `:server:testcontainers` (integration with
  real Postgres+pgvector) before merge.

## 8. Build & run

```
:server:app  →  single fat jar (bootJar)
Dockerfile    →  jlink/JRE-based image (not full JDK), runs on Postgres 16 + pgvector
migrations    →  Flyway runs on startup (guarded, single-node)
```

## 9. Testing seams (links to `10-testing-strategy.md`)

- `:server:domain` + `:server:common`: pure JVM, JUnit 5 + MockK.
- `:server:ingest`: parse/extract/chunk unit tests on fixture documents.
- `:server:persistence`: Testcontainers Postgres+pgvector; Flyway migrations run in-test.
- `:server:api`: MockMvc / WebTestClient against real controllers + stub domain.

## 10. As built (Prompt 13)

The foundation is implemented and documented in more detail in
`docs/BACKEND_ARCHITECTURE.md`, `docs/API.md` and `docs/SECURITY.md`.

Decisions taken while building:

- **Spring Boot 3.4.1, not 4.x.** Spring Boot 4 was not stable with the selected
  Spring Security, springdoc and Kotlin ecosystem at implementation time. The project
  stays on the latest stable 3.4 release. Java source and bytecode target 17 because
  the development host runs JDK 17; the Docker image uses Java 21 LTS for runtime.
- **Spring Data JPA for all current tables.** ADR-004 reserved JPA for `User` and
  `Vault` and preferred Spring Data JDBC for the rest. The first schema is small and
  the entity graph is simple, so one mapping technology is less code. Flyway still
  owns the schema and Hibernate only validates it. A later milestone can move a hot
  read to JDBC without changing the domain interface.
- **No pgvector use yet.** The extension is available in the development image but no
  vector column is created, because ingestion and embeddings are later milestones.
- **Feature packages inside technical modules.** `identity`, `accounts`, `documents`,
  `metadata`, `entities`, `events` and `relationships` are packages, not extra Gradle
  modules. This keeps the module count small and the dependency rule enforceable.
- **Self contained tokens.** The initial account system issues its own JWTs and
  rotating opaque refresh tokens. The migration path to OIDC is documented in
  `docs/SECURITY.md`.
