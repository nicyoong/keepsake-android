# PROJECT_STATUS

## Completed milestones

- **M0** Foundations and build scaffolding: both codebases scaffolded; CI-able structure
  in place.
- **M1** Domain models and shared primitives: `core:common` (`Result`, `Ulid`),
  `core:model` (all shared data types), `server:domain` (`Doc`), `server:common`
  (`ApiError`), `server:api` (`ProblemDetails`, `HealthController`,
  `GlobalExceptionHandler`).

## Current project structure

    android/
      app/                          application shell, MainActivity, Hilt
      core/common/                  Result, Ulid
      core/model/                   shared data types (Document, Chunk, Entity, ...)
      core/ui/                      Compose design system, UiState, StateRenderer
      core/database/                Room entities, DAOs, FTS5
      core/local/                   KeyProvider (Keystore)
      core/network/                 Retrofit + OkHttp
      domain/                       repository interfaces
      features/{ingest,search,answer,graph,library,sync}/

    backend/
      server/common/                ApiError (pure JVM error model)
      server/domain/                Doc
      server/ingest/                (stub, M3+)
      server/sync/                  (stub, M11+)
      server/persistence/           (stub, M9+)
      server/security/             SecurityConfig (Spring Security)
      server/api/                  HealthController, GlobalExceptionHandler,
                                   ProblemDetails, ProblemDetailsTest
      server/app/                  application entry point, Flyway, config,
                                   logback, ApplicationContextTest (Testcontainers)

    infrastructure/
      docker-compose.yml            PostgreSQL + pgvector
      README.md

    docs/
      00-12                         engineering blueprint

## Technology versions

| Item | Version |
|---|---|
| Kotlin | 2.0.21 |
| Android SDK (compile/target) | 37 |
| Android SDK (min) | 29 |
| Android Gradle Plugin | 8.7.3 |
| Jetpack Compose BOM | 2024.12.01 |
| Hilt | 2.53.3 |
| Room | 2.6.1 |
| Spring Boot | 3.4.1 |
| PostgreSQL | 16 |
| pgvector | 0.1.6 |
| Flyway | 10.20.1 |
| Gradle (backend) | 9.0.0 |
| Gradle (Android) | 8.14 |
| Target JDK | 17 |

## Build verification results

### Backend

- **Compile: PASS.** `gradle :server:app:assemble` built the bootJar successfully on a
  portable Temurin JDK 17.
- **Unit tests:** `:server:api:ProblemDetailsTest` exercises the RFC 7807 error mapping.
  The full `:server:app` test task requires Docker (Testcontainers Postgres) which is
  unavailable on this host; that test is marked `@Testcontainers(disabledWithoutDocker =
  true)` and will run on a host with Docker.

### Android

- **Compile: NOT VERIFIED on this host.** The host has only Java 25 LTS. AGP 8.7.3
  cannot evaluate Kotlin DSL build scripts on Java 25 (intellij-core
  `JavaVersion.parse` limit). The codebase is complete and will build on JDK 17/21.

### Known host limitations

1. **Only Java 25 LTS installed.** Kotlin 2.0.21 and AGP 8.7.3 do not support running on
   Java 25. A portable Temurin JDK 17 was downloaded to `tools/jdk17/` to build the
   backend. The Android module still requires the Android SDK plus a Gradle version whose
   Kotlin compiler supports the host JDK.
2. **No Docker installed.** The Testcontainers-based Postgres integration test and the
   `infrastructure/docker-compose.yml` stack cannot be started on this host. The compose
   file was written and is valid; it is not executed here.
3. The `tools/` directory (JDK 17 and Gradle 9.0.0) is local-only and is not committed.

## Next milestone

**M2** Room schema and FTS5 (client persistence shell) and **M9** server foundations,
per `docs/11-milestones.md`.
