# Keepsake server security model

This document describes the security foundation built in Prompt 13 and the choices that
are deliberately deferred. The Android app still keeps document content on the device;
the server stores metadata only.

## 1. Identity model

The initial server is self contained. Accounts register with an email and a password,
and the server issues its own tokens:

- Access token: a signed JWT (HS256) with the account id in `sub`, the email, the
  issuer and a 15 minute expiry.
- Refresh token: an opaque random 256 bit value. Only its SHA-256 hash is stored.
  It expires after 30 days, rotates on use and is revoked on logout and deactivation.

This is not an OAuth 2.1 or OpenID Connect implementation and it does not pretend to be
one. The trade-offs:

- Simple to run and test with no external identity provider.
- One shared HMAC secret must be rotated and protected. It is not a public key and
  cannot be verified by a third party.
- The migration path is Spring Security's resource server: replace the decoder with an
  issuer URI and JWK set, keep the `sub` claim as the account id, and keep the same
  authorization checks. An OIDC provider can then own passwords, MFA and recovery.

## 2. Password handling

- Argon2id through `Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8()`.
- The password is never stored in plaintext, never returned and never logged.
- Policy: 12 to 128 characters with at least one letter and one digit. The policy is
  checked before hashing.
- Login returns one generic message for a wrong password, an unknown email and a
  deactivated account.
- No custom cryptography is implemented. Hashing, signing and random values come from
  Spring Security, Nimbus and the JDK.

## 3. Authorization and tenancy

Every protected resource is owned by one account. The account id comes from the signed
token subject through `Authentication.userId()`. A request field never supplies the
owner.

- Every repository read is scoped by owner: `findByIdAndOwnerId`,
  `findAllByOwnerIdAndDeletedAtIsNull`.
