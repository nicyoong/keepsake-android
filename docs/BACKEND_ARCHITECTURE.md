# Keepsake backend architecture as built

This document describes the server foundation of Prompt 13. It is a modular monolith:
one deployable jar, explicit internal modules and no microservices. The Android app
remains the source of truth for every local workflow. The server stores account and
record metadata for a future synchronization milestone.

## 1. Modules

| Module | Responsibility | Depends on |
|---|---|---|
| `:server:common` | error model, pagination, no framework | none |
| `:server:domain` | account, document, entity, event and relationship rules and repository interfaces | common |
| `:server:persistence` | JPA entities, Spring Data repositories, adapters, Flyway migration | domain |
| `:server:security` | JWT issuing and validation, Argon2, refresh tokens, filters, Spring Security | domain |
| `:server:api` | REST controllers, DTOs, error mapping, OpenAPI | domain, security |
| `:server:app` | composition root, configuration, startup | api, persistence, security, domain, common |
| `:server:ingest` | reserved for a later ingestion milestone | domain |
| `:server:sync` | reserved for a later sync milestone | domain |

No module depends on `api` or `app`. Domain services have no Spring annotations; the
composition root in `ServiceConfig` wires them. This keeps the business rules testable
without a container.

## 2. Package by feature

Each feature has the same shape inside its module:

    api/auth, api/account, api/documents, api/entities, api/events, api/relationships
    domain/account, domain/documents, domain/entities, domain/events, domain/relationships
    persistence/account, persistence/documents, persistence/entities, persistence/events,
    persistence/relationships

A controller calls one domain service. A service authorizes with the account id from
the token, applies the rules and calls one repository interface. A persistence adapter
maps the domain record to one JPA entity. Controllers never see JPA entities and JPA
entities never leave the persistence module.

## 3. Request flow

1. `CorrelationIdFilter` copies or creates `X-Request-Id`, puts it in the MDC and the
   response header.
2. `AuthRateLimitFilter` limits register, login and refresh per client.
3. The Spring Security resource server validates the bearer JWT.
4. The controller validates the DTO with Jakarta Validation, takes the account id from
   the token subject and calls a service.
5. The service checks ownership and applies the business rules.
6. The controller maps the domain record to a response DTO.
7. `ApiExceptionHandler` turns a domain failure into the shared error body. An unknown
   failure becomes a generic 500 with the correlation id; no stack trace is returned.

## 4. Android to backend mapping

The two models describe the same records with different physical types. The server
uses UUID primary keys because the API requires them. Android records keep their string
ids. The mapping is explicit:

| Android field | Server field | Rule |
|---|---|---|
| `Document.id` (string) | `documents.client_id` (optional) | the device id is kept when the metadata was created on a device |
| server document id | `documents.id` (UUID) | assigned by the server |
| `Document.title` | `documents.title` | same |
| `Document.name` | `documents.original_filename` | original file name, no path |
| `Document.mimeType` | `documents.mime_type` | same |
| `Document.fileSize` | `documents.file_size` | bytes |
| `Document.type` (`DocType`) | `documents.document_type` | names match: PDF, DOCX, XLSX, PPTX, TXT, MD, CSV, IMG |
| `Document.state` (`IngestState`) | `documents.processing_status` | names match |
| `Document.createdAt` (epoch ms) | `documents.created_at` (`timestamptz`) | UTC instant |
| tags | `documents.tags` (`jsonb` array) | user tags |
| `EntityRecord.kind` (`EntityKind`) | `entities.kind` | names match |
| `EntityRecord.canonicalName` | `entities.canonical_name` | same |
| `EntityRecord.aliases` | `entities.aliases` (`jsonb` array) | same |
| `EntityRecord.confidence` | `entities.confidence` | 0 to 1 |
| `EventEntity.eventDate` (`LocalDate`) | `events.event_date` (`date`) | date only stays a date |
| `EventEntity.startAt` (epoch ms) | `events.start_at` (`timestamptz`) | only for a timed event |
| `EventEntity.allDay` | `events.all_day` | the two shapes are exclusive |
| `EventEntity.category` | `events.category` | names match `EventCategory` |
| `GraphRelationshipType` | `relationships.relationship_type` | names match |
| entity node type (`PERSON`, `ORG`, ...) | `relationships.*_type = ENTITY` | the entity row keeps the kind |
| `document:<id>` node id | type `DOCUMENT` plus the document UUID | the prefix is not stored |
| `event:<id>` node id | type `EVENT` plus the event UUID | the prefix is not stored |

Entity and event client ids are not stored yet. A later sync milestone needs a
device-id mapping for those records; the document path already has `client_id`.

## 5. Configuration

`application.yml` has three profiles:

| Profile | Use |
|---|---|
| `local` | local PostgreSQL, Swagger UI on, development JWT placeholder |
| `test` | test database, no CORS |
| `prod` | required environment secrets, Swagger UI off, JSON logs |

JPA is set to `validate`. Hibernate never creates or alters the schema; Flyway owns it.
Secrets come from the environment. The local placeholder is a development value and
must not be reused in production.

## 6. Observability

- `/actuator/health` and `/actuator/info` are public; the other actuator endpoints are
  not exposed.
- `/api/v1/health` is the public application health endpoint.
- Logs are written to the console and to `${LOG_PATH:-logs}/keepsake-server.jsonl`.
  Every line can carry the correlation id. Passwords, tokens and document content are
  never logged.
- Micrometer metrics are exposed on the actuator metrics endpoint.

## 7. Known limits

1. The server does not sync documents yet. The API is a contract foundation.
2. Binary content is not uploaded. Only metadata is stored.
3. Refresh token rate limiting and the limiter state are single node only.
4. Access tokens use HS256 with one shared secret. A later deployment can move to
   RS256 or an OpenID Connect provider without changing the resource server wiring.
5. Entity and event client ids are not mapped yet.
6. The API supports page and size pagination, not a keyset cursor.

## 8. Synchronization as built (Prompt 14)

`server:domain` owns the protocol: operation and batch models, payload validation,
cursor codec, device service, sync service and outcome factory. `server:persistence`
owns JPA rows, mappers, the change log, processed operation keys and tombstones behind
the `SyncStore` and `SyncTransactions` seams. `server:api` exposes push, pull, status and
devices.

Each operation is one transaction. The resource write, its change log row and the
idempotency row commit together. The change feed uses a global sequence, not a
timestamp. Cursors are signed with HMAC-SHA256 and scoped to the account. The embedded
PostgreSQL integration test covers idempotent push, conflicts, tombstones and pull.

## 12. Storage subsystem (Prompt 15)

- `server/domain/.../storage` owns the provider contract, the state machine, object key
  generation, content policy, AES-256-GCM part encryption, upload and download
  orchestration, and cleanup rules. It has no vendor or Spring type.
- `server/persistence/.../storage` maps the seven storage tables with JPA and implements
  the store. Quota reservation, consumption and release each run in one transaction and
  take a row lock. Version, session and quota finalization share one transaction through
  `StorageTransactions`.
- `server/api/.../storage` exposes upload, part, complete, cancel, versions, download and
  usage routes. Part bytes are read from the request stream. A part is bounded to the
  configured part size.
- `server/app/StorageConfig` wires the policy, encryption key, filesystem provider,
  services and the change feed publisher. `StorageCleanupJob` runs on a schedule.
- The provider is behind `StorageProvider`, so replacing the filesystem provider with an
  S3 compatible provider does not change domain code. No S3 provider is implemented in
  this branch.
- Binary availability is appended to the change feed as extra payload fields. Document
  metadata versions are unchanged.
