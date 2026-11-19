# Keepsake Security and Privacy Threat Assessment

Keepsake's differentiator is **privacy**: the user's personal documents must not leak to
the cloud, logs, or attackers. This is a **threat model**, not a feature list. Controls
map to requirements (`02-requirements.md`) and ADRs.

## 1. Trust boundaries

    +--------------------------------------------------+
    |  Device (trusted)                                 |
    |  - Room/FTS/vector store (at rest, encrypted)    |
    |  - On-device model (no upload)                    |
    |  - Keystore-wrapped keys                          |
    +-------------------+-------------------------------+
                        | E2E-encrypted objects (ciphertext only)
    +-------------------v-------------------------------+
    |  Server (UNtrusted for content)                     |
    |  - stores ciphertext + checksums + vector           |
    |  - CANNOT decrypt; may only verify integrity        |
    +----------------------------------------------------+

**Key property:** the server is **useful-but-untrusted**. Even a fully compromised server
cannot read document content because keys never leave the device (NFR-SEC-2).

## 2. Threats, risks, and controls

### T1. Data at rest (device)
- **Threat**: device theft or backup extraction.
- **Risk**: full PII exposure.
- **Control**: Room encryption (SQLCipher-backed) with a Keystore-wrapped DB key; sidecar
  vector files stored under the same encrypted root (NFR-SEC-1).

### T2. Data in transit
- **Threat**: MITM between device and server.
- **Control**: TLS 1.2+ everywhere; cert pinning optional (default off for flexibility,
  documented). E2E encryption makes content unreadable even over an open pipe (NFR-SEC-2).

### T3. Server compromise
- **Threat**: attacker dumps the DB.
- **Risk**: low. The server holds **ciphertext only**; keys are device-held.
- **Control**: E2E envelope encryption; server keys are public (verify-only). A breached
  server leaks ciphertext + metadata (ids, vectors shape), not content. **Metadata
  minimization**: the server never stores document text or filenames in plaintext.

### T4. Logs and crash reports
- **Threat**: PII in log lines, ANR traces, or crash reports.
- **Risk**: silent leakage.
- **Control**: **zero PII in logs** (NFR-SEC-3). Log ids and hashes only, never content;
  log redaction filter; crash reports scrubbed; enforced by CI test (see `10`).

### T5. Secrets handling
- **Threat**: plaintext keys in the app image or config.
- **Control**: keys wrapped by the platform keystore; per-process; no secrets in the APK;
  server secrets from environment, not committed (NFR-SEC-4).

### T6. AuthN/AuthZ bypass
- **Threat**: anonymous or cross-user access to sync vaults.
- **Control**: stateless JWT (RS256); **no anonymous routes** (NFR-SEC-5); per-user vault
  isolation enforced at the repository layer (a user's queries are always scoped by userId).

### T7. Replay and double-spend of sync ops
- **Threat**: replayed commits corrupt the op log.
- **Control**: idempotency keys + checksums + vector-clock dominance; at-least-once with
  dedup (NFR-REL-3).

### T8. Ingestion supply chain
- **Threat**: malicious or obfuscated documents inject prompt injection or corrupt
  extractions.
- **Control**: parse sandboxing (memory and time limits), no network during parse,
  extraction outputs are data (not instructions); the grounding pass only cites spans,
  so injection cannot create fake evidence.

### T9. AI/model risk (grounded answers)
- **Threat**: fabricated facts presented as evidence.
- **Control**: **hard constraint**. Every claim must have a resolved `Citation` or it is
  not shown as grounded (FR-ANS-3). The on-device model means no content leaves the
  device to a third-party LLM by default.

### T10. Deletion not actually reversible
- **Threat**: a "delete" that is hidden, not destroyed.
- **Control**: verifiable hard delete (count + proof token); export before delete; local
  files physically removed (FR-PRV-4).

## 3. Residual risks and mitigations

| Residual risk | Acceptance or mitigation |
|---|---|
| Metadata (ids, vectors, op counts) leaks on server breach | Acceptable for v1; document; key rotation reduces long-term exposure |
| On-device model extraction quality varies | Confidence thresholds; user-reviewable normalization (FR-EXT-3) |
| Key loss equals data lockout | Offer encrypted key backup (user-held recovery phrase) in a later milestone |

## 4. Security test hooks (links to `10-testing-strategy.md`)

- **PII-in-logs**: a CI test that runs the app with PII fixtures and asserts zero PII in
  captured logs/crash files.
- **E2E**: a test that proves the server **cannot** decrypt a committed object with only
  server-held material.
- **Cross-user**: a test that user B cannot read user A's vault rows (repository scoping).
- **Convergence**: the offline/online churn soak (`08` section 7).
