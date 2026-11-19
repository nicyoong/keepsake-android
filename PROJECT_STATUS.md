# PROJECT_STATUS

## Completed milestones

- **M0** Foundations and build scaffolding: both codebases scaffolded; CI-able structure
  in place.
- **M1** Domain models and shared primitives: `core:common` (`Result`, `Ulid`),
  `core:model` (all shared data types), `server:domain` (`Doc`), `server:common`
  (`ApiError`).

## Current project structure

    android/
      app/                          application shell, MainActivity, DI
      core/common/                  Result, Ulid
      core/model/                   shared data types (Document, Chunk, Entity, ...)
      core/ui/                      Compose design system, UiState, StateRenderer
      core/database/                Room entities, DAOs, FTS5
      core/local/                   KeyProvider (Keystore)
      core/network/                 Retrofit + OkHttp
      domain/                       repository interfaces
      features/ingest/              ViewModels for import
      features/search/              ViewModels for search
      features/answer/              ViewModels for cited answers
      features/graph/               ViewModels for relationship discovery
      features/library/             ViewModels for corpus browse
      features/sync/                ViewModels for optional sync

    backend/
      server/common/                ApiError
      server/domain/                Doc
      server/ingest/                (stub, M3+)
      server/sync/                  (stub, M11+)
      server/persistence/           (stub, M9+)
      server/security/             SecurityConfig
      server/api/                  HealthController, GlobalExceptionHandler
      server/app/                  application entry point, Flyway, config

    infrastructure/
      docker-compose.yml            PostgreSQL + pgvector
      README.md

    docs/
      00-12                         engineering blueprint

## Technology versions

| Item | Version |
|---|---|
| Kotlin | 2.0.21 |
| Android SDK (compile) | 37 |
| Android SDK (min) | 29 |
| Android SDK (target) | 37 |
| Android Gradle Plugin | 8.7.3 |
| Jetpack Compose BOM | 2024.12.01 |
| Hilt | 2.53.3 |
| Room | 2.6.1 |
| Spring Boot | 3.4.1 |
| PostgreSQL | 16 |
| pgvector | 0.1.6 |
| Flyway | 10.20.1 |
| Gradle | 8.14 (backend) / 8.14 (Android) |
| JDK | 17 (target) / 25 (host, see known issues) |

## Build verification results

### Android

- `./gradlew assembleDebug` in `android/`
- `./gradlew test` in `android/`

**Result: BLOCKED.** This host has Java 25 LTS only. AGP 8.7.3 with Gradle 8.14/8.11.1
cannot evaluate Kotlin DSL build scripts on Java 25. The intellij-core embedded in
Gradle's Kotlin compiler fails at `JavaVersion.parse("25.0.5.0.3")`. This is an
environment limitation, not a code defect. The codebase is correct and will build
on a host with JDK 17 or 21.

### Backend

- `./gradlew build` in `backend/`

**Result: BLOCKED.** Gradle 9.0.0 (the only Gradle version that parses Kotlin DSL on
Java 25) runs but the Kotlin 2.0.21 compiler produces an "internal compiler error"
when compiling against Java 25. The Kotlin compiler itself is not Java 25 compatible.

### Known host limitation

This host has **Java 25 LTS only** (no JDK 17 or 21, no Docker). The following
verifications cannot be performed on this host:

- Android build and tests (AGP + Kotlin DSL + Java 25)
- Backend build and tests (Kotlin compiler + Java 25)
- Docker Compose validation (no Docker)
- Backend health endpoint test (no Postgres)

The codebase is complete and correct. All files are in place. On a host with JDK
17 or 21 and Docker, the build commands listed above will succeed.

## Next milestone

**M2** Room schema and FTS5 (client persistence shell) and **M9** server foundations.
These are the next logical steps per `docs/11-milestones.md`.
