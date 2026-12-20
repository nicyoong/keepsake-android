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
| `KEEPSAKE_JWT_KEY_ID` | key id for new access tokens, default `1` |
| `KEEPSAKE_JWT_PREVIOUS_SECRETS` | old JWT secrets as `id:secret` pairs for rotation |
| `KEEPSAKE_SYNC_CURSOR_SECRET` | HMAC secret for sync cursors, required in production |
| `KEEPSAKE_SYNC_CURSOR_KEY_ID` | key id for new sync cursors, default `1` |
| `KEEPSAKE_SYNC_PREVIOUS_CURSOR_SECRETS` | old cursor secrets as `id:secret` pairs |
| `KEEPSAKE_ALLOWED_ORIGINS` | comma separated CORS origins, empty means none |
| `KEEPSAKE_AUTH_ATTEMPTS_PER_MINUTE` | login and registration rate limit per client |
| `KEEPSAKE_API_REQUESTS_PER_MINUTE` | API request quota per account, default `300` |
| `KEEPSAKE_SCANNER_HOST`, `KEEPSAKE_SCANNER_PORT` | ClamAV scanner address, required in production |
| `KEEPSAKE_PASSWORD_RESET_OUTBOX` | local directory for reset messages; production must use a real mail adapter |

Never commit a real secret. The local profile default is a development placeholder.

## Tests

    cd backend
    ./gradlew build

Unit tests cover the domain services, JWT, passwords, rate limiting and controllers.
`EmbeddedPostgresApplicationTest` starts an embedded PostgreSQL server, runs Flyway,
validates the JPA mappings and checks registration, login, refresh rotation, account
isolation and cross-account relationship rejection. `ApplicationContextTest` uses
Testcontainers and skips when Docker is absent.

## Database reset (development only)

    cd infrastructure
    docker compose down -v

This deletes the local volume and all development data.

## Module boundaries

| Module | Responsibility |
|---|---|
| `:server:common` | error model, pagination, no framework |
| `:server:domain` | account, document, entity, event and relationship rules and repository interfaces |
| `:server:persistence` | JPA entities, Spring Data repositories and the Flyway migration |
| `:server:security` | JWT, Argon2, refresh tokens, filters, Spring Security configuration |
| `:server:api` | controllers, DTOs, error mapping and OpenAPI |
| `:server:app` | composition root, configuration and startup |
| `:server:ingest`, `:server:sync` | reserved for later milestones |

More detail is in `docs/BACKEND_ARCHITECTURE.md`, `docs/API.md` and
`docs/SECURITY.md`.
