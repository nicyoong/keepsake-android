# Monitoring

This document describes what Keepsake emits today and what must be added before
production monitoring is complete.

## Health checks

- `GET /api/v1/health/live` proves the backend process is up. It does not touch the
  database.
- `GET /api/v1/health/ready` runs `SELECT 1` with a two second query timeout. It returns
  200 with `status=ok` or 503 with `status=unavailable`. It exposes no error detail.
- `GET /api/v1/health` remains as a compatibility route and returns the static status.
- Spring Boot Actuator health probes are enabled. Actuator, health, info and metrics
  routes require authentication except `/actuator/health` and `/actuator/info`.
  Health details and components are set to `never`.
- `/api/v1/health/live`, `/api/v1/health/ready` and `/actuator/health` are public.

## Logs

- Console and JSON file logs include timestamp, level, service name, thread, logger,
  correlation id, trace id field, operation field, outcome field and message.
- The JSON file rolls at 50 MB per file, keeps 14 days and has a 1 GB total cap.
- The backend returns a correlation id on error responses. Request filters populate
  the correlation id in the log context.
- Trace id, operation and outcome fields exist in the pattern, but the application does
  not populate them consistently outside existing correlation id handling. No
  OpenTelemetry or distributed trace exporter is configured.
- Logs must not contain passwords, tokens, keys, document content or private prompts.
  This depends on code review and the secret scan; no log redaction test suite exists.

## Metrics

- Spring Boot Actuator and Micrometer are on the classpath. Basic HTTP and JVM meters
  are available through the authenticated `/actuator/metrics` route.
- No Prometheus registry, scrape endpoint, time series database or dashboard exists.
- No custom meters exist yet for document processing latency, extraction failures,
  event lag, workflow failures, notification failures, sync failures, AI provider
  errors or storage failures. Use the database tables and logs to inspect them.
- A future deployment must add a metrics exporter and configure retention and access.

## Tracing

- No request spans are exported from Android, Spring Boot, workers, storage or AI
  providers.
- Add OpenTelemetry only with an approved privacy design. Do not add user content or
  document text as span attributes.

## Privacy limits

- Do not place document content, extracted fields, emails, prompts or tokens in logs,
  metrics labels or traces.
- Keep metrics labels bounded. Never use account id, document id or request path with
  identifiers as a label value.

## Open work

Production monitoring is incomplete until a metrics exporter, dashboards, log
aggregation, alert rules, backup monitoring and an on call owner are in place.
