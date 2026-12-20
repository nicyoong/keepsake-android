# Document storage architecture

Binary document storage sits next to the existing metadata. Metadata stays in
PostgreSQL. Bytes stay in an object store. A document row can therefore exist with no
binary, and a device learns that a binary is available before it downloads it. The
Android app stays offline first: a failed upload never removes the local file.

## 1. Separation of concerns

| Concern | Owner |
|---|---|
| identity, title, tags, versions | `documents` and `document_version` |
| bytes | `StorageProvider` |
| upload progress | `upload_session` and `upload_part` |
| account space | `storage_quota` and `storage_reservation` |
| temporary read access | `download_session` |
| change notification | `change_log` through the sync engine |

The domain module `com.keepsake.server.domain.storage` has no vendor types and no Spring
annotations. The provider contract is:

- create an object
- initiate, upload one part of, complete and cancel a multipart upload
- open an object, optionally with an offset and length
- read object metadata
- delete an object
- check whether an object exists

`FileSystemStorageProvider` is the implemented durable provider. It writes objects under
one root, stages multipart parts under `.uploads`, and rejects any key that resolves
outside the root. It is used for local development and the integration tests. The S3
compatible provider described by the milestone is not implemented in this branch; see
the limitations.

## 2. Object keys

`ObjectKeyFactory` builds every key on the server:

    documents/{ownerId}/{documentId}/v{versionNumber}-{random32}

A client cannot send a key, a bucket or a prefix. The owner prefix supports account
scoped lifecycle rules, the document prefix groups versions, and the random suffix makes
a key unguessable. Keys are validated again at the provider boundary. Filenames are
sanitized for display only and never become a path.

## 3. Upload protocol

1. `POST /api/v1/documents/{documentId}/uploads` with expected size, lowercase SHA-256,
   MIME type, filename and optional device id.
2. The server checks ownership, the MIME allow list, the filename, the size limits and
   the part count, then reserves quota under a row lock.
3. The server generates the object key and starts a multipart upload. The session row
   stores the provider upload id and expires after the configured lifetime.
4. The client sends each part with `X-Part-SHA256`. Part size and part number are
   checked, the checksum is checked while the part is read, and the part is encrypted.
5. A repeated part with the same checksum returns the stored part. A repeated part with
   different content is a conflict, so a part is never silently replaced.
6. `POST /api/v1/uploads/{uploadId}/complete` requires every part, in order, with the
   expected total size.
7. The server completes the multipart upload, reads the object back, decrypts each part,
   checks the GCM tag, recomputes SHA-256 over the plaintext and compares size and
   checksum. It also checks the leading bytes against the declared type.
8. Only then does one transaction write the `document_version` row, consume the quota
   reservation, mark the stored document AVAILABLE and save the completed session.

No step exposes a document as available before step 8. `complete` is idempotent because
the version id equals the upload session id. A retry after a crash returns or writes the
same version.

Part size defaults to 5 MiB. The policy also limits the file size, the part count, the
account quota, the session lifetime and the download session lifetime. Limits are read
from `keepsake.storage.*` configuration. Parts are bounded in memory; the full document
is never loaded.

## 4. State machine

`DocumentState` allows these moves and rejects every other move:

    LOCAL_ONLY -> UPLOAD_PENDING, CANCELLED
    UPLOAD_PENDING -> UPLOADING, FAILED, CANCELLED
    UPLOADING -> VERIFYING, FAILED, CANCELLED
    VERIFYING -> AVAILABLE, FAILED
    AVAILABLE -> DOWNLOAD_PENDING, DELETION_PENDING
    DOWNLOAD_PENDING -> DOWNLOADING, AVAILABLE, FAILED
    DOWNLOADING -> VERIFIED, AVAILABLE, FAILED
    VERIFIED -> AVAILABLE, DELETION_PENDING
    FAILED -> UPLOAD_PENDING, CANCELLED, DELETION_PENDING
    CANCELLED -> UPLOAD_PENDING, DELETION_PENDING
    DELETION_PENDING -> terminal

The server stores ACTIVE, VERIFYING, COMPLETED, CANCELLED, EXPIRED and FAILED for an
upload session, and the document version state. The download states exist so Android can
use the same names for its local transfer state.

## 5. Finalization and recovery

The order is: complete the object, verify the object, then commit database state. A crash
between object completion and the database commit leaves the session VERIFYING. The
periodic cleanup job calls `complete` again for every VERIFYING session, which verifies
the existing object and commits the version. A session is never marked AVAILABLE on a
failed verification.

If verification fails, the object is deleted, the quota reservation is released and the
session becomes FAILED. A cancelled session aborts the multipart upload and releases its
reservation. An expired ACTIVE session is aborted and released by the cleanup job.

The provider object and the database can still disagree if a delete fails. Cleanup logs
the failure and never deletes a database row only because the object is missing. Object
retention is therefore explicit, not inferred.

## 6. Download protocol

1. `POST /api/v1/documents/{documentId}/downloads` verifies ownership and that the
   current version is AVAILABLE. It returns a download id that expires after five
   minutes by default.
2. `GET /api/v1/downloads/{downloadId}` checks the owner and expiry again, decrypts each
   encrypted part in order, verifies its GCM tag and writes the plaintext to the response.
3. The response carries `Content-Length`, `Content-Type`, `Accept-Ranges`, an ETag of the
   SHA-256, `X-Content-SHA256` and a sanitized `Content-Disposition`.
4. One byte range is supported. A range skips whole parts without decrypting them and
   decrypts only the overlapping part.

Object URLs are never public and never permanent. The download id is not the document id,
so a guessed document id cannot bypass authorization.

## 7. Quotas

`storage_quota` holds the account limit, used bytes and reserved bytes. `reserve` takes a
pessimistic row lock, compares `max - used - reserved` with the expected size and writes
a RESERVED row. Concurrent sessions therefore cannot oversubscribe the account.
`consume` moves the amount from reserved to used exactly once. `release` removes a
reservation exactly once. The amount is the server checked expected size, not a client
reported value after the fact. Reservations are released when a session is cancelled,
fails verification or expires.

`GET /api/v1/storage/usage` returns the limit, used, reserved and available bytes.

## 8. Versioning

Every completed upload creates one immutable `document_version`. Version numbers start at
one and increase per document. A replacement is a new upload session with a new version
row. The old object and row stay. The current version is the highest version number.
`GET /api/v1/documents/{documentId}/versions` lists history. See
`docs/DOCUMENT_VERSIONING.md`.

## 9. Synchronization integration

The metadata change feed still carries document fields, never bytes. After finalization
the server appends a change row whose payload adds:

- `binaryState`
- `binaryVersion`
- `binarySha256`
- `binarySize`
- `binaryMimeType`
- `binaryEncryption`

The document version is unchanged because availability is an advisory field. A device
uses the storage API to transfer bytes. A remote delete still uses the metadata tombstone;
binary versions are retained until an explicit retention policy removes them.

## 10. Cleanup and reconciliation

`StorageCleanupJob` runs on a configurable interval. It:

- aborts expired ACTIVE multipart uploads and releases their reservations
- retries VERIFYING sessions to finish a partial finalization
- deletes expired download sessions

Each operation is idempotent. No object is deleted because a row looks temporarily
inconsistent. Orphan object scanning and version retention deletion are not implemented.

## 11. Known limitations

1. Only the filesystem provider is implemented. No S3 or MinIO provider exists in this
   branch, and no MinIO integration test was run.
2. The server holds the encryption key, so this is not end to end encryption.
3. Range reads of an encrypted multipart object skip whole parts but still decrypt the
   overlapping part sequentially.
4. Orphan object reconciliation and retention based deletion of old versions are absent.
5. Each account has a general API request quota, but there is no separate upload or
   download transfer rate limit and no per device limit.
6. The Android app has no transfer UI yet, so progress and version history are visible
   only in the database and logs.
