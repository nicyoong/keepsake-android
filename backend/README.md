# Keepsake backend

A Kotlin and Spring Boot modular monolith that stores account, document metadata,
entity, event and relationship records for the optional server. The Android app stays
offline first; nothing here is required for import, browsing, search, the timeline or
the knowledge graph.

## Requirements

- JDK 17 or 21.
- PostgreSQL 16 through Docker Compose, or an existing database.
- No Docker is required for the tests: they start an embedded PostgreSQL server.

## Start the stack

    cd infrastructure
    cp .env.example .env
    docker compose up -d

The backend listens on http://localhost:8080. Check it with:

    curl http://localhost:8080/api/v1/health

Flyway runs the migration on startup. Swagger UI is at
http://localhost:8080/swagger-ui.html in the local profile and is disabled in the
production profile.

## Run without Docker

    cd backend
    ./gradlew :server:app:bootRun

The local profile expects `localhost:5432/keepsake` with user and password
`keepsake`. Override `DATABASE_URL`, `DATABASE_USER` and `DATABASE_PASSWORD`.

## Configuration

| Variable | Purpose |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `local`, `test` or `prod` |
| `DATABASE_URL` | JDBC URL, for example `jdbc:postgresql://localhost:5432/keepsake` |
| `DATABASE_USER` | database user |
| `DATABASE_PASSWORD` | database password |
| `KEEPSAKE_JWT_SECRET` | HMAC secret, at least 32 bytes, required in production |
| `KEEPSAKE_ALLOWED_ORIGINS` | comma separated CORS origins, empty means none |
