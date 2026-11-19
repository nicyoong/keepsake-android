# PROJECT_STATUS

## Completed milestones

- **M0** Foundations and build scaffolding: both codebases scaffolded; CI-able structure
  in place.
- **M1** Domain models and shared primitives: `core:common` (`Result`, `Ulid`),
  `core:model` (all shared data types), `server:domain` (`Doc`), `server:common`
  (`ApiError`), `server:api` (`ProblemDetails`, `HealthController`,
  `GlobalExceptionHandler`).
- **M2** Design system in `core:ui`: semantic color tokens (light and dark),
  `KeepsakeColorScheme`, `KeepsakeTypography`, `KeepsakeShapes`, `Dimens`,
  `KeepsakeTheme`, and the full reusable component set (foundation, input,
  content, and feedback) with Compose previews and a developer showcase screen.
  Token, contrast, and Compose UI unit tests pass.

## Design system decisions (M2)

- **Module.** The design system stays in `:core:ui`, the module named by
  `docs/03-android-architecture.md`. No parallel `core:designsystem` module exists.
- **Theme strategy.** `KeepsakeTheme(darkTheme = null)` follows the system setting.
  Passing `true` or `false` forces a theme. The app root owns the theme; components
  and the scaffold do not wrap content in a second `KeepsakeTheme`.
- **Semantic colors.** Material roles cover the common cases. Tokens without a
  Material role (success, warning, info, disabled, selected, focus, border, text
  tiers) live in `KeepsakeSemanticColors` and are read through `KeepsakeTheme.colors`.
- **Contrast.** The muted bronze is a fill (`accent`); interactive primary uses the
  darker `accentText` value. Light secondary text was darkened from `#777870` to
  `#676860`. Unit tests enforce AA contrast for the primary text and semantic pairs.
- **Spacing, shape, and elevation.** Spacing follows a 4dp scale from 4dp to 48dp.
  Corner radii are 4dp, 6dp, 8dp, 12dp, and 16dp plus a pill radius. Elevation tokens
  stay low (0dp to 3dp) so hierarchy comes from spacing and borders.
- **Typography.** One system sans family with display, headline, title, body, label,
  and caption styles. Values use `sp`, so system font scaling applies.
- **Icons.** Material Icons Extended is the only icon source, exposed through
  `KeepsakeIcons`. Navigation uses outlined glyphs at rest and filled glyphs when
  selected.
- **Components.** Components are stateless apart from transient visual state. Click
  handling, selection, and visibility are caller-owned. Every component supports
  light and dark themes, has a sensible default, and exposes accessibility semantics.
- **Navigation.** Five primary destinations: Home, Library, Search, Timeline, and
  Assistant. `KeepsakeDestinations.primary` holds the labels and icon pairs.
- **Showcase.** `DesignSystemShowcase` is an internal developer screen, currently
  wired into `MainActivity` for review. It is not a product screen.

## Current project structure

    android/
      app/                          application shell, MainActivity, Hilt
      core/common/                  Result, Ulid
      core/model/                   shared data types (Document, Chunk, Entity, ...)
      core/ui/                      Compose design system, UiState, StateRenderer
      core/database/                Room entities, DAOs, FTS5
      core/local/                   KeyProvider (Keystore)
      core/network/                 Retrofit + OkHttp
      domain/                       repository interfaces
      features/{ingest,search,answer,graph,library,sync}/

    backend/
      server/common/                ApiError (pure JVM error model)
      server/domain/                Doc
      server/ingest/                (stub, M3+)
      server/sync/                  (stub, M11+)
      server/persistence/           (stub, M9+)
      server/security/             SecurityConfig (Spring Security)
      server/api/                  HealthController, GlobalExceptionHandler,
                                   ProblemDetails, ProblemDetailsTest
      server/app/                  application entry point, Flyway, config,
                                   logback, ApplicationContextTest (Testcontainers)

    infrastructure/
      docker-compose.yml            PostgreSQL + pgvector
      README.md

    docs/
      00-12                         engineering blueprint

## Technology versions

| Item | Version |
|---|---|
| Kotlin | 2.0.20 |
| KSP | 2.0.20-1.0.25 |
| Android SDK (compile/target) | 37 |
| Android SDK (min) | 29 |
| Android Gradle Plugin | 8.7.3 |
| Jetpack Compose BOM | 2024.12.01 |
| Hilt | 2.53.1 (via KSP) |
| Room | 2.6.1 |
| Spring Boot | 3.4.1 |
| PostgreSQL | 16 |
| pgvector | 0.1.6 |
| Flyway | 10.20.1 |
| Gradle (backend) | 9.0.0 |
| Gradle (Android) | 8.14 |
| Target JDK | 17 |

## Build verification results

### Backend

- **Compile: PASS.** `gradle :server:app:assemble` builds the bootJar on Temurin JDK 17.
- **Unit tests: PASS.** `:server:api:test` and `:server:app:test` run. The `:server:app`
  DB test skips cleanly when Docker is absent. `tools/run-tests.ps1 -Suite backend` exits 0.

### Android

- **Unit tests: PASS on JDK 17.** `gradlew :app:testDebugUnitTest` is green: 5 tests,
  0 failures. Hilt and Room both run through KSP (Hilt was migrated from kapt to KSP
  because kapt does not support Kotlin 2.0+). The host's SDK platform folder
  `android-37.0` was normalized to `android-37` (folder copy plus patched
  `package.xml`) so AGP can resolve it. The AAR metadata check task is excluded from
  test runs via `-x checkDebugAarMetadata -x checkReleaseAarMetadata`.
- **Design system tests: PASS on JDK 17.** `gradlew :core:ui:testDebugUnitTest`
  runs 16 tests with 0 failures: token consistency, light and dark contrast, and
  Robolectric Compose tests for selection, click, dialog, search, text field,
  navigation, and theme switching. Compose tests use `createComposeRule` with
  `AndroidJUnit4` and `robolectric.properties` pinned to SDK 34.
- **Debug build: PASS on JDK 17.** `gradlew :app:assembleDebug` succeeds with
  `-x checkDebugAarMetadata -x checkReleaseAarMetadata` because of the host SDK
  folder naming issue above.
- **Visual verification: NOT RUN.** No emulator or connected device is available in
  this environment, so the showcase was compiled and previewed but the app was not
  launched. Light and dark appearance is enforced by tests and Compose previews,
  not by a screenshot pass.

### Known host limitations

1. **JDK 17/21 required.** The system default JDK is Java 25, which AGP 8.7.3 and Kotlin
   2.0.20 reject. A full Temurin 17 install now exists at
   `C:\Program Files\Eclipse Adoptium\jdk-17.0.21.9-hotspot` and is used by
   `tools/run-tests.ps1`.
2. **Android SDK platform naming.** The installed platform folder was `android-37.0`;
   AGP expects `android-37`. A copy of the folder was created and its `package.xml`
   patched so both names resolve. A clean SDK Manager install of the platform would
   normalize this permanently.
3. **FTS5 search deferred.** The hand-managed FTS5 DAO was removed from the Room
   database because it broke Room KSP validation. Full-text search returns in
   milestone 2 with a proper `@Fts5` entity.
4. **No Docker installed.** The Testcontainers-based Postgres integration test skips
   cleanly; the compose file in `infrastructure/` is valid but not executed here.
5. The `tools/` directory (portable JDK 17, Gradle 9.0.0, and `run-tests.ps1`) is
   local-only and is not committed.
6. **Unsupported compile SDK warning suppressed.** AGP 8.7.3 only understands SDK
   levels below 37. `android.suppressUnsupportedCompileSdk=37` keeps the warning out
   of builds while the host SDK platform is normalized. Remove it after upgrading AGP.

## Next milestone

**M3** Room schema and FTS5 persistence (client shell) per `docs/11-milestones.md`.
