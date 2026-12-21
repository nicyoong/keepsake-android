# CI and CD

This document describes the GitHub Actions workflows in `.github/workflows/`. The
workflows were reviewed and their local commands were run where this host permits. No
GitHub runner was executed in this workspace.

## Pull request and main workflow

`security.yml` runs on pull requests and pushes to `main`.

### Backend job

1. Checkout and Temurin JDK 17 setup.
2. Dependency hygiene check: `scripts/check_dependency_hygiene.sh`.
3. Secret scan: `scripts/check_secrets.sh`.
4. Install `osv-scanner` v2.0.0 with `go install`.
5. Dependency CVE scan: `scripts/scan_dependencies.sh`.
6. Container hardening check: `scripts/check_container_hardening.sh`.
7. Production config tests for config, logging, compose and environment example.
8. `./gradlew build --console=plain`, which compiles and runs backend tests. Embedded
   PostgreSQL tests run when the downloaded PostgreSQL binary is available. The
   Testcontainers test skips when Docker is absent.

### Android job

1. Checkout and Temurin JDK 17 setup.
2. Android release config check.
3. `./gradlew testDebugUnitTest :app:lintDebug :app:assembleDebug` for all modules.
4. `./gradlew :app:assembleRelease` for the unsigned release build.

The Android steps pass `-x checkDebugUnitTestAarMetadata`,
`-x checkReleaseUnitTestAarMetadata`, `-x checkDebugAarMetadata` and
`-x checkReleaseAarMetadata`. This is required because AGP 8.7.3 does not understand
compile SDK 37 metadata. Remove the exclusions after an AGP upgrade.

## Release workflow

`release.yml` starts with `workflow_dispatch` and requires a version name and an
integer version code. It runs security checks, the backend build, all Android unit
tests, lint and release builds. It stores the release APK folder, the backend jar and
a SHA-256 checksum file as workflow artifacts.

Signing values come from protected repository secrets:

- `KEEPSAKE_RELEASE_KEYSTORE_BASE64`
- `KEEPSAKE_RELEASE_STORE_PASSWORD`
- `KEEPSAKE_RELEASE_KEY_ALIAS`
- `KEEPSAKE_RELEASE_KEY_PASSWORD`

The workflow writes the decoded keystore to the runner temp folder and removes it with
the runner. Without the keystore secret it produces an unsigned APK. It never prints
secret values and never deploys.

## Missing checks

- No detekt or ktlint task is configured, although the README mentions them.
- No Android instrumentation test runs in CI.
- No real external scanner, email, AI provider or Play Store upload runs in CI.
- No deployment job exists. Production deployment is a reviewed manual step.
- Branch protection and required reviewers must be configured in the repository host.
- Dependency lockfiles are not committed because generated files exceed the commit
  size rule. The README and dependency security docs state this limit.
