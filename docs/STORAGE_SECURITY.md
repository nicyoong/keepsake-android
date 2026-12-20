# Storage security

This document states the boundary that binary storage actually implements. It avoids claims
the code cannot support.

## 1. Transport

Production must terminate TLS in front of the API. The Android client uses HTTPS in the
release build. Development uses plain HTTP against a local emulator host, and that is not
a production configuration.

## 2. Authorization

- Every upload, download, version, part and usage route requires a bearer access token.
- The account id comes from the token subject.
- A document or upload session owned by another account is a 404, so the API does not
  confirm that a foreign id exists.
- A client cannot send an object key, bucket or prefix.
- A download id is random and short lived. It is not the document id and cannot be
  derived from it.

## 3. Application level encryption at rest

`StorageEncryption` uses AES-256-GCM from the JDK provider. Cryptography is not written by
hand.

- A 256 bit key ring with key ids. New parts use the primary key id and old keys stay
  available for decryption during rotation.
- A random 96 bit nonce for every part. The nonce is written in the part header, so it is
  never reused with the same key.
- A 128 bit authentication tag.
- Associated data binds a part to its upload session id and part number, so a part cannot
  be moved to another session or renumbered without a tag failure.
- The stored object is the sequence of encrypted parts. No plaintext is written to the
  provider.

This protects data at rest in the object store. The server can decrypt every object, so
this is not end to end encryption. No client side key exists in this milestone, and
Android Keystore is not used for document keys. Android relies on app private storage and
full disk encryption for its local copies.

## 4. Key management

- The key is external configuration, never a source constant in production.
- The local and test profiles have a development key. The production profile requires
  `KEEPSAKE_STORAGE_ENCRYPTION_KEY`.
- New parts use `KEEPSAKE_STORAGE_ENCRYPTION_KEY_ID`. Old keys listed in
  `KEEPSAKE_STORAGE_PREVIOUS_ENCRYPTION_KEYS` stay readable during rotation.
- There is no automatic re-encryption job. Old keys must stay in the ring until objects
  are re-encrypted by a separate process that is not implemented.
- No key material is written to a database row, a log line or an API response.
- A lost key makes existing objects unreadable. This is stated, not recovered by a
  fallback.

## 5. Input validation

- MIME type must be on the allow list. `application/pdf`, PNG, JPEG, WebP, plain text,
  Markdown, CSV and the three OOXML document types are allowed.
- The filename extension never decides the type.
- The stored bytes are checked against a leading signature for PDF, PNG, JPEG and WebP
  during finalization.
- File size must be positive and within the configured maximum.
- Part count is bounded. Part size and part number are checked per request.
- Part checksums and the final SHA-256 are checked. A mismatch fails the upload.
- Filenames are stripped of path separators, control characters and leading dots before
  they are stored or returned.

## 6. Safe responses and logging

- Error responses use the shared error body with a stable code. Storage exception text is
  not returned.
- The server does not log document bytes, encryption keys, signed URLs or download ids.
- The download disposition filename is sanitized.
- Download responses set `Cache-Control: no-store`.

## 7. Quotas and abuse

Account storage is capped by `storage_quota` and a pessimistic reservation. This limits
disk use. Each account also has an API request quota of 300 requests per minute by
default. That quota covers all API routes, including upload and download routes. There
is no separate upload or download transfer rate limit.

## 8. Threats not covered

- A compromised server can read every stored document.
- Uploads pass a ClamAV INSTREAM scan before publish. Production requires scanner config
  and fails closed when the scan cannot complete. There is no PDF parser sandbox or
  content execution.
- No DLP, legal hold or per document access policy exists.
- No signed URL provider exists, because only the streaming provider is implemented.
- A stolen access token can read the account documents for the token lifetime.
