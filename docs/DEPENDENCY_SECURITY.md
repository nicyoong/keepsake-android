# Dependency and supply chain security

## 1. Current checks

- `scripts/check_dependency_hygiene.sh` fails on snapshot versions, dynamic version
  ranges, plain HTTP Maven repositories and obvious committed secret patterns in tracked
  source and configuration files. It runs without network access.
- `scripts/check_secrets.sh` scans tracked files for common key formats. A test script
  checks positive and negative cases with temporary Git repositories.
- `scripts/scan_dependencies.sh` runs `osv-scanner` (or `KEEPSAKE_CVE_SCANNER`) over
  the backend and Android projects and fails on findings. A fake scanner test checks
  success, failure and the missing tool case.
- `scripts/check_container_hardening.sh` rejects a `latest` tag, `ADD` and a root user
  in `backend/Dockerfile`. The runtime image now creates and uses user `keepsake`.
- `scripts/scan_container.sh` runs `trivy` (or `KEEPSAKE_CONTAINER_SCANNER`) for HIGH
  and CRITICAL image findings. It has a fake scanner test.
- `.github/workflows/security.yml` runs the setup, dependency CVE scan, container
  hardening check, secret scan, full backend build and tests, and the Android debug
  build and unit tests. The workflow file has not been executed on a CI runner.
- Dependencies use explicit versions in `android/gradle/libs.versions.toml` and
  `backend/gradle/libs.versions.toml`. No dynamic version or snapshot is declared.

## 2. Not enabled

- No dependency lockfile or Gradle dependency verification metadata is committed.
  Generated lockfiles are large and do not fit the small commit limit used here.
- The container CVE scan is not in the CI workflow. It needs a built image and a scanner
  such as trivy on the runner. The script was tested with a fake scanner only.
- The dependency CVE scan needs network access and was tested with a fake scanner only.
- No hosted secret scanning service or pre commit hook is configured. The secret scan
  runs as a repository script and as a workflow step.

These are known gaps. A production release process must add at least one vulnerability
scanner for Gradle and the container image and enable dependency locking or
verification. The workflow that runs the secret scan was not run on a runner here.

## 3. Review of dependencies and components

- Backend: Spring Boot with Spring Security, Spring Data JPA, Flyway, PostgreSQL JDBC
  driver, Kotlin and the Kotlin serialization library. All are actively maintained.
- Android: AndroidX, Compose, Room, Hilt, Retrofit, OkHttp and kotlinx serialization.
  MockK and JUnit are test only.
- No unmaintained cryptographic library was added. Cryptography uses JDK AES-GCM,
  Android Keystore and Spring Security Argon2id.
- Android declares only `INTERNET` and `ACCESS_NETWORK_STATE`. No advertising or
  analytics SDK is present.
- Docker images should be pinned by digest and run as a non root user in production.
  This is a deployment requirement, not verified here.

## 4. Update policy

- Review direct dependencies at least monthly and for every security advisory.
- Prefer patch and minor updates. Test the full backend and Android unit suites before
  merging.
- Do not adopt snapshot, alpha or beta versions in release branches unless needed for a
  security fix, with a tracked follow up to the stable version.
- Review new transitive or direct dependencies for maintenance status, permissions and
  network access before adding them.
- Remove a dependency when its function is no longer used.

## 5. Vulnerable dependency response

1. Triage the advisory: confirm the affected version and whether the vulnerable code path
   is used.
2. Patch or upgrade to a fixed version with tests, or disable the affected feature.
3. If no fix exists, record the risk in `docs/THREAT_MODEL.md` and apply a compensating
   control.
4. Rotate any credential that may have been exposed.
5. Record the decision and verification result in `PROJECT_STATUS.md`.
