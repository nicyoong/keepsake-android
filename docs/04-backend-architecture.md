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
