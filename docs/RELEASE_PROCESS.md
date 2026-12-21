# Release process

This document defines how Keepsake releases are versioned, built, checked and
approved. No release has been published yet.

## Versioning

Keepsake uses semantic versioning: `MAJOR.MINOR.PATCH`.

- Increment MAJOR for an incompatible API or data format change.
- Increment MINOR for compatible features.
- Increment PATCH for compatible fixes.
- Increment the Android version code for every build sent to any Play track. Never
  reuse a version code.
- Android version name and version code come from `KEEPSAKE_VERSION_NAME` and
  `KEEPSAKE_VERSION_CODE` Gradle properties.
- Keep `GET /api/v1/health` version text in step with the backend release. It is
  currently the constant `0.1.0`.

## Build identification

- Backend image tag: `keepsake-server:<version>`.
- Android artifact name: `app-release.apk` or an app bundle with the same version.
- Record the Git commit SHA, workflow run URL and SHA-256 checksum with each artifact.
- Store the checksum file next to the artifact and verify it before use.

## Pre release checklist

1. All required checks pass on the release commit.
2. Backend `./gradlew build` passes with embedded PostgreSQL tests.
3. All Android unit tests and `:app:lintDebug` pass.
4. `:app:assembleDebug` and `:app:assembleRelease` pass.
5. Security scans run and have no unexplained critical findings.
6. Database migrations were tested on a copy of the previous release schema.
7. Release notes list user visible changes, migrations, configuration changes and
   known limits.
8. Signing secrets are set in the protected release environment, not in the repo.
9. The signed artifact is verified with `apksigner verify --print-certs`.
10. The release candidate passes the internal testing checklist on a clean device.

## Build and approval

1. Start the manual `release` workflow on a reviewed commit on `main`.
2. Provide the version name and a new integer version code.
3. Wait for checks, artifact storage and checksum generation.
4. A second reviewer checks the workflow output, checksum and release notes.
5. Publish to internal or closed testing only after that review.

Production deployment needs explicit release authorization. Configure environment
protection and required reviewers in GitHub before using production secrets. The
workflow has no deploy job, so deployment remains a separate reviewed operation.

## Rollback

- Android: halt the staged rollout in Play Console. Do not reuse the version code.
- Backend: redeploy the previous image tag when no schema change is incompatible.
- Database: Flyway migrations are forward only. Restore the verified pre release
  backup if a migration must be reverted.
- Record the rollback reason in the release notes and incident record.

## Compatibility

The Android app and backend share `/api/v1`. Additive fields are compatible. Removing
or renaming a field needs a new API version or a documented migration window. See
`docs/API_COMPATIBILITY.md` for the current contract rules.
