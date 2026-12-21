# Google Play checklist

This checklist is a preparation aid. Keepsake is not published. No Play Console
account, listing, privacy policy URL or test track exists in this workspace.

## Identity and store assets

- [ ] Confirm application id `com.keepsake.app` and app name `Keepsake`.
- [x] Adaptive launcher icon resources exist in the app.
- [ ] Add a splash screen design if required by the design owner.
- [ ] Prepare phone screenshots from a real release build and synthetic data.
- [ ] Prepare a 512 x 512 icon and a 1024 x 500 feature graphic.
- [ ] Write the short description, full description and release notes.
- [ ] Host a public privacy policy at a stable HTTPS URL.
- [ ] Complete the Data safety form from the actual code behavior.

## Build and signing

- [x] Release build produces an unsigned APK and an AAB locally.
- [x] External keystore signing is supported through protected values.
- [x] A temporary test key produced a signed APK with a valid V2 signature.
- [ ] Create the real upload keystore outside the repository and back it up safely.
- [ ] Enable Play App Signing and store recovery details with the release owner.
- [x] R8 minification is enabled and optional PDFBox classes are handled.
- [x] Release lint passes and the release build passes.
- [ ] Replace `https://api.keepsake.example/` with the real backend base URL.
- [ ] Set the real release version name and a new monotonic version code.
- [ ] Upload the signed AAB to internal testing and install it from Play.

## Permissions and data

Declared permissions in the merged manifest:

- `INTERNET`: backend account, sync and document transfer when the user configures a
  server.
- `ACCESS_NETWORK_STATE`: WorkManager network constraints and offline state.
- `POST_NOTIFICATIONS`: reminder and automation notifications.
- `RECEIVE_BOOT_COMPLETED`: reminder reconciliation after reboot.

Write a clear justification for each permission in the Play Console. Do not request
camera, location, contacts or broad storage access. Imports use the system document
picker.

## Data safety worksheet inputs

Verify these facts against the release build before submitting the form:

- No advertising, analytics or crash reporting SDK was found in the dependency files.
- Documents are processed locally on the device by default.
- If the user connects an account, the backend stores email, a password hash, document
  metadata, encrypted document objects and security audit events.
- Assistant history stays on the device unless a future remote provider is configured.
- Account export and deletion APIs exist on the backend. Deletion follows the
  documented lifecycle and may keep audit records for the retention window.
- Data is encrypted in transit with HTTPS in release builds and selected object parts
  are encrypted at rest. Do not claim end to end encryption or certifications.
- State clearly that data is not sold and no tracking SDK is included, if that stays
  true at submission time.

## Testing tracks

1. Internal testing: install the signed AAB, verify first launch, import, search,
   timeline, assistant, reminders, sync, export and deletion with synthetic data.
2. Closed testing: verify login, sync on two devices, offline behavior, notification
   navigation and account deletion with a small test group.
3. Production: release only after explicit approval and a passed acceptance run.

## Current blockers

- No login or onboarding UI, so account creation cannot be completed in the app.
- Sync covers documents only on Android.
- No real backend base URL, privacy policy, listing assets or Play Console setup.
- No physical device run of the release build in this pass.
