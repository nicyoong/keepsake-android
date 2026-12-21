# API compatibility

The backend contract lives under `/api/v1`. Android uses the same DTO fields through
Retrofit and kotlinx serialization with unknown keys ignored.

## Current compatibility rules

- Additive JSON fields are compatible. Android ignores unknown response fields.
- Do not remove, rename or change the type of an existing field in `/api/v1`.
- Do not change an existing status code for the same failure condition.
- Error bodies use one shape: `code`, `message`, `status`, `fieldErrors` and
  `correlationId`. Keep this shape for every protected and public route.
- Public routes are `/api/v1/health`, `/api/v1/health/live`,
  `/api/v1/health/ready`, `/actuator/health`, `/actuator/info` and the auth entry points
  listed in `SecurityConfig`.
- Sync cursors are signed and account scoped. A payload or cursor format change needs
  a new cursor version and a forced resync plan.
- Storage part encryption carries a format version and key id. Keep old read support
  until a documented migration finishes.

## Breaking changes

A breaking change needs one of these:

1. A new path version such as `/api/v2` with both versions served during migration.
2. A documented migration window with an Android minimum version gate.
3. A server change that accepts both old and new request shapes until old clients are
   retired.

Do not make a breaking backend change without a tested migration and rollback plan.

## Version state

- Android version name default is `0.1.0` and version code default is `1`.
- Backend health reports version `0.1.0`, which is a hard coded constant.
- Release builds accept version values from Gradle properties.
- No automated Android to backend compatibility matrix test exists.
- No feature flag system is implemented. Use additive API changes and server settings.

## Release checks

For every release, verify the Android client against the target backend commit with
registration, login, refresh, document list, upload, download, sync and account export.
Record the Android version and backend version pair in the release notes.

The release Android base URL is currently `https://api.keepsake.example/`. Set a real
endpoint or build flavor before shipping a store build. Debug uses the emulator host
`http://10.0.2.2:8080/` and is the only build allowed to use cleartext traffic.
