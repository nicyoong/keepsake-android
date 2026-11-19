# Keepsake — Engineering Blueprint

> Status: **Architecture & planning only.** No application features are implemented in this milestone.
> Last updated: 2026-11-19 · Author: Principal Architect · Repo state at inspection: **greenfield** (only `.gitattributes`, one initial commit, no source).

Keepsake is a **personal information intelligence platform**. Users import documents,
extract structured information, organize knowledge, search across all of their personal
information, discover relationships, and retrieve answers through evidence-based AI
assistance.

This document is the index for the complete blueprint. Every decision below is
**explicit, internally consistent, and implementable by one advanced developer** without
hidden assumptions.

## Repository inspection result (Prompt 01, Step A)

| Finding | Detail |
|---|---|
| Branch | `main` |
| Commits | 1 — `5920c4d Initial commit` |
| Tracked files | `.gitattributes` only (`* text=auto`, LF normalization) |
| Android modules | none |
| Backend modules | none |
| Gradle / wrapper | none |
| CI / config | none |
| `docs/` | did not exist; created here |

Because there are **no existing conventions**, this blueprint establishes them (package
names, module layout, naming, versioning) as the single source of truth. All later
milestones must follow these conventions; do not introduce parallel ones.

## Document map

| # | Deliverable | File |
|---|---|---|
| 0 | Blueprint index (this file) | `00-blueprint-index.md` |
| 1 | Product Requirements Document (PRD) | `01-prd.md` |
| 2 | Functional & Non-Functional Requirements | `02-requirements.md` |
| 3 | Android Clean Architecture (Kotlin + Compose) | `03-android-architecture.md` |
| 4 | Backend modular monolith (Spring Boot, Kotlin) | `04-backend-architecture.md` |
| 5 | Database ERD — Room & PostgreSQL | `05-database-erd.md` |
| 6 | Versioned REST API contract | `06-api-contracts.md` |
| 7 | Document ingestion & processing design | `07-ingestion.md` |
| 8 | Offline-first synchronization strategy | `08-sync.md` |
| 9 | Security & privacy threat assessment | `09-security-threats.md` |
| 10 | Testing strategy | `10-testing-strategy.md` |
| 11 | 20-milestone implementation backlog | `11-milestones.md` |
| 12 | Architecture Decision Records (ADRs) | `12-adrs/` |

## How to read this blueprint

1. Start with `01-prd.md` (what Keepsake is) and `02-requirements.md` (what it must satisfy).
2. Read `03`/`04` for the two codebases you will build.
3. `05`–`08` are the data, contract, and data-flow designs that `03`/`04` implement.
4. `09`–`11` are cross-cutting: security, testing, and the ordered delivery plan.
5. `12-adrs/` is the rationale trail. **Every ADR cites the doc that depends on it.** When a
   later milestone needs to change a decision, you open a new ADR that supersedes the old one;
   you never silently rewrite history.

## Ground rules that bind every milestone (from the Engineering Rules)

- Inspect the repo before changing it; never assume a file/module/class/dependency exists.
- Follow the conventions in this blueprint; keep Android and backend responsibilities separate.
- Use dependency injection and repository abstractions; never mock real functionality unless
  explicitly requested.
- Handle loading / empty / error / success states everywhere in the UI.
- Ship tests with business logic and edge cases.
- Never silently remove functionality; keep docs in sync with implementation.
- Avoid unnecessary abstraction, premature microservices, and over-engineering.
- Run relevant builds and tests; report failures honestly.
- Do not implement future milestones early.

## One-developer execution model

The backlog (`11-milestones.md`) is deliberately **one linear, low-risk path** so a single
advanced developer can build it end-to-end: each milestone is a shippable increment that
leaves both the app and the server in a testable state, with no unbounded cross-milestone
wiring. Milestones touch **both** codebases together where required (e.g., ingestion needs a
backend worker and an Android upload path) so the system stays demonstrable rather than
split into two orphaned silos.
