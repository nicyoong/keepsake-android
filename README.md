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

This milestone establishes the project foundation only. No business features are
implemented yet.

## Prerequisites

- JDK 17 or 21 for the Android build toolchain. This machine has Java 25 only, so the
  Android Gradle wrapper will use the installed JDK. See `PROJECT_STATUS.md` for the
  build verification results on this host.
- Android SDK with a recent platform and build tools. Set the SDK location in
  `android/local.properties`:

      sdk.dir=C:/path/to/Android/Sdk

  Do not commit `local.properties`.
- Docker for the backend PostgreSQL stack (see `infrastructure/README.md`).
- A network connection so Gradle can download the wrapper and dependencies.

