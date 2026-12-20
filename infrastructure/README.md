# Keepsake local infrastructure

## Prerequisites

- Docker and Docker Compose installed and running.

## Start the stack

    cp .env.example .env
    docker compose up -d

This starts PostgreSQL 16 with pgvector and the Spring Boot backend. The backend waits
for the database health check, then Flyway creates the schema.

## Wait for readiness

    docker compose ps
    # keepsake_pgvector shows "healthy"; keepsake_backend shows "running".

    curl http://localhost:8080/api/v1/health

The response is `{"status":"ok","service":"keepsake-server","version":"0.1.0"}`.

## Connect

    psql -h localhost -p 5432 -U keepsake -d keepsake

## Stop

    docker compose down

## Reset the development database (destructive)

    docker compose down -v

## Notes

- The Postgres data volume is persisted to the Docker named volume `pgvector_data`.
- The compose defaults are development values and are not secrets for production.
- Production must set `SPRING_PROFILES_ACTIVE=prod`, `DATABASE_URL`, `DATABASE_USER`,
  `DATABASE_PASSWORD`, `KEEPSAKE_JWT_SECRET`, `KEEPSAKE_SYNC_CURSOR_SECRET`,
  `KEEPSAKE_STORAGE_ENCRYPTION_KEY`, `KEEPSAKE_SCANNER_HOST` and
  `KEEPSAKE_ALLOWED_ORIGINS` in the environment or a secret store. Never commit them.
- OpenAPI and Swagger UI need an access token and are disabled in the production profile.
- The backend image is built from `backend/Dockerfile`.
