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
