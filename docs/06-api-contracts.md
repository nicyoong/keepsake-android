# Keepsake — Versioned REST API Contract (v1)

The API is the **server variant only** (sync + hosted ingestion). The on-device product
does not need it. Contracts are **versioned by path prefix**, RFC-7807 errors, and
machine-readable **OpenAPI 3.1**.

## 1. Conventions

- **Base path**: `/api/v1`
- **AuthN**: `Authorization: Bearer <RS256 JWT>` on every route except `/health`,
  `/api/v1/openapi.json`. **No anonymous read/write** (NFR-SEC-5).
- **AuthZ**: each route declares required scopes (`sync:read`, `sync:write`, `ingest`).
- **Errors**: `application/problem+json` (RFC 7807) — `type, title, status, detail, instance, code`.
- **E2E**: object payloads travel as **ciphertext** with a checksum; the server never sees
  plaintext (`08-sync.md`). The `Accept`/`Content-Type` for objects is `application/octet-stream`
  wrapped in a JSON envelope.
- **Idempotency**: mutating endpoints accept `Idempotency-Key` (client ULID) to make retries
  safe (NFR-REL-3, at-least-once).
- **Pagination**: cursor-based (`?cursor=&limit=`), stable ordering by `vector`/`committedAt`.
- **Time**: RFC 3339 `timestamptz`.

## 2. Error model (`:server:common`)

```json
{
  "type": "https://keepsake.dev/errors/not_found",
  "title": "Not Found",
  "status": 404,
  "detail": "Document not found in your corpus",
  "instance": "/api/v1/documents/doc_01…",
  "code": "DOC_NOT_FOUND"
}
```

Stable machine codes: `DOC_NOT_FOUND`, `SYNC_CONFLICT`, `CHECKSUM_MISMATCH`,
`KEY_REVOKED`, `RATE_LIMITED`, `UNAUTHORIZED`, `FORBIDDEN`.

## 3. Endpoints

### 3.1 Health / meta
| method | path | notes |
|---|---|---|
| GET | `/health` | readiness (no auth) |
| GET | `/api/v1/meta` | server version, supported vector clock base |

### 3.2 Documents
| method | path | scope | notes |
|---|---|---|---|
| POST | `/documents` | `ingest` | start ingest; body: `{ contentHash, type, name, content: { base64 or multipart } }`; returns `IngestJob` |
| GET | `/documents` | `sync:read` | list, cursor |
| GET | `/documents/{id}` | `sync:read` | metadata only (no plaintext) |
| DELETE | `/documents/{id}` | `sync:write` | mark deleted (E2E); idempotent |

### 3.3 Sync
| method | path | scope | notes |
|---|---|---|---|
| POST | `/sync/pull` | `sync:read` | body: `{ sinceVector }` → batch of `SyncOp` (ciphertext + vector + checksum) |
| POST | `/sync/commit` | `sync:write` | body: array of `{ targetKind, targetId, op, vector, ciphertext, checksum }`; `Idempotency-Key` header; response: `{ accepted[], conflicts[] }` |
| GET | `/sync/conflicts` | `sync:read` | user-resolvable conflicts (NFR-REL-3) |

**Conflict rule**: a `SyncOp` with a vector that **dominates** all known versions commits;
otherwise it is returned in `conflicts[]` for client resolution. **No silent auto-merge.**

### 3.4 Export / delete (FR-PRV-3/4)
| method | path | scope | notes |
|---|---|---|---|
| POST | `/export` | `sync:read` | async job → downloadable **open-format** manifest (JSON + E2E objects) |
| DELETE | `/corpus` | `sync:write` | hard-delete all E2E objects for the user; **verifiable** (returns count + proof token) |

### 3.5 OpenAPI
| method | path | notes |
|---|---|---|
| GET | `/api/v1/openapi.json` | full 3.1 spec, no auth (read-only schema) |

## 4. Key request/response schemas (abridged)

```jsonc
// POST /sync/commit
{
  "ops": [
    { "targetKind": "document", "targetId": "doc_01…", "op": "put",
      "vector": { "c1": 7 }, "checksum": "sha256:…", "ciphertext": "base64:…" }
  ]
}
// 200
{ "accepted": ["doc_01…"], "conflicts": [] }
// 200 (with conflicts)
{ "accepted": [], "conflicts": [
    { "targetId": "chunk_02…", "serverVector": {"c1": 8, "c2": 1}, "hint": "newer" }
  ] }
```

## 5. Versioning policy

- Additive changes → same `/v1`, documented in OpenAPI `info`.
- Breaking changes → `/v2`; `/v1` stays in **deprecation window** (min 6 months, announced
  via `meta` + changelog). Clients pin a major version.
- No breaking removal without a superseding ADR (`12-adrs`).

## 6. OpenAPI source of truth

The contract is **generated** from Kotlin DTOs in `:server:api` (springdoc-openapi) and
checked in as `openapi/v1.json`. CI fails the build if the generated spec diverges from the
committed file (keeps docs in sync — NFR-MAINT-2).
