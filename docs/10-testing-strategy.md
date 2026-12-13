# Keepsake — Testing Strategy

Testing is layered so business logic is fast and framework-free, data access is real, and
UI behavior is asserted on the four states. The goal: a single developer can get fast,
trusting feedback on every change without a flaky monolith.

## 1. Test pyramid (by value, not by count)

```
        Compose UI tests (key screens, 4 states)
      Integration (Room/FTS, pgvector, sync convergence)
    Unit (domain use-cases, ingest stages, crypto, error mapping)
```

## 2. Per-layer strategy

### 2.1 `:domain` / `:server:domain` / `:server:common` — pure JVM
- **JUnit 5 + MockK.** No Android runtime, no Spring.
- Cover every use-case: happy path, empty, error, **edge cases**:
  - `GroundedAnswer` returns "no evidence" when citations don't resolve (FR-ANS-3).
  - `SearchCorpus` empty corpus, filters that match nothing.
  - `IngestDocument` idempotency (same hash → no-op; changed hash → delta).
  - Sync conflict: vector dominance commit vs. conflict path (NFR-REL-3).
- MockK on repository interfaces; assert on returned `Result<T>`.

### 2.2 `:features:*` ViewModels
- JUnit 5 + `kotlinx-coroutines-test` (`runTest`) + MockK on use-cases.
- Assert `StateFlow` transitions: `Loading → Ready/Empty/Error`, and **retry** re-emits.
- These are the NFR-USR-1 tests: all four states reachable.

### 2.3 Compose UI
- Robolectric + `createAndroidComposeRule`, key screens only (search, answer, library,
  ingest progress).
- Assert each of the four states renders (no blank/error-swallowing), citations are
  tappable and resolve (FR-ANS-5).

### 2.4 Client persistence (`:core:database`)
- **Room** + real SQLite in-memory; **FTS5** verified with `PRAGMA integrity_check` +
  a query that must hit the FTS virtual table.
- Migration tests: bump version, assert old→new migrations run and preserve data.

### 2.5 Server persistence (`:server:persistence`)
- **Testcontainers**: real Postgres 16 + pgvector; **Flyway** migrations run in-test.
- Repository tests: scoping by `userId` (cross-user test, `09` T6), vector search returns
  nearest neighbors, checksum integrity.

### 2.6 Ingestion pipeline (`:server:ingest`, `:features:ingest`)
- **Fixture documents** (small, deterministic, real files — no mock data in production,
  only test fixtures): a few-page PDF, a DOCX, an XLSX, a CSV, a scanned image.
- Stage tests: parse → extract → chunk → embed, asserting chunk positions and entity
  spans resolve (feeds citation correctness).

### 2.7 Synchronization (soak / convergence)
- **Deterministic churn** test: device A offline, device B online, both produce ops; run
  pull/commit to completion; assert **no split-brain** (final state = max-vector per
  target, `08` §7). Runs under Testcontainers + a simulated client.
- Idempotency: commit the same op twice ⇒ accepted once.

### 2.8 Security
- **PII-in-logs** test: run with PII fixtures; capture logs/crash files; assert zero PII
  (NFR-SEC-3).
- **E2E un-decryptable** test: server material alone cannot decrypt a committed object.
- **Cross-user isolation** test: repository queries are always `userId`-scoped.

## 3. Build & gates

| CI job | Command (per codebase) | Gates on |
|---|---|---|
| Android unit | `:domain:test :features:*:test` | green |
| Android UI | `:features:*:testDebug` (Robolectric) | green |
| Android lint/statics | `./gradlew ktlintCheck detekt` | no new findings |
| Server unit | `:server:domain:test :server:common:test` | green |
| Server integration | `:server:persistence:test` (Testcontainers) | green |
| Ingest fixtures | `:server:ingest:test` | green |
| OpenAPI drift | `:server:api:generateOpenApi` vs committed `openapi/v1.json` | no divergence |

## 3.1 Coverage reports (JaCoCo)

JaCoCo is wired into every Android library/application module and every backend JVM module
from the root `build.gradle.kts` files, so no module-level build file needs editing.

Run a coverage report for a module without Android Studio:

```powershell
# Android (example: sync feature)
cd android
.\gradlew.bat :features:sync:testDebugUnitTest :features:sync:jacocoTestReport \
  -x :features:sync:checkDebugAarMetadata
```

```powershell
# Backend (example: domain module)
cd backend
.\gradlew.bat :server:domain:test :server:domain:jacocoTestReport
```

Reports land at:

- Android: `android/<module>/build/reports/jacoco/jacocoTestReport/html/index.html`
- Backend: `backend/<module>/build/reports/jacoco/test/html/index.html`

Open the `index.html` in any browser to browse per-class, per-method line and branch coverage.
No Android Studio is required.


## 4. Coverage targets (aspirational, not absolute)

- `:domain` + `:server:domain` + `:server:common`: **≥ 90%** line coverage.
- Ingest stages + sync: **≥ 80%** (happy/edge/conflict paths must be covered).
- UI: **key screens** state coverage, not blanket.

## 5. Anti-flakiness rules

- No time-based tests without an injected clock (`:core:common` `Clock`).
- No network in unit tests (MockK; server integration uses Testcontainers, not live).
- Deterministic fixtures + fixed seeds for embedding/vector tests.
- Failures are **reported honestly** — a red gate blocks merge; never claim "works"
  without a green run (Engineering Rule 14).
