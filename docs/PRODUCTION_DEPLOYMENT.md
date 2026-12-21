# Production deployment

This guide describes a single host deployment. It is a template. No Docker build,
compose run or TLS setup was executed in this workspace.

## Architecture

    Internet -> TLS reverse proxy -> 127.0.0.1:8080 backend -> private PostgreSQL
                                                         -> object storage volume

- One backend container runs the Spring Boot jar with profile `prod`.
- PostgreSQL stays on the internal compose network and publishes no host port.
- Document objects live in the `keepsake_objects` volume mounted at
  `/var/lib/keepsake/objects`.
- Database data lives in the `postgres_data` volume.

## Prerequisites

- A Linux host with Docker Engine and Docker Compose v2.
- A domain name and TLS certificate for the reverse proxy.
- A secret store for `deploy/keepsake.env` or an injected environment file.
- A backup target and an installed backup timer. See `docs/BACKUP_AND_RECOVERY.md`.
- A ClamAV compatible scanner reachable from the backend. Production requires it by
  default with `KEEPSAKE_SCANNER_REQUIRED=true`.

## Build the image

    docker build -t keepsake-server:1.0.0 backend

The image uses a multi stage build, runs as user `keepsake` with uid 10001 and has a
readiness health check on `GET /api/v1/health/ready`.

## Configure secrets

1. Copy `deploy/keepsake.env.example` to `deploy/keepsake.env` on the host.
2. Set owner only permissions: `chmod 600 deploy/keepsake.env`.
3. Fill every value. Passwords and keys must not be defaults.
4. Export the compose substitution values before starting compose. Compose reads
   `${NAME}` from the shell or a `.env` file, not from `env_file`.

Example:

    set -a
    . deploy/keepsake.env
    set +a
    export KEEPSAKE_VERSION=1.0.0
    docker compose -f deploy/docker-compose.prod.yml up -d

## Verify

    curl -fsS http://127.0.0.1:8080/api/v1/health/live
    curl -fsS http://127.0.0.1:8080/api/v1/health/ready
    docker compose -f deploy/docker-compose.prod.yml ps

Liveness must return `status=ok`. Readiness must return `status=ok` after Flyway
finishes. Readiness returns 503 with no internal detail when the database is not ready.

## Reverse proxy

Terminate TLS at the proxy and forward only to `127.0.0.1:8080`. Limit request body
size above the configured 200 MiB storage limit, set slow upload timeouts and pass the
client address with trusted proxy headers. The repository has sample nginx and WAF
configuration under `deploy/`; review them before use.

## Upgrades and rollback

1. Take a backup and verify its checksums.
2. Build and tag the new backend image and Android artifacts with the release version.
3. Run `docker compose -f deploy/docker-compose.prod.yml up -d`.
4. Confirm both health routes and check logs for migration errors.
5. Roll back the image tag only when no destructive migration was applied. Flyway
   migrations are forward only, so restore the database backup for a schema rollback.

## Resource and security limits

- Compose limits both services. Adjust limits to measured host capacity.
- The backend port binds to localhost only.
- Secrets are not baked into the image.
- Log files roll at 50 MB with 14 days of history and a 1 GB total cap.
- The server still connects as the table owner, so row level security is not enforced.
- The least privilege database role script exists but is not activated.
- Real email delivery, MFA and OIDC are not implemented.
- This deployment was text checked, not executed on a Docker host.
