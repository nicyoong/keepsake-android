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
  health, register, login, refresh, logout and password reset routes.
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
| `AUTH_INVALID_CREDENTIALS` | 401 |
| `AUTH_INVALID_REFRESH_TOKEN` | 401 |
| `AUTH_INVALID_RESET_TOKEN` | 400 |
| `FORBIDDEN` | 403 |
| `RELATIONSHIP_ENDPOINT_NOT_OWNED` | 403 |
| `DOCUMENT_NOT_FOUND`, `ENTITY_NOT_FOUND`, `EVENT_NOT_FOUND`, `RELATIONSHIP_NOT_FOUND` | 404 |
| `ACCOUNT_NOT_FOUND` | 404 |
| `EMAIL_ALREADY_REGISTERED` | 409 |
| `ENTITY_ALREADY_EXISTS` | 409 |
| `RELATIONSHIP_EXISTS` | 409 |
| `DOCUMENT_CLIENT_ID_CONFLICT` | 409 |
| `RATE_LIMITED` | 429 |
| `INTERNAL` | 500 |

## 3. Authentication and account

| Method | Path | Auth | Success | Purpose |
|---|---|---|---|---|
| POST | `/auth/register` | no | 201 | create an account and return a token pair |
| POST | `/auth/login` | no | 200 | exchange credentials for a token pair |
| POST | `/auth/refresh` | no | 200 | rotate the refresh token and return a new pair |
| POST | `/auth/logout` | no | 204 | revoke one refresh token |
| POST | `/auth/password-reset/request` | no | 202 | request a password reset message |
| POST | `/auth/password-reset/confirm` | no | 204 | set a new password with a reset token |
| GET | `/account` | yes | 200 | read the signed in account |
| PATCH | `/account` | yes | 200 | change the display name |
| POST | `/account/deactivate` | yes | 200 | deactivate the account and revoke its sessions |

Register body:

    {"email":"ada@example.com","password":"correct horse 42","displayName":"Ada"}

Password rules: 12 to 128 characters, at least one letter and one digit. The password
hash is Argon2id and is never returned or logged. Login failures use one message for a
wrong password and an unknown email.

Token response:

    {
      "tokenType": "Bearer",
      "accessToken": "eyJ...",
      "refreshToken": "opaque-value",
      "accessTokenExpiresAt": "2026-01-01T10:15:00Z",
      "refreshTokenExpiresAt": "2026-01-31T10:00:00Z",
      "user": {"id":"...","email":"ada@example.com","displayName":"Ada","status":"ACTIVE",
               "createdAt":"2026-01-01T10:00:00Z","updatedAt":"2026-01-01T10:00:00Z"}
    }

Access tokens last 15 minutes by default. Refresh tokens last 30 days and rotate on
every refresh; the old token is revoked and a replayed token is rejected.

## 4. Documents

| Method | Path | Success | Purpose |
|---|---|---|---|
| POST | `/documents` | 201 | create metadata |
| GET | `/documents?page=&size=` | 200 | list the account documents |
| GET | `/documents/{id}` | 200 | read one document |
| PATCH | `/documents/{id}` | 200 | change client supplied fields |
| DELETE | `/documents/{id}` | 204 | soft delete |

Create body:

    {
      "title": "Lease",
      "originalFilename": "lease.pdf",
      "mimeType": "application/pdf",
      "fileSize": 1024,
      "documentType": "PDF",
      "creationDate": "2026-01-01",
      "lastModifiedAt": "2026-01-02T09:00:00Z",
      "tags": ["home"],
      "clientId": "android-document-id"
    }

The server manages `processingStatus`, `createdAt`, `updatedAt` and `version`. A client
may change `title`, `originalFilename`, `mimeType`, `fileSize`, `documentType`,
`processingStatus`, `tags`, `creationDate` and `lastModifiedAt`. Binary content is not
uploaded in this milestone.

## 5. Entities

| Method | Path | Success | Purpose |
|---|---|---|---|
| POST | `/entities` | 201 | create a normalized entity |
| GET | `/entities?page=&size=` | 200 | list entities |
| GET | `/entities/{id}` | 200 | read one entity |
| PATCH | `/entities/{id}` | 200 | change kind, name, aliases or confidence |
| DELETE | `/entities/{id}` | 204 | archive the entity |

`kind` uses the Android names: `PERSON`, `ORG`, `DATE`, `AMOUNT`, `LOCATION`, `PRODUCT`,
`EVENT`, `ASSET`, `FINANCIAL_ACCOUNT`, `CUSTOM`, `GENERIC`. The pair of kind and
normalized name is unique for the account. The normalized name is derived on the server
and is not part of a response.

## 6. Events

| Method | Path | Success | Purpose |
|---|---|---|---|
| POST | `/events` | 201 | create an event |
| GET | `/events?page=&size=` | 200 | list events |
| GET | `/events/{id}` | 200 | read one event |
| PATCH | `/events/{id}` | 200 | change an event |
| DELETE | `/events/{id}` | 204 | soft delete |

A date-only event sends `eventDate` and `allDay: true` with no instant. A timed event
sends `startAt`, a valid `timezone`, `allDay: false` and optionally `endAt`. A request
that mixes the two shapes is rejected with 400. The server never converts a date-only
value to a UTC midnight instant.

## 7. Relationships

| Method | Path | Success | Purpose |
|---|---|---|---|
| POST | `/relationships` | 201 | create a directed edge |
| GET | `/relationships?page=&size=` | 200 | list edges |
| GET | `/relationships/{id}` | 200 | read one edge |
| DELETE | `/relationships/{id}` | 204 | delete an edge |

    {
      "sourceType": "DOCUMENT",
      "sourceId": "0f5c...",
      "targetType": "ENTITY",
      "targetId": "9a12...",
      "relationshipType": "REFERENCES",
      "confidence": 0.8,
      "documentId": "0f5c..."
    }

`sourceType` and `targetType` are `DOCUMENT`, `ENTITY` or `EVENT`. The relationship type
uses the Android names, for example `OWNED_BY`, `ISSUED_BY`, `REFERENCES`,
`RELATED_TO`, `COVERED_BY`. Direction is always stored. Both endpoints must belong to
the caller; a self link is rejected.

## 8. Health and OpenAPI

| Method | Path | Auth | Purpose |
|---|---|---|---|
| GET | `/api/v1/health` | no | application health |
| GET | `/actuator/health` | no | Spring Boot health |
| GET | `/v3/api-docs` | yes | OpenAPI 3 document |
| GET | `/swagger-ui.html` | yes | Swagger UI, local and test profiles |

OpenAPI and Swagger UI routes require a valid access token. The production profile sets
`springdoc.api-docs.enabled=false` and `springdoc.swagger-ui.enabled=false`. The OpenAPI
document declares the bearer scheme. A production deployment should keep the docs route
behind the network perimeter.

## 9. Examples

Register and create a document:

    TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/register \
      -H 'Content-Type: application/json' \
      -d '{"email":"ada@example.com","password":"correct horse 42","displayName":"Ada"}' \
      | sed -n 's/.*"accessToken":"\([^"]*\)".*/\1/p')

    curl -X POST http://localhost:8080/api/v1/documents \
      -H "Authorization: Bearer $TOKEN" \
      -H 'Content-Type: application/json' \
      -d '{"title":"Lease","originalFilename":"lease.pdf","mimeType":"application/pdf","documentType":"PDF"}'

## 10. Synchronization and devices

All routes require the bearer access token and are scoped to its account.

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/v1/sync/push` | Apply up to 100 operations, each in its own transaction |
| GET | `/api/v1/sync/pull?cursor=&limit=` | Read a sequence ordered change page |
| GET | `/api/v1/sync/status` | Latest sequence and last successful device sync |
| POST | `/api/v1/devices` | Register this install under the account |
| GET | `/api/v1/devices` | List the account devices |
| DELETE | `/api/v1/devices/{deviceId}` | Deactivate a device |

Push outcomes are `ACCEPTED`, `ALREADY_APPLIED`, `CONFLICT`, `VALIDATION_REJECTED`,
`UNAUTHORIZED` and `RETRYABLE_FAILURE`. The cursor is opaque, HMAC signed and account
scoped. `docs/SYNC_PROTOCOL.md` has the envelopes, limits and cursor rules.

## 11. Document binaries

All routes need the bearer access token and are scoped to its account. A foreign
document or upload id returns 404.

| Method | Path | Success | Purpose |
|---|---|---|---|
| POST | `/api/v1/documents/{documentId}/uploads` | 201 | start a resumable upload session |
| GET | `/api/v1/uploads/{uploadId}` | 200 | read session state and stored parts |
| POST | `/api/v1/uploads/{uploadId}/parts?partNumber=n` | 200 | send one part as raw bytes |
| POST | `/api/v1/uploads/{uploadId}/complete` | 200 | verify the object and create a version |
| DELETE | `/api/v1/uploads/{uploadId}` | 204 | cancel and release the reservation |
| GET | `/api/v1/documents/{documentId}/versions` | 200 | list binary versions |
| POST | `/api/v1/documents/{documentId}/downloads` | 201 | create a short lived download |
| GET | `/api/v1/downloads/{downloadId}` | 200 or 206 | stream the bytes, one range allowed |
| GET | `/api/v1/storage/usage` | 200 | quota limit, used, reserved and available |

Create an upload:

    {"expectedSize": 1024, "sha256": "<64 hex>", "mimeType": "application/pdf",
     "originalFilename": "lease.pdf", "deviceId": "optional"}

The response contains `uploadId`, `partSize`, `expectedParts`, `uploadedBytes`,
`nextPartNumber`, `expiresAt` and the stored part list. A repeated create with the same
document, size and checksum returns the active session, so a retry is safe.

A part request body is the raw part bytes, not JSON or multipart form data. The required
header `X-Part-SHA256` is the lowercase SHA-256 of those bytes. A repeated identical part
returns `alreadyStored: true`. A different body for an existing part number returns 409
`PART_ALREADY_EXISTS`.

Complete returns the new version id, version number, state, file size, checksum, MIME
type, original filename and encryption algorithm. It returns 400 `UPLOAD_INCOMPLETE` when
a part is missing, 409 `UPLOAD_EXPIRED` when the session ended and 409 `QUOTA_EXCEEDED`
when the reservation could not be made.

The download response carries `Content-Length`, `Content-Type`, `Accept-Ranges`,
`ETag`, `X-Content-SHA256` and a sanitized `Content-Disposition`. A `Range: bytes=a-b`
request returns 206 with `Content-Range`. Download ids expire after five minutes by
default and are never public object URLs.

Stable storage error codes: `UNSUPPORTED_MEDIA_TYPE`, `INVALID_CHECKSUM`,
`FILE_TOO_LARGE`, `TOO_MANY_PARTS`, `INVALID_PART`, `PART_SIZE_MISMATCH`,
`PART_CHECKSUM_MISMATCH`, `PART_ALREADY_EXISTS`, `PART_TOO_LARGE`,
`UPLOAD_INCOMPLETE`, `UPLOAD_NOT_ACTIVE`, `UPLOAD_EXPIRED`, `UPLOAD_COMPLETED`,
`QUOTA_EXCEEDED`, `DOCUMENT_NOT_AVAILABLE`, `DOWNLOAD_NOT_FOUND`, `DOWNLOAD_EXPIRED`,
`INVALID_RANGE`, `STORAGE_UNAVAILABLE`.
## Assistant interfaces (device local)

The assistant adds no backend route and changes no REST contract. The backend remains a
metadata API. Assistant conversation, retrieval, policy and embedding data stay in
Room on the Android device.

Android domain contracts:

- `AssistantRunner.ask(...)` returns `Flow<AssistantStreamEvent>` with `Started`,
  `RetrievalProgress`, `PartialAnswer`, `Citations`, `Completed`, `Failed` and
  `Cancelled` events. `cancel(assistantMessageId)` requests cancellation.
- `AssistantRetrievalRepository` has bounded methods for fields, keyword, semantic,
  timeline, entities, conflicts and documents. Every call takes `accountId` and
  excluded document ids.
- `AnswerGenerator.generate(GenerationInput)` is the deterministic answer seam.
- `AiChatProvider` and `ProviderGateway` define the optional remote AI boundary.
  Provider output is validated as structured data before use.
- `AssistantRepository` and `AssistantPolicyRepository` persist conversations,
  messages, citations, feedback, executions and policy by account.

Local conversation screens use these interfaces through `AssistantViewModel` and
`AssistantOrchestrator`. Backend build and test verification for this branch passed
with `./gradlew build` and `./gradlew test`.


## Automation endpoints

All automation endpoints require a bearer token and use the token account id.

- `POST /api/v1/automation/events`: enqueue a validated domain event.
- `GET /api/v1/automation/rules`, `POST /api/v1/automation/rules`: list rules or create a
  rule from a built in template.
- `PATCH /api/v1/automation/rules/{id}/enabled`, `DELETE /api/v1/automation/rules/{id}`:
  pause, resume, or delete a rule.
- `GET /api/v1/automation/suggestions`,
  `POST /api/v1/automation/suggestions/{id}/approve` and
  `POST /api/v1/automation/suggestions/{id}/dismiss`: review suggestions.
- `GET /api/v1/automation/reminders` and `POST /api/v1/automation/reminders/{id}/complete`,
  `dismiss`, or `snooze`: manage reminders.
- `GET /api/v1/automation/notifications` and
  `POST /api/v1/automation/notifications/{id}/read` or `dismiss`: manage notifications.
- `GET /api/v1/automation/executions` and `GET /api/v1/automation/audit`: inspect workflow
  state and audit history with a bounded limit.

The scheduled backend job processes pending events and dispatches due notifications.
