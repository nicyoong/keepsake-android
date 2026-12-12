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
- **Prompt 04** Application shell and navigation: type safe Navigation Compose
