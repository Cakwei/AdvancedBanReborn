# AdvancedBan Paper 26.* Update Design

## Intent
Update `AdvancedBan` (v2.3.0) so it builds cleanly on Java 25+ and runs natively on Paper `26.*` servers, removing unused non-Paper server targets (`bungee`) and modernizing Bukkit/legacy dependencies to Paper-native APIs.

## Goals & Non-Goals
- **Goals:**
  - Remove `bungee` and `bundle` modules; produce the shaded plugin jar directly from `bukkit`.
  - Upgrade the Maven build to Java 25 (`maven-compiler-plugin`, `maven-shade-plugin`, `maven-javadoc-plugin`, `maven-surefire-plugin`) and `io.papermc.paper:paper-api:[26.1.build,)`.
  - Fix broken/removed dependencies (`org.json.simple` -> Gson, update `bstats-bukkit`).
  - Adopt Paper-native runtime APIs: Adventure `Component`s (`LegacyComponentSerializer`, `PlainTextComponentSerializer`, `player.kick(Component)`, `Bukkit.broadcast(Component)`), Paper `AsyncChatEvent`, Paper `AsyncScheduler` / `GlobalRegionScheduler`, and `api-version: '26.1'` in `plugin.yml`.
  - Keep all existing `core` unit tests passing.
- **Non-Goals:**
  - Migrating `plugin.yml` to `paper-plugin.yml` or rewriting the 22 `PluginCommand`s to Paper's Lifecycle `BasicCommand` API.
  - Changing database schemas, punishment logic, or configuration file formats (`config.yml`, `Messages.yml`, `Layouts.yml`).
- **Anti-Goals:**
  - Breaking existing commands, permissions, Vault integration, or `core` punishment behavior.

## Constraints
- Paper `26.1+` requires Java 25+ at compile and runtime.
- Paper `26.1+` dropped the internal NMS remapper (no NMS is used in this repo).
- Build and tests must succeed with the local Maven (`3.10.0`) and OpenJDK (`27.0.1`) toolchain.

## Approaches
1. **Approach 1 — Paper-modernized `bukkit` + `core` with `plugin.yml` (`api-version: '26.1'`) (Selected):**
   Drops `bungee`/`bundle`, upgrades to Java 25 + `paper-api`, fixes legacy dependencies, and modernizes chat, messaging, kick, and scheduler calls to Paper-native APIs while preserving `plugin.yml` command registration. Chosen for minimal risk to the 22 existing commands while still achieving full Paper 26.* compatibility.
2. **Approach 2 — Full `paper-plugin.yml` + Paper Lifecycle `Commands` rewrite:**
   Replaces `plugin.yml` with `paper-plugin.yml` and rewrites all 22 commands to `LifecycleEvents.COMMANDS` / `BasicCommand`. Rejected because it requires rewriting all command registration and `Vault` dependency wiring without functional benefit for this update.

## Design Summary
- **Modules & Build (`pom.xml`, `bukkit/pom.xml`, `core/pom.xml`):**
  - Remove `bungee/` and `bundle/` modules and their references in root `pom.xml`.
  - Set `<maven.compiler.release>25</maven.compiler.release>` (or `<source>25</source><target>25</target>`), update `maven-compiler-plugin` (3.13.0+), `maven-shade-plugin` (3.6.0+ in `bukkit/pom.xml`), `maven-javadoc-plugin`, and `maven-surefire-plugin`.
  - Add PaperMC repository (`https://repo.papermc.io/repository/maven-public/`) and `io.papermc.paper:paper-api:[26.1.build,)` (`provided`).
  - Update `bstats-bukkit` to a modern 3.x version (e.g. `3.1.0`) and relocate `org.bstats`, `org.apache.commons`, `org.slf4j`, `com.zaxxer.hikari`, `org.hsqldb` in `bukkit`'s shade config.
- **Dependency & API Fixes:**
  - Replace `org.json.simple` in `BukkitMethods` (`getFromUrlJson`, `parseJSON`) with `com.google.gson` (`JsonParser`, `JsonObject`).
  - Remove or simplify Bungee-only branches in `core` (`MethodInterface#isBungee` / `Universal#isBungee` if safe, or keep `isBungee() -> false` without breaking `core` API/tests).
- **Paper-Native Modernization:**
  - `bukkit/src/main/resources/plugin.yml`: set `api-version: '26.1'`.
  - `ChatListener`: switch from `AsyncPlayerChatEvent` to `io.papermc.paper.event.player.AsyncChatEvent`.
  - `BukkitMethods` & `BukkitMain` & `ConnectionListener`: use Adventure `LegacyComponentSerializer.legacySection()` / `PlainTextComponentSerializer.plainText()` for `clearFormatting`, `kickPlayer`, `sendMessage`, `log`, and `Bukkit.broadcast(Component)`.
  - Schedulers: use Paper's `Bukkit.getAsyncScheduler()` and `Bukkit.getGlobalRegionScheduler()` (or entity scheduler where appropriate) in `BukkitMethods` and `ConnectionListener`.
