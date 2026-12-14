# Prompt 15 engineering report

Branch: `feature/prompt-15-document-storage`

This report describes what was built, what was verified on this host, and what was not
built. It does not claim behavior that was not observed.

## 1. Summary

Secure document storage and transfer is implemented as a backend subsystem plus an
Android transfer client.

- Backend: provider seam, durable filesystem provider, resumable multipart upload
  sessions, per part checksums, AES-256-GCM encryption, final size and SHA-256
  verification, immutable document versions, transactional quota reservations,
  authenticated short lived downloads with one byte range, cleanup and interrupted
  finalization recovery, and binary availability fields on the sync change feed.
- Android: Room version 14 transfer tables, a resumable upload and download engine,
  atomic download promotion, size and checksum verification, and a WorkManager worker
  and scheduler.

## 2. Storage architecture

Metadata and bytes are separate. PostgreSQL owns document identity, version rows,
sessions, parts and quotas. A `StorageProvider` owns bytes. The domain layer has no
vendor type. Object keys are generated on the server as
`documents/{ownerId}/{documentId}/v{n}-{random}` and are never accepted from a client.

The implemented provider is `FileSystemStorageProvider`. It stages multipart parts under
`.uploads`, assembles them on completion, supports offset and length reads, and rejects a
key that resolves outside its root. It is durable and is used by the integration test.

The S3 compatible provider requested by the milestone is not implemented. The provider
interface has every operation an S3 provider needs, but no AWS or MinIO dependency, no
bucket configuration and no MinIO integration test exist in this branch. This is the
largest gap in the milestone.

## 3. Upload protocol

1. Create a session with expected size, SHA-256, MIME type, filename and optional device.
2. The server validates ownership, the MIME allow list, the filename, the size, the part
   count and the quota, then starts a multipart upload.
3. Parts are sent as raw bytes with `X-Part-SHA256`. The server checks part size, part
   number and checksum, then encrypts and stores the part.
4. A repeated identical part is idempotent. A different body for the same part number is
   a conflict.
5. Completion requires every part in order and the exact total size.
6. The object is completed, read back, decrypted part by part, authenticated with GCM,
   digested with SHA-256 and checked for a leading file signature.
7. One transaction writes the version, consumes the reservation, marks the document
   AVAILABLE and marks the session COMPLETED. Only then is the binary reported available.
8. The version id equals the session id, so completion is idempotent.

The default part size is 5 MiB. Part size, maximum file size, maximum part count, session
lifetime, download lifetime and quota are configuration. A part is held in memory, never
the whole document.

## 4. Download protocol

`POST /api/v1/documents/{documentId}/downloads` checks ownership and availability and
returns a random download id that expires after five minutes. `GET
/api/v1/downloads/{downloadId}` checks the owner and expiry, then streams decrypted parts
in order. The response sets content length, content type, accept ranges, an ETag of the
SHA-256, the checksum header and a sanitized disposition. One `Range: bytes=a-b` request
is supported. A whole part before the range is skipped without decryption.

## 5. Encryption and key management

- AES-256-GCM from the JDK provider, no hand written cryptography.
- A random 96 bit nonce per part, written in the part header, so a nonce is never reused
  with the same key.
- The upload session id and part number are associated data, so a part cannot be moved or
  renumbered without an authentication failure.
- The key is a base64 32 byte value from `keepsake.storage.encryption-key`. The
  production profile requires `KEEPSAKE_STORAGE_ENCRYPTION_KEY`.
- No key is stored in a database row, a log line or a response.

This is encryption at rest on the server, not end to end encryption. The server can
decrypt every object. There is no key id, rotation, re-wrap, device key or Android
Keystore document key. A lost key makes existing objects unreadable.

## 6. Versioning and quota

Every completed upload creates one immutable `document_version`. Version numbers start at
one, a unique `(document_id, version_number)` rejects concurrent duplicates, and old rows
and objects are never overwritten. The current version is the highest number. The history
endpoint lists versions without object keys.

`storage_quota` holds limit, used and reserved bytes. `reserve` takes a pessimistic row
lock and compares available space with the expected size. `consume` moves reserved to
used once. `release` returns reserved once. Cancelled, failed and expired sessions release
their reservation. Quota is based on the server checked size, not a client claim.

## 7. Recovery and cleanup

- A crash between object completion and the database commit leaves the session VERIFYING.
  The cleanup job calls completion again, which verifies the existing object and commits
  it. A failed verification deletes the object, releases the quota and marks the session
  FAILED.
- Expired ACTIVE sessions are aborted and released.
- Expired download sessions are deleted.
- The Android table stores every completed part and the temporary download file keeps
  received bytes, so process death resumes without resending parts or bytes.
- Objects are never deleted only because a database row looks inconsistent.

## 8. Android client

`DocumentTransferEngine` enqueues an upload from a local document row, checks the source
size and SHA-256 before the first part and again after completion, sends only missing
parts, and records each part. A changed source fails with `SOURCE_CHANGED` and is not
reported as uploaded.

Downloads create a fresh short lived ticket per run, resume with `Range` from the current
temporary file length, verify the final size and SHA-256, then rename the temporary file
into `keepsake/downloads/{documentId}/v1.bin` and update the document row. A failed
verification deletes the temporary file and never writes the final path.

`TransferWorker` uses a connected network constraint and exponential backoff.
`TransferScheduler` keeps one unique one time job and one unique periodic job. The
application registers the periodic job at startup.

There is no transfer user interface. Progress, pending and failed state, cloud
availability, retry, cancel, storage usage and version history are not shown on screen.
The engine and persistence exist, but the user cannot see or start a transfer from the
app.

## 9. Verification results

Observed on this host with JDK 17:

- Backend `./gradlew build`: PASS. Every module compiles, all unit tests pass and the
  boot jar is built.
- Backend embedded PostgreSQL integration test: PASS, 11 tests. It runs the real Flyway
  migrations V1 to V6 and Hibernate validation, then covers binary upload, download,
  replacement, version history, interrupted upload resume, part checksum rejection,
  cross account access, byte range and storage usage.
- Backend domain storage tests: PASS. State machine, object keys, content policy,
  encryption round trip, wrong key, modified ciphertext, wrong associated data, filesystem
  multipart, upload, resume, corruption, quota, download, range and expiry.
- Android `:core:database:testDebugUnitTest`, `:features:sync:testDebugUnitTest`,
  `:core:network:testDebugUnitTest`, `:app:testDebugUnitTest`: PASS.
- Android `:app:assembleDebug`: PASS.
- Room migration chain test: PASS for versions 1 to 14. The transfer DAO test opens the
  version 14 schema in memory.

Not run:

- No MinIO and no S3 integration test. Docker is not installed on this host and no S3
  provider exists.
- No Testcontainers test. It skips without Docker, as in Prompt 14.
- No emulator or physical device. The Android UI was not exercised, and no upload or
  download ran on a device.
- No end to end two device scenario.
- No performance benchmark. Upload throughput, download throughput, memory, resume
  efficiency, checksum time and finalization latency were not measured. No numbers are
  invented.

## 10. Git commits

All work is on `feature/prompt-15-document-storage`. A follow-up request asked
for a history where every commit changes fewer than 100 lines and carries its
implementation and test code together, so the branch was rebuilt in one pass
with the same final tree. No prohibited dash character was found in the changed
source files or the commit messages.

Every commit adds a part of the implementation, a part of its test and a part of
the documentation. The last column counts the implementation and test lines that
the commit changes; the documentation slice of the same commit is smaller than the
headroom left under the 100 line limit.

| Commit | Title | Changed lines |
|---|---|---|
| 1 | Add the DocumentState states | 65 |
| 2 | Add DocumentVersion to the storage models | 51 |
| 3 | Add UploadSession to the storage models | 61 |
| 4 | Add ObjectKeyFactory to the object key factory | 77 |
| 5 | Add sanitizeFilename to the object key factory | 37 |
| 6 | Add DocumentContentPolicy to the document content policy | 80 |
| 7 | Add the StorageProvider contract | 45 |
| 8 | Add StorageEncryption to the storage encryption | 77 |
| 9 | Add decryptTo to the storage encryption | 52 |
| 10 | Add associatedData to the storage encryption | 50 |
| 11 | Add FileSystemStorageProvider to the file system storage provider | 74 |
| 12 | Add directory to the file system storage provider | 53 |
| 13 | Add delete to the file system storage provider | 64 |
| 14 | Add the StorageRepository contract | 50 |
| 15 | Add saveSession to the storage repository | 58 |
| 16 | Add CreateUploadCommand to the upload service | 66 |
| 17 | Add sha to the upload service | 52 |
| 18 | Add putPart to the upload service | 65 |
| 19 | Add complete to the upload service | 60 |
| 20 | Add cancel to the upload service | 53 |
| 21 | Add requireActive to the upload service | 64 |
| 22 | Add verify to the upload service | 72 |
| 23 | Add ByteRange to the download service | 50 |
| 24 | Add DownloadService to the download service | 73 |
| 25 | Add plan to the download service | 52 |
| 26 | Add encrypted to the download service | 64 |
| 27 | Add write to the download service | 46 |
| 28 | Add StorageMaintenance to the storage maintenance | 66 |
| 29 | Add the document_version storage table | 55 |
| 30 | Add the upload_session storage table | 68 |
| 31 | Add Persist binary versions and serve storage endpoints | 69 |
| 32 | Add DocumentVersionJpaEntity to the storage persistence | 56 |
| 33 | Add UploadSessionJpaEntity to the storage persistence | 50 |
| 34 | Add the StoredDocumentJpaRepository contract | 67 |
| 35 | Add JpaStorageRepository to the storage persistence | 57 |
| 36 | Add saveVersion to the storage persistence | 53 |
| 37 | Add savePart to the storage persistence | 64 |
| 38 | Add release to the storage persistence | 64 |
| 39 | Add UploadSession to the storage persistence | 50 |
| 40 | Add UploadSessionResponse to the storage dtos | 70 |
| 41 | Add DocumentVersionResponse to the storage dtos | 61 |
| 42 | Add Persist binary versions and serve storage endpoints (2) | 60 |
| 43 | Add get to the upload controller | 62 |
| 44 | Add Persist binary versions and serve storage endpoints (3) | 49 |
| 45 | Add DownloadController to the download controller | 77 |
| 46 | Add Persist binary versions and serve storage endpoints (4) | 55 |
| 47 | Add StorageConfig to the storage config | 58 |
| 48 | Add downloadService to the storage config | 63 |
| 49 | Add StorageCleanupJob to the storage cleanup job | 52 |
| 50 | Add LocalTransferEntity to the local transfer entity | 67 |
| 51 | Add the LocalTransferDao contract | 66 |
| 52 | Add upsert to the local transfer entity | 54 |
| 53 | Add migrate to the keepsake migrations | 58 |
| 54 | Add UploadSessionDto to the transfer dtos | 59 |
| 55 | Add DownloadTicketDto to the transfer dtos | 65 |
| 56 | Add createUpload to the keepsake api | 60 |
| 57 | Add DocumentTransferEngine to the document transfer engine | 71 |
| 58 | Add enqueueDownload to the document transfer engine | 52 |
| 59 | Add cancel to the document transfer engine | 63 |
| 60 | Add stored to the document transfer engine | 53 |
| 61 | Add input to the document transfer engine | 64 |
| 62 | Add now to the document transfer engine | 60 |
| 63 | Add the TransferRemote contract | 68 |
| 64 | Add completeUpload to the transfer remote | 50 |
| 65 | Add TransferScheduler to the transfer worker | 59 |
| 66 | Add files to the transfer module | 55 |

## 11. Acceptance criteria

| Criterion | Status |
|---|---|
| 1. Object storage integration | Partial. Filesystem provider only. |
| 2. Upload sessions | Met. |
| 3. Multipart uploads | Met. |
| 4. Upload resumption | Met on server and Android engine. |
| 5. Server integrity verification | Met. |
| 6. Android background uploads | Met at engine and worker level; not run on a device. |
| 7. Secure download APIs | Met. |
| 8. Download resumption | Met with one byte range and a temporary file. |
| 9. Local integrity verification | Met. |
| 10. Encryption implemented and documented | Partial. Server side at rest only, no Android Keystore. |
| 11. Document versioning | Backend met. Android history is not shown. |
| 12. Storage quotas | Met. |
| 13. Cleanup and reconciliation | Partial. Sessions and interruptions are handled; orphan objects and retention deletion are not. |
| 14. Synchronization integration | Partial. Availability fields reach the change feed; Android does not act on them automatically. |
| 15. Android offline first | Met. Local files and metadata are unchanged by a failed transfer. |
| 16. No full memory loading | Met. Parts and temporary buffers are bounded. |
| 17. Security tests | Partial. Ownership, checksum, encryption and range are tested; upload rate limiting is absent. |
| 18. Android and backend builds | Met. |
| 19. Database migrations | Met. Flyway V6 and Room 13 to 14. |
| 20. Commit conventions | Met. Every commit is below 100 changed lines and includes its test. |

## 12. Known limitations

1. No S3 or MinIO provider and no MinIO test.
2. No Android transfer screen, progress, retry, cancel, storage display or version
   history.
3. No app level key on Android and no end to end encryption. The server can decrypt.
4. No key rotation, key id or recovery for a lost storage key.
5. No orphan object scanner, no retention policy and no per version deletion.
6. No upload or download rate limit and no per account concurrency limit.
7. Downloads always use the current version on Android. Historical versions are
   available only through the API.
8. The change feed carries availability fields, but the Android sync engine ignores them
   and does not enqueue a download automatically.
9. A server restart during an upload is handled by session state and the provider's
   durable parts, but this was not exercised with a real provider restart.
10. No large file or throughput measurement was made.
