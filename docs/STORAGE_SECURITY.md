# Storage security

This document states the boundary that Prompt 15 actually implements. It avoids claims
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

- One configured 256 bit key, supplied as base64 through
  `keepsake.storage.encryption-key`.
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
