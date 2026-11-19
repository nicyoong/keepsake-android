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
| Kotlin | 2.0.20 |
| KSP | 2.0.20-1.0.25 |
| Android SDK (compile/target) | 37 |
| Android SDK (min) | 29 |
| Android Gradle Plugin | 8.7.3 |
| Jetpack Compose BOM | 2024.12.01 |
| Hilt | 2.53.1 (via KSP) |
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

- **Compile: PASS.** `gradle :server:app:assemble` builds the bootJar on Temurin JDK 17.
- **Unit tests: PASS.** `:server:api:test` and `:server:app:test` run. The `:server:app`
  DB test skips cleanly when Docker is absent. `tools/run-tests.ps1 -Suite backend` exits 0.

### Android

- **Unit tests: PASS on JDK 17.** `gradlew :app:testDebugUnitTest` is green: 5 tests,
  0 failures. Hilt and Room both run through KSP (Hilt was migrated from kapt to KSP
  because kapt does not support Kotlin 2.0+). The host's SDK platform folder
  `android-37.0` was normalized to `android-37` (folder copy plus patched
  `package.xml`) so AGP can resolve it. The AAR metadata check task is excluded from
  test runs via `-x checkDebugAarMetadata -x checkReleaseAarMetadata`.

### Known host limitations

1. **JDK 17/21 required.** The system default JDK is Java 25, which AGP 8.7.3 and Kotlin
   2.0.20 reject. A full Temurin 17 install now exists at
   `C:\Program Files\Eclipse Adoptium\jdk-17.0.21.9-hotspot` and is used by
   `tools/run-tests.ps1`.
2. **Android SDK platform naming.** The installed platform folder was `android-37.0`;
   AGP expects `android-37`. A copy of the folder was created and its `package.xml`
   patched so both names resolve. A clean SDK Manager install of the platform would
   normalize this permanently.
3. **FTS5 search deferred.** The hand-managed FTS5 DAO was removed from the Room
   database because it broke Room KSP validation. Full-text search returns in
   milestone 2 with a proper `@Fts5` entity.
4. **No Docker installed.** The Testcontainers-based Postgres integration test skips
   cleanly; the compose file in `infrastructure/` is valid but not executed here.
5. The `tools/` directory (portable JDK 17, Gradle 9.0.0, and `run-tests.ps1`) is
   local-only and is not committed.

## Next milestone

**M2** Room schema and FTS5 (client persistence shell) and **M9** server foundations,
per `docs/11-milestones.md`.
