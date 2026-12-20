# Keepsake threat model

This document describes the security model of the code as built. It does not claim
that every threat is fully mitigated. The risk register lists open risks.

## 1. Assets

- Document content, page text, OCR output, extracted fields and evidence.
- Entities, relationships, timeline events, conversations and automation rules.
- Passwords, access tokens, refresh tokens and session records.
- Identity, financial, insurance, medical and correspondence documents.
- Encryption keys, signing secrets, database credentials and backup files.
- Security audit records.

## 2. Trust boundaries

1. Android app sandbox and Android Keystore on the device.
2. Network between device and server. Production expects TLS termination in front of the
   server.
3. The Spring Boot server process.
4. PostgreSQL metadata database.
5. Object storage filesystem (or a future S3 compatible provider).
6. External AI providers, disabled by default.
7. Developer workstation and CI supply chain.

The server is not trusted for content confidentiality. It holds the storage key and can
decrypt uploaded binaries. This is not an end to end encrypted system.

## 3. Actors and entry points

Actors: anonymous attacker, authenticated user of another account, malicious document
author, attacker with a stolen or rooted device, malicious insider, compromised dependency
or pipeline.

Entry points: `/api/v1/auth/*`; account export and deletion routes; document, entity,
event and relationship routes; sync push, pull, status and device routes; upload, part,
complete, download and usage routes; automation routes; actuator, OpenAPI and Swagger;
Android share intents and the system file picker.

## 4. Data flows

1. Register or login. The server hashes passwords with Argon2id and returns a 15 minute
   JWT access token plus an opaque refresh token.
2. Protected calls send the access token in the Authorization header. The server checks
   signature, issuer, audience, expiry and session state.
3. Metadata is stored in PostgreSQL. Uploaded bytes are encrypted per part with
   AES-256-GCM and stored on the filesystem provider.
4. Refresh rotation uses one atomic update. Replay of an old token revokes the session.
5. Android encrypts tokens with an Android Keystore key. Local document text stays in the
   Room database.
6. The assistant is local by default. A remote provider is off until the user enables it.

## 5. Threat analysis

- Credential theft: login rate limiting, Argon2id, short access tokens bound to a session,
  session guard filter, hashed single use rotating refresh tokens, session revocation.
  Access tokens carry a key id and support rotation with previous keys. Rate limit
  counters are shared in PostgreSQL and each account has an API quota. Open risk: the
  HMAC tokens have no third party verification.
- Cross account access: every repository and service uses the token subject as owner id.
  Foreign resources return 404. Sync cursors and idempotency keys are account scoped.
  Open risk: row level security policies exist but the server role bypasses them and
  does not set the session account.
- Malicious documents: size, part count, MIME, file signature, part checksum and final
  SHA-256 checks. Uploaded documents pass a ClamAV INSTREAM scan before publishing and
  infected or unscannable files are deleted. The server never parses uploaded binaries.
  Open risk: no parser sandbox and the scanner is a single configured service.
- Prompt injection: retrieved text is marked untrusted and separated from instructions.
  The assistant has no tools, no SQL and no write action. Citations are validated.
  Open risk: prompt injection cannot be fully prevented with text rules.
- Compromised or rooted devices: Keystore keys are non-exportable and hardware backed when
  available, backup and device transfer are disabled, FLAG_SECURE blocks screenshots.
  Open risk: a rooted device or debugger can read app memory and bypass FLAG_SECURE. Room
  encryption is not implemented.
- Infrastructure and insiders: production secrets come from the environment, storage parts
  carry a key id and random nonce, old keys stay in the ring for rotation.
  Open risks: broad database user privileges in the running server, no installed backup
  timer and no live restore run. A least privilege role script, backup scripts,
  checksums, retention and timer config exist and were checked by script tests. The
  container now runs as a non root user.

## 6. Security assumptions

- Production terminates TLS and restricts database and storage network access.
- Secrets are random and kept out of source control.
- Host clocks are correct enough for token expiry.
- Users protect the lock screen and disable USB debugging on shared devices.
- Local profile placeholders are never used in production.

## 7. Risk register

| Risk | Likelihood | Impact | Treatment |
|---|---|---|---|
| Refresh token replay | Medium | High | Rotation, atomic consume, session revoke |
| Stolen unexpired access token | Low | High | Short life, session guard, logout revoke |
| Cross account id manipulation | Medium | High | Owner scoped queries, 404, tests |
| Malware in uploaded document | Medium | High | Signature, checksum and ClamAV scan before publish |
| Prompt injection in document text | Medium | Medium | Untrusted blocks, typed output, citations |
| Rooted device reads local data | Medium | High | Keystore, FLAG_SECURE, no hard guarantee |
| Server or key compromise | Low | Critical | Storage key ring rotation, no end to end encryption |
| Database credential leak | Low | Critical | Least privilege role prepared, not switched on |
| Unpatched dependency | Medium | High | Hygiene script, CVE scanner script, CI step added, no runner run |
| Backup loss or corruption | Medium | High | Backup and restore scripts tested locally, no live run |
