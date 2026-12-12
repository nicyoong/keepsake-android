# Sync conflicts

## Detection

The server compares the operation `baseVersion` with the current row version. A mismatch
returns `CONFLICT`. A deleted row also returns `CONFLICT` for an update. The server keeps
the current state and returns the client payload unchanged for review.

Conflict payload fields:

- resource type and id
- base version and server version
- server payload
- client payload
- changed field names
- deletion flag

## Categories

The current protocol reports a field level difference by comparing the two payloads.
The categories the review UI can show are:

- concurrent metadata or title changes
- concurrent tag changes
- concurrent entity edits
- concurrent event date changes, including date only against timed
- relationship changes
- delete versus update

Non-overlapping field updates still produce a conflict when the same server version is
stale. Automatic merge is deliberately not applied to dates, amounts, titles, tags or
other user visible fields. There is no risky auto merge in the engine.

## Preserving both versions

On a conflict the Android engine:

1. Stores the local payload, server payload, base version, server version and changed
   fields in `sync_conflicts`.
2. Removes the rejected operation from the outbox so it is not retried blindly.
3. Leaves the local document row untouched until the user chooses.
4. Marks sync state `CONFLICTS`.

No user change is discarded. The server row is also untouched.

## Resolution

`ConflictResolver` supports three explicit paths:

- `keepLocal`: queues a new upsert with the server version as the base and the stored
  local payload. The row, conflict status and outbox operation commit together.
- `keepServer`: copies the server payload into the local row, stores the server version
  and marks the conflict resolved. No outbox operation is queued.
- `resolveMerged`: applies a merged payload to the local row and queues it against the
  server version.

Each path marks the conflict only after the local write succeeds. `keepLocal` and
`resolveMerged` then request a sync. Resolution is a new versioned operation, so both
devices converge after the resolved operation is accepted and pulled.

## Delete versus update

When a device deletes a row with an old base version, the server returns a conflict and
keeps the row. When a stale update reaches a tombstone, the server also returns a
conflict. The tombstone is not removed. A user can choose the server deletion or queue a
new update only through an explicit resolution path.

## UI

The sync screen shows state, pending operation count, open conflict count, last success
time and a safe error category. For each conflict it shows the local payload and server
payload side by side, the changed field names, and buttons to keep local or keep server.
The screen never shows a raw server exception.

## Limitations

- Automatic merging of non-overlapping fields is not enabled. Every stale write is
  reviewed, which is conservative and safe.
- The Android review UI has no free text merged editor yet, although
  `ConflictResolver.resolveMerged` supports a merged payload.
- Conflict rows are retained after resolution for audit. There is no cleanup task yet.
