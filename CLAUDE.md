# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

**HuskClaims** — cross-server grief-prevention plugin/mod for Spigot/Paper and Fabric. Java, multi-module Gradle. Root package `net.william278.huskclaims`. License: Apache-2.0 (`HEADER` is auto-applied to `**/*.java`).

This fork (`HuskClaims-Ender`) tracks upstream `WiIIiam278/HuskClaims` with Endercraft-specific patches in PvP, item frames, hourly blocks, and command UX.

## Build / test

Use the Gradle wrapper. On Windows/PowerShell prefer `./gradlew.bat`.

- `./gradlew.bat` — default tasks are `licenseFormat build`; produces shaded jars in `target/`.
- `./gradlew.bat build` — full build + tests + license header formatting.
- `./gradlew.bat test` — JUnit 5 (Jupiter). Tests live only in `common/src/test/java`.
- `./gradlew.bat :common:test --tests LocalesTests` — single test class.
- `./gradlew.bat licenseFormat` — apply `HEADER` to Java sources (must pass before commit).
- `./gradlew.bat :paper:runServer` — launches a local Paper test server (configured in `paper/build.gradle`, MC 1.21.5; downloads LuckPerms automatically).
- `./gradlew.bat clean` — wipes module `build/` and `target/`.

JDK requirement: **JDK 21** to build. Non-Fabric modules compile to **Java 17 bytecode**; Fabric modules compile to **Java 21**. The version string includes the short commit hash and `-indev` when the working tree is dirty (see `versionMetadata()` in `build.gradle`).

## Module layout

| Module | Purpose |
|---|---|
| `common/` | Platform-agnostic core: claims, trust, commands, config, storage, hooks, networking. Has the only test source set. |
| `bukkit/` | Spigot adapter (depends on `:common`). Uses `adventure-platform-bukkit` and `morepaperlib`. |
| `paper/` | Paper adapter (depends on `:bukkit` + compileOnly `:common`). Owns `shadowJar` relocations and `runServer`. |
| `fabric/` | Multi-version Fabric adapter using `gg.essential.multi-version` + `dev.architectury.loom`. Versioned subdirs `1.21.1/`, `1.21.4/`, `1.21.5/`, `1.21.7/` are auto-included by `settings.gradle`; the preprocessor links 1.21.1/1.21.4/1.21.5 → 1.21.7 (see `fabric/root.gradle`). Shared Fabric code lives in `fabric/src/main/`. |

Built jars are copied to `target/` (root). The `paper` module is the one that produces the runnable plugin jar with all shaded/relocated dependencies.

## Architecture

The pivot is the `HuskClaims` interface (`common/src/main/java/net/william278/huskclaims/HuskClaims.java`). It is composed by extending **provider/handler mixin interfaces** — each subsystem ships a `*Provider` interface with default methods, and the platform main class (`BukkitHuskClaims`, `PaperHuskClaims`, `FabricHuskClaims`) implements them all. To add or change a subsystem, follow the existing pattern: add a `*Provider` interface in `common/`, mix it into `HuskClaims`, and platform classes inherit the behavior automatically.

Subsystem packages under `common/src/main/java/net/william278/huskclaims/`:

- `claim/` — `Claim`, `ClaimWorld`, `Region`, `ClaimManager`, `ClaimEditor`, `ClaimPruner`. Uses `cloplib` for operation flags.
- `trust/` — trust levels, user groups, trust tags (LuckPerms permission groups).
- `command/` — every user-facing command extends `Command`/`Node`; registered through `CommandProvider`.
- `config/` — YAML via `configlib-yaml`. `Settings`, `Locales`, `TrustLevels`, `Server`. Resource templates use Gradle `${...}` token replacement (see `processResources` in root `build.gradle`).
- `database/` — `Database` SPI with `SqLiteDatabase`, `MySqlDatabase` (covers MariaDB), `MongoDbDatabase`. SQL schemas + numbered migrations live in `common/src/main/resources/database/migrations/` (one file per `dialect`).
- `network/` — cross-server messaging. `Broker` SPI with `PluginMessageBroker` (Bungee/Velocity) and `RedisBroker` (Jedis).
- `hook/` — pluggable integrations: BlueMap/Dynmap/Pl3xMap, LuckPerms, HuskHomes, WorldGuard, Geyser, Plan, Economy, GriefPrevention `Importer`. All `compileOnly` — never add an `implementation` dependency on a third-party plugin/mod.
- `highlighter/`, `listener/`, `event/`, `moderation/`, `pet/`, `position/`, `user/`, `util/`, `api/` (public `HuskClaimsAPI`).

Platform adapters mirror this structure (`api/`, `command/`, `event/`, `hook/`, `listener/`, `pet/`, `user/`, `util/`) and add platform-only pieces — e.g. Fabric has `mixins/`, Paper has its own `highlighter/`, Bukkit has the shared listeners.

## Conventions (from AGENTS.md)

- Keep platform-agnostic logic in `common/`. Only put API-specific listeners/events/hooks/adapters in platform modules. Platform classes use prefixes `Bukkit*`, `Paper*`, `Fabric*`.
- 4-space indent, existing brace style, `net.william278.huskclaims` package root.
- Tests: JUnit Jupiter, `common/src/test/java`, suffix classes `*Tests` (e.g. `LocalesTests`, `PlanHookTests`). Add/update tests when changing commands, config parsing, serialization, storage, or hooks. Run `./gradlew.bat test` before any PR; run full `build` when touching Gradle files, resource processing, shading, or platform modules.
- Commit subjects: imperative, conventional prefixes (`feat:`, `fix:`), optional `(#NNN)` issue link. Keep one behavior change per commit.
- Lombok is on the classpath in `common/`, `bukkit/`, `paper/`, and Fabric modules — annotation processors are already wired.

---

# context-mode — MANDATORY routing rules

You have context-mode MCP tools available. These rules are NOT optional — they protect your context window from flooding. A single unrouted command can dump 56 KB into context and waste the entire session.

## BLOCKED commands — do NOT attempt these

### curl / wget — BLOCKED
Any Bash command containing `curl` or `wget` is intercepted and replaced with an error message. Do NOT retry.
Instead use:
- `ctx_fetch_and_index(url, source)` to fetch and index web pages
- `ctx_execute(language: "javascript", code: "const r = await fetch(...)")` to run HTTP calls in sandbox

### Inline HTTP — BLOCKED
Any Bash command containing `fetch('http`, `requests.get(`, `requests.post(`, `http.get(`, or `http.request(` is intercepted and replaced with an error message. Do NOT retry with Bash.
Instead use:
- `ctx_execute(language, code)` to run HTTP calls in sandbox — only stdout enters context

### WebFetch — BLOCKED
WebFetch calls are denied entirely. The URL is extracted and you are told to use `ctx_fetch_and_index` instead.
Instead use:
- `ctx_fetch_and_index(url, source)` then `ctx_search(queries)` to query the indexed content

## REDIRECTED tools — use sandbox equivalents

### Bash (>20 lines output)
Bash is ONLY for: `git`, `mkdir`, `rm`, `mv`, `cd`, `ls`, `npm install`, `pip install`, and other short-output commands.
For everything else, use:
- `ctx_batch_execute(commands, queries)` — run multiple commands + search in ONE call
- `ctx_execute(language: "shell", code: "...")` — run in sandbox, only stdout enters context

### Read (for analysis)
If you are reading a file to **Edit** it → Read is correct (Edit needs content in context).
If you are reading to **analyze, explore, or summarize** → use `ctx_execute_file(path, language, code)` instead. Only your printed summary enters context. The raw file content stays in the sandbox.

### Grep (large results)
Grep results can flood context. Use `ctx_execute(language: "shell", code: "grep ...")` to run searches in sandbox. Only your printed summary enters context.

## Tool selection hierarchy

1. **GATHER**: `ctx_batch_execute(commands, queries)` — Primary tool. Runs all commands, auto-indexes output, returns search results. ONE call replaces 30+ individual calls.
2. **FOLLOW-UP**: `ctx_search(queries: ["q1", "q2", ...])` — Query indexed content. Pass ALL questions as array in ONE call.
3. **PROCESSING**: `ctx_execute(language, code)` | `ctx_execute_file(path, language, code)` — Sandbox execution. Only stdout enters context.
4. **WEB**: `ctx_fetch_and_index(url, source)` then `ctx_search(queries)` — Fetch, chunk, index, query. Raw HTML never enters context.
5. **INDEX**: `ctx_index(content, source)` — Store content in FTS5 knowledge base for later search.

## Subagent routing

When spawning subagents (Agent/Task tool), the routing block is automatically injected into their prompt. Bash-type subagents are upgraded to general-purpose so they have access to MCP tools. You do NOT need to manually instruct subagents about context-mode.

## Output constraints

- Keep responses under 500 words.
- Write artifacts (code, configs, PRDs) to FILES — never return them as inline text. Return only: file path + 1-line description.
- When indexing content, use descriptive source labels so others can `ctx_search(source: "label")` later.

## ctx commands

| Command | Action |
|---------|--------|
| `ctx stats` | Call the `ctx_stats` MCP tool and display the full output verbatim |
| `ctx doctor` | Call the `ctx_doctor` MCP tool, run the returned shell command, display as checklist |
| `ctx upgrade` | Call the `ctx_upgrade` MCP tool, run the returned shell command, display as checklist |
