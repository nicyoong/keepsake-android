# Keepsake

A personal information intelligence platform. Import documents, extract structured
information, organize knowledge, search across personal information, discover
relationships, and retrieve answers through evidence based AI assistance.

This repository is a monorepo:

    keepsake/
    ├── android/        Jetpack Compose + Clean Architecture app (Kotlin)
    ├── backend/        Spring Boot modular monolith (Kotlin)
    ├── infrastructure/ Docker Compose for local development
    └── docs/           Engineering blueprint and architecture decision records

## Repository layout and architecture

The full engineering blueprint lives in `docs/`. Start with `docs/00-blueprint-index.md`.
Key decisions (see `docs/12-adrs/`):

- Modular monolith backend, one deployable (`docs/04-backend-architecture.md`).
- Local first Android app; the server is an optional encrypted sync extension
  (`docs/03-android-architecture.md`, `docs/08-sync.md`).
- Shared logical data model; Room on device, PostgreSQL and pgvector on server
  (`docs/05-database-erd.md`).
- Versioned REST API under `/api/v1`, RFC 7807 errors (`docs/06-api-contracts.md`).
- Evidence only answers: every claim cites a source span (`docs/07-ingestion.md`,
  `docs/09-security-threats.md`).

## What Keepsake does

Keepsake is an offline first personal information manager. It imports PDF, PNG and
JPEG documents, extracts text on the device, finds dates, amounts, entities and
relationships, builds a timeline, searches the local library and answers questions
with citations from stored evidence. An optional Spring Boot backend provides
accounts, document storage, sync, automation and account export and deletion.

## Current status

The app and backend build and their local tests pass. The Android UI has no login,
onboarding or privacy preference screen yet, so backend account, sync and automation
flows cannot be completed from the app. Android sync handles documents only. The
backend connects as the table owner, so row level security is not enforced.
See `docs/SECURITY_REMEDIATION_STATUS.md` and `docs/FINAL_ENGINEERING_REPORT.md`.

## System architecture

- Android is a local first Compose app with Room storage. Import, OCR, extraction,
  search, graph, timeline, reminders and assistant run on the device.
- The backend is a Spring Boot modular monolith with Flyway owned PostgreSQL and
  encrypted filesystem object storage under `/api/v1`.
- Document objects are AES-256-GCM encrypted per upload part. Release network traffic
  must use HTTPS; only debug builds allow cleartext to the emulator host.
- WorkManager runs import, processing, reminders, transfers, sync and automation with
  durable state. Retry policies are bounded.
- Backend drift is handled with optimistic concurrency, account scoped tokens and a
  signed sync cursor. Android currently applies document sync records only.

## Technology stack

| Layer | Technology |
|---|---|
| Android UI | Kotlin 2.0.20, Jetpack Compose, Material 3, Navigation Compose |
| Android data | Room 2.7.1, bundled SQLite 3.46.0 with FTS5, WorkManager, Hilt |
| Android network | Retrofit, OkHttp, kotlinx serialization, Android Keystore token store |
| Backend | Kotlin 2.0.21, Spring Boot 3.4.1, Spring Security, Spring JDBC and JPA |
| Database | PostgreSQL 16 with pgvector image, Flyway 10.20.1 |
| Build | Gradle 8.14 for Android, Gradle 9.0.0 for backend, JDK 17 |
| Delivery | Docker multi stage image, Compose, GitHub Actions |

## Prerequisites

- JDK 17 for the Android and backend builds. Newer JDKs can fail with AGP 8.7.3 and
  Kotlin 2.0.
- Android SDK with platform 37 and build tools. Set the SDK path in
  `android/local.properties`. Do not commit that file.

      sdk.dir=C:/path/to/Android/Sdk

- Docker Engine and Compose v2 for the local PostgreSQL and backend stack.
- A network connection for the first Gradle wrapper and dependency download.

## Environment configuration

- Backend local and test profiles supply development defaults in
  `backend/server/app/src/main/resources/application.yml`. Never use them in production.
- The `prod` profile requires external values for the database, JWT secret, sync cursor
  secret, storage encryption key, allowed origins and scanner host. Copy
  `deploy/keepsake.env.example` and see `docs/PRODUCTION_DEPLOYMENT.md`.
- Android release signing and version values come from environment variables and Gradle
  properties. See `docs/ANDROID_RELEASE.md`. Never commit a keystore or password.

## Android startup

    cd android
    ./gradlew :app:assembleDebug

The debug APK is `android/app/build/outputs/apk/debug/app-debug.apk`. Install it on a
connected device or emulator with `adb install -r` and start Keepsake. The app works
without a backend. Debug builds may use HTTP to `10.0.2.2:8080`; release builds block
cleartext traffic. The app has no login screen yet, so backend account flows need a
client such as curl or another test client.

## Backend and database startup

Start the local PostgreSQL and backend stack:

    cd infrastructure
    docker compose up -d

The local compose file uses development defaults only. Flyway creates the schema on
first start. PostgreSQL 16 with pgvector stores data in the named volume
`pgvector_data`. Check health:

    curl http://localhost:8080/api/v1/health/live
    curl http://localhost:8080/api/v1/health/ready

`ready` runs a database check and returns 503 when the database is unavailable. Build
the backend jar with `cd backend && ./gradlew build`. The jar is
`backend/server/app/build/libs/keepsake-server.jar`. Swagger UI is at
`http://localhost:8080/swagger-ui.html` in the local profile and needs an access token.
The production profile disables it. For a production-like stack use
`deploy/docker-compose.prod.yml` and `docs/PRODUCTION_DEPLOYMENT.md`.

## Database setup

- Flyway owns PostgreSQL migrations V1 to V14 under
  `backend/server/persistence/src/main/resources/db/migration`.
- Embedded PostgreSQL tests run the real migrations. Android Room tests cover upgrades
  from supported earlier versions. Room schema JSON export is currently git ignored.
- Never edit an applied Flyway migration. Add a new migration with a compatibility plan.
- Local compose exposes PostgreSQL on port 5432 for development. The production compose
  file does not publish a database port.

## Running tests

Backend build and all backend tests:

    cd backend
    ./gradlew build --console=plain

Android all module unit tests, lint and debug build:

    cd android
    ./gradlew testDebugUnitTest :app:lintDebug :app:assembleDebug \
      -x checkDebugUnitTestAarMetadata -x checkReleaseUnitTestAarMetadata \
      -x checkDebugAarMetadata -x checkReleaseAarMetadata --console=plain

The metadata exclusions are required because AGP 8.7.3 does not understand compile SDK
37 metadata. Script tests use fake tools or temporary files and do not need Docker:

    for test in scripts/test_*.sh; do bash "$test" || exit 1; done

Some checks, such as real CVE scans, need external tools or network access. Review
`docs/CI_CD.md` and `docs/DEPENDENCY_SECURITY.md` for the exact CI steps and limits.

## Project status

See `PROJECT_STATUS.md` for completed milestones, current structure, technology
versions, build verification results, known issues, and the next milestone.

## Code quality

- Kotlin formatting follows `android/.editorconfig` and `backend/.editorconfig`.
- The backend uses ktlint and detekt.
- Dependency management uses Gradle version catalogs in both `android` and `backend`.

## Security

Do not commit real secrets or passwords. The backend reads credentials from the
environment; the default `local` profile uses placeholder values that the
infrastructure compose file overrides.
