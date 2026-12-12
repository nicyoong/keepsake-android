# Document versioning

A document has metadata and zero or more immutable binary versions. Versioning keeps the
original bytes when a user replaces a file.

## Model

`document_version` holds:

| Field | Meaning |
|---|---|
| `id` | version id, equal to the upload session id |
| `document_id` | the existing document, reused and never duplicated |
| `owner_id` | account owner |
| `version_number` | 1, 2, 3 in creation order, unique per document |
| `object_key` | server generated storage key, unique |
| `storage_provider` | provider name |
| `original_filename`, `mime_type` | display and response metadata |
| `file_size`, `sha256` | verified plaintext size and checksum |
| `encryption_algorithm` | `AES-256-GCM` |
| `state` | document state, AVAILABLE when verified |
| `device_id` | device that started the upload, when supplied |
| `created_at`, `deleted_at` | time and optional retention tombstone |

The object key includes the version number but the number is authoritative in the
database. Old versions are never overwritten. A new upload always creates a new key and a
new row.

## Current version

The current version is the highest version number for the document. A download without a
`versionId` uses it. A download with a `versionId` returns that exact version if it
belongs to the same document and account and is AVAILABLE.

## Replacement

1. The client creates a new upload session for the existing document id.
2. The session gets the next version number when the key is generated.
3. Completion verifies the bytes and inserts one new version.
4. The previous version and object stay untouched.
5. The change feed carries the new binary availability fields.

Two concurrent sessions can compute the same next number. The unique index
`(document_id, version_number)` rejects one transaction, so a concurrent replacement
fails cleanly instead of overwriting history. The affected session can be completed again
after the failure.

## History

`GET /api/v1/documents/{documentId}/versions` lists versions oldest first. It returns the
version number, state, size, checksum, MIME type, original filename, encryption algorithm
and creation time. It does not return an object key.

## Deletion

Metadata deletion remains a soft delete through the sync tombstone. Version rows and
objects are not deleted by that action. A retention policy that removes old versions is
not implemented, so deleting a document currently leaves its binary versions in place.
This is a deliberate safe default, not an oversight.

## Sync behavior

Binary metadata is additional fields on the document change payload. The document
metadata version does not change because availability is not a user edit. A device that
already has a local file keeps it when an upload fails or a remote version changes.

## Android

The Android transfer table records the direction and the remote document id. Downloads
are named `keepsake/downloads/{documentId}/v1.bin` and promoted atomically after checksum
verification. A replacement download would use the same path because the Android client
does not request a specific version yet. Version selection and a history screen are not
implemented on Android.

## Limitations

1. No UI shows version history on Android.
2. No endpoint deletes one historical version.
3. No retention job removes old objects.
4. The Android client always downloads the current version.
5. Version numbers are not exposed in the local document row.
