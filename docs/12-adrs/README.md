# Keepsake — Architecture Decision Records (ADRs)

Each ADR is self-contained: **Decision → Context → Consequences → Status**. Supersede by
writing a new ADR that cites the old one; never silently rewrite. ADRs are the rationale
trail for every explicit choice in the blueprint.

## Index

| ADR | Title | Status | Cited by |
|---|---|---|---|
| 001 | Greenfield conventions as source of truth | Accepted | `00`, `03`, `04` |
| 002 | Modular monolith over microservices | Accepted | `04` |
| 003 | Local-first, optional encrypted sync | Accepted | `03`, `08` |
| 004 | Spring Data JDBC + JPA split | Accepted | `04`, `05` |
| 005 | Room + FTS5 for on-device search | Accepted | `03`, `05` |
| 006 | On-device small model + optional server vectors | Accepted | `03`, `07`, `08`, `11` (M15) |
| 007 | Evidence-only answers (hard grounding) | Accepted | `01`, `07`, `09` |
| 008 | Op-based E2E sync with vector clocks | Accepted | `08`, `11`, `12` |
| 009 | RFC 7807 + path-versioned REST | Accepted | `06` |
| 010 | Single-developer, no premature abstraction | Accepted | `03`, `04`, `11` |
| 011 | Compose design system in `:core:ui` | Accepted | `03`, `PROJECT_STATUS` |
| 012 | Server tokens and account isolation | Accepted | `SECURITY`, `API`, `04` |
| 013 | The server stores metadata, the device owns content | Accepted | `BACKEND_ARCHITECTURE`, `08` |

---

## ADR-001 — Greenfield conventions as source of truth

**Decision.** Because the repo had no conventions (only `.gitattributes`), this blueprint
(`00`–`12`) **is** the source of truth for packages, module layout, naming, and
versioning. Later milestones must not introduce parallel conventions.

**Context.** Greenfield; one advanced developer; no existing style to follow.

**Consequences.** Single reference; easy to enforce in CI (ktlint/detekt). Risk: docs drift
from code → mitigated by M19 doc-sync gate.

**Status.** Accepted.

---

## ADR-002 — Modular monolith over microservices

**Decision.** The server is a **modular monolith** (`:server:*` modules) in one
deployable; no service mesh / separate processes in v1.

**Context.** One developer; cross-device sync is the only server need; microservices add
coordination + ops burden we cannot amortize.

**Consequences.** Fast to build/test; clear internal boundaries (dep rule in `04` §3) keep
it extractable later. Avoids premature microservices (Rule 11).

**Status.** Accepted.

---

## ADR-003 — Local-first, optional encrypted sync

**Decision.** The core product is fully **local-first** (zero network required). Server
sync is **opt-in**, **end-to-end encrypted**, and **fully reversible**.

**Context.** Privacy is the differentiator (PRD §2, §6); a cloud dependency would break it.

**Consequences.** Sync is an extension, not a dependency; default users keep full
functionality offline. Sync adds complexity, bounded to `08` + `:server:sync`.

**Status.** Accepted.

---

## ADR-004 — Spring Data JDBC + JPA split

**Decision.** Most server persistence uses **Spring Data JDBC** (explicit SQL + Flyway
ownership); **JPA** reserved for `User`/`Vault`.

**Context.** Keepsake's graph is shallow; we want explicit control + migration ownership;
JPA's entity manager adds latency we don't need for most tables.

**Consequences.** Predictable SQL, easier pgvector mapping, clean Flyway control. Slightly
more manual mapping (accepted for a small schema).

**Status.** Accepted.

---

## ADR-005 — Room + FTS5 for on-device search

**Decision.** On-device search = **Room + SQLite FTS5**; vector search via a binary
BLOB sidecar keyed by chunk id.

**Context.** Fully offline (ADR-003), Android-native; FTS5 is built into SQLite and
performant; no external service.

**Consequences.** Strong offline search; vectors need no extra service. Migration burden
managed by Room; FTS index kept in sync with chunks.

**Status.** Accepted.

---

## ADR-006 — On-device small model + optional server vectors

**Decision.** Default **on-device** small embedding model (content never leaves device);
server pgvector vectors are **opt-in** for cross-device semantic search.

**Context.** Privacy (no third-party LLM by default) + offline; cross-device semantic
search is a value-add, not a core requirement.

**Consequences.** Device must ship the model (size/battery budget → tuned in M18); server
pgvector only when opted in. Chunks can be `extracted` without `embedded` (graceful
degradation).

**Status.** Accepted.

---

## ADR-007 — Evidence-only answers (hard grounding)

**Decision.** The answer engine asserts **only** claims with a resolved `Citation`
(document, chunk, span); it never fabricates.

**Context.** "Evidence-based AI" is a hard constraint (PRD §3 job 6, §8).

**Consequences.** Trust + auditability (FR-ANS-*); blocks instruction injection from creating
fake evidence (T8); "no evidence" is a first-class answer.

**Status.** Accepted.

---

## ADR-008 — Op-based E2E sync with vector clocks

**Decision.** Sync uses an **op log** (put/delete/patch) with **vector clocks**; conflicts
are **user-resolved**, not auto-merged; delivery is at-least-once, idempotent.

**Context.** Convergence without split-brain (NFR-REL-3); privacy (E2E); reversibility.

**Consequences.** Strong consistency guarantees; a resolution UI (M13); checksums guard
corruption (NFR-REL-4).

**Status.** Accepted.

---

## ADR-009 — RFC 7807 + path-versioned REST

**Decision.** REST under `/api/v1`; errors as `application/problem+json` (RFC 7807);
major-version path prefix; OpenAPI generated + committed.

**Context.** Single developer; machine-readable contract; honest, stable error semantics.

**Consequences.** Clean client error handling; versioning policy in `06` §5; CI OpenAPI
drift gate keeps docs in sync (M19).

**Status.** Accepted.

---

## ADR-010 — Single-developer, no premature abstraction

**Decision.** Optimize the architecture for **one advanced developer**: few, small modules;
pure-JVM domain; no premature microservices / CRDTs / multi-user.

**Context.** Rules 11 & 15; PRD scope defers multi-user, CRDTs, iOS, model serving.

**Consequences.** Low coordination cost; deferred work recorded (not built) in M20;
extensibility points preserved (graph boundaries) without building them now.

**Status.** Accepted.

---

## ADR-012 - Server tokens and account isolation

**Decision.** The initial server authenticates with Argon2id passwords, short lived
HS256 JWTs and opaque refresh tokens stored only as a SHA-256 hash. Every service call
takes the account id from the token subject and every query is owner scoped.

**Context.** The first backend milestone needs a working, defensible identity model
without an external provider. The blueprint prefers standards based OIDC when one is
available, but none is provisioned here.

**Consequences.** Registration and login work with no third party. The cost is one
shared signing secret and no MFA or recovery yet. The resource server is the migration
path: swap the decoder for an issuer and keep the same authorization checks.

**Status.** Accepted.

---

## ADR-013 - The server stores metadata, the device owns content

**Decision.** The server stores account, document metadata, entity, event and
relationship rows. It stores no document bytes, no extracted text and no AI output.
The Android app keeps local data authoritative and no feature depends on the network.

**Context.** The product is local first and private by design. The backend foundation
delivers the metadata API and defers synchronization and binary upload.

**Consequences.** The API is a contract, not a remote source of truth. A later sync
milestone adds encrypted object transfer and a device id mapping for entities and
events. The server remains useful only as an optional extension.

**Status.** Accepted.

---

## ADR-011 - Compose design system in `:core:ui`

**Decision.** The reusable Compose design system lives in `:core:ui`. Feature modules
consume tokens and components from that module instead of styling themselves.
`KeepsakeTheme` owns theme selection and provides Material roles plus a semantic
color layer (`KeepsakeTheme.colors`) for success, warning, error, info, disabled,
selected, focus, borders, and text tiers. Spacing uses a 4dp scale. Typography uses
the system sans family. Icons come from Material Icons, outlined at rest and filled
when selected, through `KeepsakeIcons`. A developer showcase and Compose previews
cover every component in both themes.

**Context.** The blueprint names `:core:ui` as the design system module. The product
needs a calm, local-first visual identity without adding a bundled font asset or a
second icon family.

**Consequences.** Screens pass state and callbacks into stateless components; only
transient visual state (for example, an open dropdown) stays local. The app root
owns `KeepsakeTheme`, so the scaffold does not wrap content in a second theme.
Accessible text pairs are enforced with contrast tests. The showcase stays
developer-only and is not a production screen.

**Status.** Accepted.
