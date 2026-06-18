# Repository Guidelines

## Project Structure & Module Organization

HuskClaims is a multi-module Gradle Java project. Shared domain logic, commands, config, storage, and tests live in `common/src/main/java` and `common/src/test/java`. Platform adapters are split into `bukkit/`, `paper/`, and `fabric/`; each uses the normal `src/main/java` and `src/main/resources` layout. Fabric version targets are discovered from directories such as `fabric/1.21.7/`, with shared Fabric code under `fabric/src/main/`. Build outputs are generated under module `build/` directories and distributable jars are copied to `target/`. Documentation and public assets live in `docs/` and `images/`.

## Build, Test, and Development Commands

Use the Gradle wrapper from the repository root:

- `./gradlew.bat build` builds all modules, runs tests, formats license headers, and produces jars in `target/`.
- `./gradlew.bat test` runs the JUnit 5 test suite used by pull request CI.
- `./gradlew.bat licenseFormat` applies the `HEADER` file to Java sources.
- `./gradlew.bat :paper:runServer` starts a local Paper test server configured in `paper/build.gradle`.
- `./gradlew.bat clean` removes generated build output, including `target/`.

CI uses Temurin JDK 21. Non-Fabric subprojects compile with Java 17 bytecode; Fabric modules compile with Java 21.

## Coding Style & Naming Conventions

Keep Java source in package `net.william278.huskclaims`. Follow the existing four-space indentation, brace style, and clear platform prefixes such as `BukkitClaim...`, `Paper...`, and `Fabric...`. Shared code should stay in `common`; only use platform modules for API-specific listeners, events, hooks, and adapters. Resource templates may use Gradle replacement tokens like `${version}`.

## Testing Guidelines

Tests use JUnit Jupiter. Place shared unit tests under `common/src/test/java`, naming classes `*Tests` as in `LocalesTests` and `PlanHookTests`. Add or update tests for behavior changes in commands, config parsing, serialization, storage, or hooks. Run `./gradlew.bat test` before opening a pull request; run `./gradlew.bat build` when touching Gradle files, resource processing, shading, or platform modules.

## Commit & Pull Request Guidelines

Recent history uses short imperative subjects, commonly `feat: ...` or `fix: ...`, with optional issue links such as `(#485)`. Keep commits focused on one behavior change. Pull requests should describe the user-visible change, affected modules, test commands run, and linked issues. Include screenshots or server logs when changing messages, commands, or in-game behavior.

