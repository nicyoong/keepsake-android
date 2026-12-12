# Keepsake REST API v1

The server contract for account, document metadata, entity, event and relationship
records. The Android app does not need this API for local features.

## 1. Conventions

- Base path: `/api/v1`.
- JSON request and response bodies: `Content-Type: application/json`.
- Identifiers: UUID in JSON, except the optional document `clientId`, which is the
  Android record id.
- Dates: ISO 8601. `eventDate` is `YYYY-MM-DD`. Instants are RFC 3339 UTC, for example
  `2026-01-01T10:00:00Z`.
- Authentication: `Authorization: Bearer <access token>` on every route except the
  health, register, login, refresh and logout routes.
- Pagination: `?page=0&size=20`. `page` starts at 0; `size` is 1 to 100. The response is
  `{items, page, size, total, hasNext}`.
- Every response carries `X-Request-Id`. A supplied value is kept when it is 1 to 64
  characters of letters, digits, dot, underscore or hyphen.
- Validation failures: 400 with `fieldErrors`.
- Unknown resource or a resource of another account: 404, so the API does not disclose
  whether a foreign id exists.
- A relationship endpoint that the caller does not own: 403
  `RELATIONSHIP_ENDPOINT_NOT_OWNED`.

## 2. Error body

    {
      "code": "DOCUMENT_NOT_FOUND",
      "message": "Document not found",
      "status": 404,
      "fieldErrors": [{"field": "title", "message": "must not be blank"}],
      "correlationId": "8f4c2a0e-7e6f-4a53-9c31-0f0c1d2e3a4b",
      "timestamp": "2026-01-01T10:00:00Z"
    }

`fieldErrors` is empty when the failure is not a field validation. Internal exception
text and stack traces are never returned. Stable codes include:

| Code | Status |
|---|---|
| `VALIDATION_FAILED` | 400 |
| `WEAK_PASSWORD` | 400 |
| `MALFORMED_REQUEST` | 400 |
| `UNAUTHORIZED` | 401 |
