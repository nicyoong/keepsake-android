# Key and secret management

This document lists every secret, how it is held and what happens when it is lost.

## 1. Secrets in the backend

| Name | Purpose | Source | Rotation |
|---|---|---|---|
| `KEEPSAKE_JWT_SECRET` | Active key that signs HS256 access tokens | Environment, required in production | Supported with `KEEPSAKE_JWT_KEY_ID` and `KEEPSAKE_JWT_PREVIOUS_SECRETS`. |
| `KEEPSAKE_JWT_KEY_ID` | Key id written in the token `kid` header | Environment, default 1 | Set a new id with a new secret during rotation. |
| `KEEPSAKE_JWT_PREVIOUS_SECRETS` | Old keys as comma separated `id:secret` pairs | Environment, default empty | Remove an old key after the 15 minute access token lifetime. Leave empty to revoke all tokens at once. |
| `KEEPSAKE_SYNC_CURSOR_SECRET` | Active key that signs account scoped sync cursors | Environment, required in production | Supported with `KEEPSAKE_SYNC_CURSOR_KEY_ID` and `KEEPSAKE_SYNC_PREVIOUS_CURSOR_SECRETS`. |
| `KEEPSAKE_SYNC_CURSOR_KEY_ID` | Key id written in signed cursors | Environment, default 1 | Set a new id with a new secret during rotation. |
| `KEEPSAKE_SYNC_PREVIOUS_CURSOR_SECRETS` | Old cursor keys as comma separated `id:secret` pairs | Environment, default empty | Remove an old key to reject cursors signed with it. |
| `KEEPSAKE_SCANNER_HOST`, `KEEPSAKE_SCANNER_PORT` | ClamAV scanner address | Environment, required in production | Change and restart. The scanner is not a signing secret. |
| `KEEPSAKE_STORAGE_ENCRYPTION_KEY` | Primary object encryption key, base64 32 bytes | Environment, required in production | Supported with a key id and previous key list. |
| `KEEPSAKE_STORAGE_ENCRYPTION_KEY_ID` | Key id for new encrypted parts | Environment, default 1 | Increment with a new key. |
| `KEEPSAKE_STORAGE_PREVIOUS_ENCRYPTION_KEYS` | Old keys as comma separated `id:base64` pairs | Environment, default empty | Remove a key only after all objects are re encrypted. |
| `DATABASE_PASSWORD` and `DATABASE_URL` | Database connection | Environment | Deployment responsibility. |
| `KEEPSAKE_ALLOWED_ORIGINS` | CORS allow list, not a secret | Environment | Change and restart. |

Local and test profiles contain fixed placeholder values. They must never be used for a
real deployment. The repository has no production secret.

## 2. Secrets on Android

- The token record is encrypted with an AES-256-GCM key in Android Keystore under the
  alias `com.keepsake.app.keystore.tokens`.
- The key is created on first use, is not exportable and is hardware backed when the device
  supports it. A device without hardware backing uses a software backed Keystore key and
  still keeps the key out of ordinary preferences.
- The encrypted record is stored in private SharedPreferences under
  `encrypted_tokens_v1`.
- The device identifier in a session is context only. It is never a credential.
- Clearing the token store removes the encrypted record. Uninstalling the app destroys the
  Keystore key and the private files.

## 3. Storage key lifecycle

- Creation: generate 32 random bytes, `openssl rand -base64 32`, and set the environment
  variables.
- Use: new parts use the primary key id. Each part header stores the key id.
- Rotation: add a new primary key id, keep old keys in the previous list. This does not
  make existing documents inaccessible.
- Revocation: remove a key from the ring makes objects that still use it unreadable. This
  is a deliberate fail closed result and it is reported as `IntegrityException`.
- Destruction: remove the environment value. No copy exists in the repository or database.
- Recovery: there is no key escrow or recovery service. If the key ring is lost, the
  encrypted objects cannot be decrypted.

## 4. User device loss

- A lost device keeps its Keystore key inside the device. A remote session revocation stops
  the refresh token and the access token from working on the server.
- Remote revocation does not erase local app data on the device. If the device is lost and
  unlocked, local data may be readable. No remote wipe exists.
- Android backup and device transfer are disabled for app data.
- The user can revoke all sessions through the session API. A dedicated Android screen for
  session management is not implemented.

## 5. What happens when a key is unavailable

- A missing JWT secret stops startup because the secret length is checked.
- A missing storage key id fails decryption. The server does not return partial plaintext
  and does not delete the row.
- A lost database password blocks the server from starting its data source.
- Android token decryption failure clears the token record and requires a new login. Room
  data is unaffected.

## 6. Not implemented

- Cloud KMS, HSM backed wrapping and envelope keys per account or per document.
- Automated re encryption after storage key rotation.
- Automatic removal of retired signing keys.
- Key recovery phrases or escrow.
- Hardware backed key attestation checks.
