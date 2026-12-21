# Performance baseline

This file records only measurements that were actually observed. It does not claim
production capacity.

## Environment used for this run

- Host: Windows machine used for Keepsake development.
- Java: Temurin 17.0.21 for Android and backend builds.
- Android SDK: compile and target SDK 37, AGP 8.7.3, Gradle 8.14.
- Backend: Gradle 9.0.0, Spring Boot 3.4.1, embedded PostgreSQL for integration tests.
- No Docker daemon, Android device or emulator was used in this Prompt 20 pass.
- No production-like server, network or storage hardware was measured.

## Build and test measurements

| Check | Observed result |
|---|---|
| Android release build with metadata exclusions | 52 s cold, 14 s warm |
| Android debug, lint and release build together | 48 s warm |
| Android `:app:lintDebug` | Passed in 50 s |
| Android all module `testDebugUnitTest` | Passed in 1 min 49 s, 418 XML result files |
| Android release APK size | About 62 MB, unsigned and signed test builds |
| Backend targeted health test | Passed in 8 s |
| Signed test APK verification | V2 signature verified with a temporary test key |

These times include Gradle cache effects. They are build times, not runtime latency.

## Existing host benchmarks

Earlier milestones recorded host JVM benchmarks, not device or server benchmarks:

- Search: 1,000 documents and 3,000 chunks gave 6,000 records, average query about
  6 ms and a rebuild about 1.3 s.
- Knowledge graph: 500 documents, 300 entities and 1,800 edges gave 20 bounded depth 3
  traversals in 257 ms and 20 related document reads in 925 ms.
- Assistant synthetic corpus: about 17 ms average pipeline latency.

Those numbers were not rerun in this pass. They describe small synthetic data on a
development host and must not be quoted as production guarantees.

## Missing measurements

- No backend throughput or concurrent user test exists.
- No p50, p95 or p99 latency was measured for any API endpoint.
- No backend CPU, memory, database connection or disk IO baseline was measured.
- No upload or download throughput was measured with large documents.
- No sync, reminder scheduling or background queue load test exists.
- No Android startup time, frame timing, memory or battery profile was captured.

## Required load test plan

Before a production release, add a repeatable load test against a production-like host
and record the hardware, data set, tool, run time and error rate. Cover:

1. Registration, login and token refresh.
2. Document metadata list and detail.
3. Upload create, parts, complete and download.
4. Search, timeline and graph reads.
5. Assistant retrieval with a synthetic corpus.
6. Sync push and pull with many operations.
7. Background automation and reminder processing.

Report p50, p95, p99, error rate and resource use. Fix measured bottlenecks only.
