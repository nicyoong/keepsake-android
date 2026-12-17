# Keepsake - Offline-First Synchronization Strategy

> **Implementation status.** The implemented synchronization protocol is in
> `docs/SYNC_PROTOCOL.md` and `docs/SYNC_CONFLICTS.md`. It uses server versions, a
> signed sequence cursor and a transactional outbox. The encrypted vault design below
> remains the long term privacy target and is not implemented yet.

Keepsake is **local-first**: the entire core product (ingest, extract, search, grounded
answers) works with **zero network**. The server is an **optional encrypted extension** for
cross-device continuity. This document defines how local and optional server coexist
without ever compromising the privacy or availability of the local store.

## 1. Model: local authoritative + optional encrypted replication

- **Source of truth = device.** Room/FTS/vector store is always fully functional alone.
- **Sync = replication of local records into an E2E-encrypted server vault**, not a cloud
  database the device depends on.
- **Opt-in.** No sync until the user enables it and generates a **device key pair**
  (Keystore-wrapped). Disabling sync **stops replication**; local data is untouched and
  never deleted.

## 2. Cryptography (NFR-SEC-2)

- Per-user **master key** generated on-device (Android Keystore / platform keystore),
  wrapped by the hardware keystore; **never leaves the device in plaintext**.
- Each replicated object is **AES-GCM encrypted** with a per-object data key, and the data
  key is **wrapped** under the user master key (envelope). The server stores only:
  `ciphertext + tag + checksum + vector clock + op` — it **cannot decrypt** and cannot
  read content (privacy guarantee).
- **Key material the server may hold**: public keys only, to **verify** integrity/authenticity
  — never to decrypt.

## 3. Replication protocol

- **Op-based**, at-least-once, idempotent (`Idempotency-Key`), convergent via a
  **vector clock** (`SyncOp.vector`).
- **Pull**: `POST /sync/pull { sinceVector }` → apply ops the client doesn't have.
- **Commit**: `POST /sync/commit` → local ops not yet committed.
- **Conflict = user-visible**, never auto-merged (NFR-REL-3):
  - Vector clock dominance ⇒ commit.
  - Otherwise ⇒ returned in `conflicts[]`; client shows the user a **resolution UI**
    (keep local / take remote / merge fields). Resolution writes a new op with a newer
    vector, guaranteeing eventual convergence.
- **Checksums** on every op (NFR-REL-4): a mismatch ⇒ drop and re-pull that object, or
  re-ingest; never apply corrupt data.

## 4. What replicates

| Replicates | Does NOT replicate |
|---|---|
| `Document` metadata, `Chunk` (+E2E text), `Entity`, `Tag`/`Tagging`, `Relation`, `Span`, `Citation` | Raw model weights |
| `SyncOp` log | Device-only keys (master key never uploaded) |
| | Anything that would let the server read plaintext |

**Note:** on-device **vector embeddings** are replicated as E2E BLOBs only if the user
opts into cross-device semantic search; otherwise FTS syncs and vectors stay device-local.

## 5. Availability & degradation

| Condition | Behavior |
|---|---|
| No network / sync off | 100% core features work locally (default) |
| Network + sync on, stale | read local; queue local ops; commit when reachable |
| Conflict | local stays authoritative until the user resolves |
| Corruption detected | quarantine object → re-pull or re-ingest; UI shows "re-syncing" |
| Key revoked/rotated | forced re-encryption path; old ciphertexts flagged, not readable |

## 6. Full reversibility (FR-PRV-4)

- **Export**: open-format manifest (JSON graph + E2E objects + keys needed to decrypt) so
  the user can move or archive everything.
- **Delete**: `DELETE /corpus` **hard-deletes** server E2E objects; returns a count + proof
  token. Local deletion removes Room + sidecar files. Both are verifiable, not just hidden.
- Disabling sync **never** deletes local data.

## 7. Convergence proof sketch (what tests assert)

For any two devices A, B with op vectors: after both pull+commit to completion, the
**union of all committed ops** is a **total order** per target (vector-clock join), and
every target's final state equals the max-vector version — **no split-brain**. This is the
property soak tests in `10-testing-strategy.md` must verify under offline/online churn.
