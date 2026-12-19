# Android security

This document describes the Android security controls as built and their limits.

## 1. Permissions and components

- Declared permissions: `INTERNET` and `ACCESS_NETWORK_STATE`. No camera, contacts,
  location, storage or microphone permission is declared.
- Files are imported through the system picker and share intents, so the app does not need
  broad storage permission.
- Only the launcher activity is exported. The file provider sets `exported="false"` and no service or receiver is declared.
- Cleartext traffic is disabled by platform default policy. Debug builds talk to the
  emulator host over HTTP on the local development network only.

## 2. Credential storage

- The token pair is stored through `EncryptedTokenStore`, which encrypts before writing.
- `KeystoreSecretCipher` creates an AES-256-GCM key in `AndroidKeyStore` with alias
  `com.keepsake.app.keystore.tokens`. The key is non-exportable and hardware backed when
  the device provides it. A device without hardware backed keys uses a software backed
  Keystore key with the same API and no weaker fallback file.
- `SharedPreferencesTokenStorage` keeps the encrypted record in the private
  `keepsake_auth` preferences under `encrypted_tokens_v1`. It never writes token text.
- An undecryptable record is cleared and the user must sign in again. It is not silently
  ignored and no plaintext is written.
- The network module wires the real encrypted store at startup. The old in-memory store
  class remains for tests and previews only.
- Logout clears the local token store.

Verification note: the encryption wrapper and the storage wrapper are covered by JVM unit
tests with a test cipher and a mock preferences object. `KeystoreTokenStoreTest` ran on
the headless `Medium_Phone_API_37.0` emulator and passed 2 of 2 tests. It checked that no
token text reaches preferences, that a reload decrypts with the Keystore key, that the
key is not exportable, that a corrupt record is cleared and that the app disallows
backup. It was not run on a physical device.

## 3. Screen and recents protection

- `MainActivity` calls `secureWindow(window)` before setting content.
- `secureWindow` adds `FLAG_SECURE`. This blocks screenshots, screen recording and the
  recent apps thumbnail.
- A Robolectric test verifies the flag is set and the flow does not depend on the activity
  view model.
- Limitation: an attacker with root or an active instrumentation session can bypass
  FLAG_SECURE.

## 4. Backup and device transfer

- `android:allowBackup="false"` is set.
- `android:fullBackupContent="false"` is set.
- `android:dataExtractionRules` points to `res/xml/data_extraction_rules.xml`, which
  excludes root, file, database, shared preferences and external domains from cloud backup
  and device to device transfer.
- A Robolectric test and an emulator instrumented test check the application info does
  not have `FLAG_ALLOW_BACKUP`.
- Limitation: an unlocked device with USB debugging can use `adb backup` only when the app
  allows it, which it does not, but a rooted device can copy app files.

## 5. Local data at rest

- Room stores documents, extracted fields, entities, events, conversations, automation
  rules, reminders and sync state in the app private database.
- The database is protected by the app sandbox and platform file based encryption only. It
  is not encrypted with a separate application key and SQLCipher is not used. This is a
  known gap. SQLCipher with Room is evaluated as a future change and must be tested on
  device before adoption.
- Temporary imports use app private cache and are deleted after processing.
- The app does not write document text or tokens to logs.

## 6. Device identity

- The optional device identifier sent at login is context for session listing. It is not a
  credential and not a secret.
- Server sessions are bound to refresh tokens and a session id. Remote revocation works
  from any session or from an operator with database access.
- No hardware attestation, Play Integrity or root detection is implemented. Such signals
  are not proof of trust and can be bypassed. The design does not claim to protect a
  compromised device.

## 7. Not implemented or not verified

- Local database encryption with a Keystore wrapped key.
- Remote wipe of local app data after device loss.
- Android UI for session listing and revocation.
- Biometric app lock and step up authentication.
- Instrumented tests on a physical device, or emulator UI checks for FLAG_SECURE and
  screens.
- Dependency vulnerability scanning in CI.
