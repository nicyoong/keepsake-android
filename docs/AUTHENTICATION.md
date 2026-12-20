# Authentication

Keepsake uses Spring Security with a stateless JWT access token and a rotating opaque
refresh token. Both are bound to a server side auth session.

## 1. Registration and login

- `POST /api/v1/auth/register` creates an account and returns a token pair.
- `POST /api/v1/auth/login` verifies the password and returns a token pair.
- Passwords are hashed with Argon2id through the Spring Security encoder. Raw passwords
  are never stored, logged or audited.
- Login failures return the same generic error for an unknown email and a wrong password.
  The error detail no longer includes exception text.
- Login and registration attempts are rate limited per client address and audited. The
  counters are stored in PostgreSQL, so all nodes share the same limit. Each account
  also has an API request quota.
- Login and registration accept optional `deviceId`, `deviceName` and `clientVersion`
  fields. They are session context only and are never used as a credential.

## 2. Access token

- Signed with HMAC-SHA256 using `KEEPSAKE_JWT_SECRET`.
- The `kid` header names the signing key. `KEEPSAKE_JWT_KEY_ID` sets the new key id and
  `KEEPSAKE_JWT_PREVIOUS_SECRETS` holds old `id:secret` pairs for verification during
  rotation.
- Claims: `sub` is the account id, `sid` is the auth session id, `aud` is the API audience,
  `iss` is the token issuer, `iat` and `exp`.
- Lifetime: 15 minutes by default (`KEEPSAKE_ACCESS_TOKEN_TTL`).
- Spring Security validates the signature, issuer, audience and expiry on every request.
- `SessionGuardFilter` checks every authenticated request against the database. It rejects
  the token when the session is revoked or expired, or when the account is deactivated.
- Logout revokes the session, so the still unexpired access token stops working at once.

## 3. Refresh token lifecycle

1. Login or registration creates an `auth_sessions` row and a refresh token row.
2. The refresh token is 32 random bytes from a secure random source, sent to the client
   once as a base64url string. Only its SHA-256 hash is stored.
3. Refresh tokens have a 30 day lifetime (`KEEPSAKE_REFRESH_TOKEN_TTL`) and are rotated on
   every refresh.
4. Rotation uses one atomic conditional update. Only one concurrent refresh call succeeds.
   The losing call is treated as reuse.
5. Presenting a consumed, revoked or unknown refresh token revokes the whole session. All
   refresh tokens and the access token of that session stop working.
6. The client receives a new refresh token for the same session id.

Refresh tokens are never written to logs. The token itself appears only in the request
body and the response body.

## 4. Sessions and devices

- Each login creates a session with device id, device name, client version, creation time,
  last activity time and expiry.
- The session guard updates last activity at most once per configurable interval.
- `GET /api/v1/auth/sessions` lists the caller's active sessions.
- `DELETE /api/v1/auth/sessions/{id}` revokes one session of the caller.
- `DELETE /api/v1/auth/sessions` revokes all sessions of the caller.
- Session ownership is checked by account id. A foreign session id returns 404.
- On Android the tokens are stored encrypted with an Android Keystore key.

## 5. Logout

`POST /api/v1/auth/logout` with the refresh token revokes its session. The Android app
clears its local token store.

## 6. Password reset

- `POST /api/v1/auth/password-reset/request` accepts an email and always returns 202 for
  a valid address. A known active account gets a random 32 byte token with a 30 minute
  life. Only its SHA-256 hash is stored in `password_reset_tokens`.
- `POST /api/v1/auth/password-reset/confirm` consumes the token once, checks the password
  policy, stores the new hash, revokes every session and refresh token of the account
  and audits `AUTH_PASSWORD_RESET`.
- The repository contains only a local outbox notifier. It writes the message to the
  directory in `KEEPSAKE_PASSWORD_RESET_OUTBOX` for local development and tests. A real
  email delivery adapter is not implemented. Production fails startup when the outbox
  path is empty and must not treat the outbox as an email service.
- Unknown and inactive emails produce no token, no message and no error. Reset requests
  and confirmations use the shared auth rate limiter.

## 7. Standards evaluation

OAuth 2.0 and OpenID Connect are appropriate when Keepsake becomes an identity provider or
when social and enterprise login is required. They are not implemented. The current
system is a first party email and password API using Spring Security.

## 8. Not implemented

- Real email delivery, email verification, account recovery and MFA flows.
- Passkeys and step up auth.
- OIDC provider or external identity provider login.
- Server side refresh token family beyond the session record.
- An Android screen to view and revoke sessions.
