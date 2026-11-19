# Keepsake local infrastructure

## Prerequisites

- Docker and Docker Compose installed and running.

## Start the PostgreSQL + pgvector stack

    docker compose up -d

## Wait for readiness

    docker compose ps
    # The pgvector service shows health status "healthy" when ready.

    docker compose logs -f pgvector
    # Watch until "ready to accept connections" appears.

## Connect

    psql -h localhost -p 5432 -U keepsake -d keepsake

## Stop

    docker compose down

## Notes

- The Postgres data volume is persisted to a Docker named volume `pgvector_data`.
- To fully reset, run `docker compose down -v` (destructive).
- The backend `local` profile in `application.yml` points to `localhost:5432/keepsake`
  with user/password `keepsake`/`keepsake`. Override via environment variables for
  production.
