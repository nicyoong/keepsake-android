# Keepsake — Database ERD (Room on-device & PostgreSQL server)

The **logical schema is shared**; physical types differ (Room/SQLite vs Postgres/pgvector).
One source of truth = the Kotlin domain models in `:core:model` (client) and `:server:domain`
(server). Both map to it. This file defines the entities, relationships, indexes, and the
**physical differences**.

## 1. Conceptual ERD

```
Document 1───* Chunk
Document *───* Tag          (Tagging: many-to-many)
Entity   *───* Tag          (Tagging: many-to-many)
Chunk    1───* Span
Span     *───1 Chunk        (a span is located in exactly one chunk)
Claim    *───1 Citation
Citation *───1 Span
Entity   1───* Relation     (head)
Entity   *───1 Relation     (tail)
Document 1───* SyncOp
Chunk    1───* SyncOp
Entity   1───* SyncOp
User     1───* Vault
Vault    1───* EncryptedObject
Extraction 1───1 Document
IngestJob  *───1 Document
```

## 2. Entities & fields (logical)

> Types shown are the **shared Kotlin types**. Physical mapping in §4.

### `Document`
| field | type | notes |
|---|---|---|
| id | `DocId` (ULID) | PK, stable, client-generated |
| contentHash | `String(sha256)` | idempotency key; **unique** |
| name | `String` | original filename (no path) |
| type | `DocType` enum | PDF/DOCX/XLSX/PPTX/TXT/MD/CSV/IMG |
| createdAt | `Instant` | |
| state | `IngestState` enum | queued/parsing/extracted/embedded/ready/failed |
| summary | `String?` | FR-EXT-4 |
| checksum | `String` | integrity (NFR-REL-4) |

### `Chunk`
| field | type | notes |
|---|---|---|
| id | `ChunkId` (ULID) | PK |
| documentId | `DocId` | FK |
| seq | `Int` | order within document |
| page | `Int?` | if applicable |
| section | `String?` | heading/path |
| text | `String` | extracted text (indexed in FTS) |
| charStart | `Int` | span offsets relative to `text` |
| charEnd | `Int` | |
| embedding | `Blob` / `vector` | on-device binary vs pgvector (`:server`) |
| embeddingModel | `String` | version string |

### `Entity`
| field | type | notes |
|---|---|---|
| id | `EntityId` (ULID) | PK, **normalized** (one per real thing) |
| kind | `EntityKind` | person/org/date/amount/location/generic |
| canonicalName | `String` | display |
| aliases | `String[]` | collapsed forms |
| confidence | `Float` | normalization confidence |
| createdAt | `Instant` | |

### `Tag` / `Tagging`
| field | type | notes |
|---|---|---|
| `Tag.id` | ULID | PK |
| `Tag.name` | String | user string |
| `Tagging.tagId`/`targetType`/`targetId` | | M:N (tag ↔ document|entity) |

### `Span`
| field | type | notes |
|---|---|---|
| id | ULID | PK |
| chunkId | `ChunkId` | FK |
| start | `Int` | char offset in chunk.text |
| end | `Int` | |
| kind | `SpanKind` | entity/claim/evidence |
| entityRef | `EntityId?` | if entity span |

### `Relation`
| field | type | notes |
|---|---|---|
| id | ULID | PK |
| headEntityId | `EntityId` | FK |
| tailEntityId | `EntityId` | FK |
| type | `String` | "works_at", "paid", "mentioned_in", … |
| confidence | `Float` | |
| sourceChunkIds | `ChunkId[]` | evidence |

### `Citation` / `Claim`
| field | type | notes |
|---|---|---|
| `Claim.id` | ULID | PK, one asserted statement in an answer |
| `Claim.text` | String | the grounded sentence |
| `Claim.confidence` | Float | |
| `Citation.claimId` | `ClaimId` | FK |
| `Citation.spanId` | `SpanId` | FK — **the exact evidence** |
| `Citation.resolved` | Boolean | whether the span was located |

### `SyncOp` (server variant; client mirrors a local op log)
| field | type | notes |
|---|---|---|
| id | ULID | PK |
| userId | `UserId` | FK |
| targetKind | enum | document/chunk/entity/relation |
| targetId | ULID | |
| op | enum | put/delete/patch |
| vector | `VVector` | vector clock (map id→counter) |
| ciphertext | `Byte[]` | **E2E encrypted object** |
| checksum | `String` | |
| committedAt | `Instant` | |

### `User` / `Vault` / `EncryptedObject` (server variant)
| field | type | notes |
|---|---|---|
| `User.id` | ULID | PK |
| `User.email` | String | unique |
| `User.knownKeys` | jsonb | wrapped public keys the server may use to *verify* E2E (never to decrypt) |
| `Vault.userId` | `UserId` | PK |
| `EncryptedObject.id`/`vaultId`/`objectKey`/`ciphertext`/`tag`/`checksum` | | the E2E store |

## 3. Indexes (logical)

- `Document(contentHash)` **unique**; `Document(state)`; `Document(type, createdAt)`.
- `Chunk(documentId, seq)`; `Chunk(embeddingModel)`.
- `Entity(canonicalName)`; `Entity(kind)`.
- `Span(chunkId, start)`.
- `Relation(headEntityId)`; `Relation(tailEntityId)`.
- FTS: `chunk.text` in a **FTS5 virtual table** (client) / `GIN` + `tsvector` (server).
- Vector: pgvector `IVFFlat`/`HNSW` index on `chunk.embedding` (server only).

## 4. Physical differences (client vs server)

| Logical | Room (SQLite) | PostgreSQL |
|---|---|---|
| ULID | TEXT PK | TEXT PK |
| embedding | BLOB (fixed vector) | `vector(1536)` (pgvector) |
| FTS | FTS5 virtual table | `tsvector` + GIN |
| `String[]` | TEXT (JSON-encoded) | `text[]` / `jsonb` |
| Instant | INTEGER (epoch ms) | `timestamptz` |
| vector clock | TEXT (JSON) | `jsonb` |
| M:N | intermediate table `Tagging` | intermediate table `Tagging` |

**Rules:**
- Client schema owned by **Room** migrations (`:core:database`, `@Database(version=N)`).
- Server schema owned by **Flyway** (`V{n}__*.sql`).
- Both must keep the **logical** fields aligned so sync (`08-sync.md`) maps 1:1.

## 5. Migrations strategy

- Room: `Migration` objects per version bump; never delete a column in v1 — deprecate.
- Flyway: sequential `V` scripts; repeatable `R` only for views. No destructive drops in
  `V` without a compensating forward path.
