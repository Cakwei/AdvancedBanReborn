# AdvancedBan Paper 26.* Update Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Update AdvancedBan so it compiles on Java 25+ and runs natively on Paper `26.*` servers, removing Bungee/bundle modules and modernizing legacy Bukkit/JSON/scheduler APIs.

**Architecture:** Drop `bungee` and `bundle` modules so `core` and `bukkit` are the only modules, with `bukkit` shading `core` and runtime dependencies directly. Upgrade Maven plugins and dependencies to Java 25 and `io.papermc.paper:paper-api:[26.1.build,)`, replace `org.json.simple` with Gson, and migrate `bukkit` listeners and `BukkitMethods` to Paper's `AsyncChatEvent`, Adventure `Component`s, and Paper's `AsyncScheduler` / `GlobalRegionScheduler`.

**Tech Stack:** Java 25, Maven 3.10+, Paper API `26.1.build.+`, Adventure API, Gson, bStats `3.1.0`, JUnit 5.

**Spec:** `docs/superpowers/specs/2026-12-15-paper-26-update-design.md`

## Global Constraints

- Target Java 25 (`<release>25</release>`) in Maven compiler configuration.
- Target `io.papermc.paper:paper-api:[26.1.build,)` from `https://repo.papermc.io/repository/maven-public/`.
- Set `api-version: '26.1'` in `bukkit/src/main/resources/plugin.yml`.
- Preserve all 22 `PluginCommand` definitions, Vault soft-dependency, and `core` punishment/database behavior.
- Build and tests must pass using `/opt/homebrew/bin/mvn` with `JAVA_HOME=/opt/homebrew/opt/openjdk`.

## Review Focus

- `BukkitMethods.getFromUrlJson` / `parseJSON` with nested keys (`"a|b"`), missing keys, or malformed JSON must return `null` without throwing.
- `BukkitMethods.clearFormatting(null)` or empty string must not throw `NullPointerException`.
- `BukkitMethods.kickPlayer` called for an offline or `null` player must be a safe no-op; when online, it must kick on the global/main thread or entity scheduler safely.
- `BukkitMain.onEnable` kicking already-online banned players must use Adventure `Component`s without `NullPointerException` on `player.getAddress()`.
- `bukkit` shaded jar must relocate `org.bstats`, `org.apache.commons`, `org.slf4j`, `com.zaxxer.hikari`, and `org.hsqldb` so it does not conflict with Paper's bundled libraries.

---

### Task 1: Remove `bungee` & `bundle` and Upgrade Maven Build to Java 25 + Paper 26.1 API

**Files:**
- Delete: `bungee/` directory and `bundle/` directory
- Modify: `pom.xml`
- Modify: `core/pom.xml`
- Modify: `bukkit/pom.xml`
- Modify: `bukkit/src/main/resources/plugin.yml`

**Interfaces:**
- Produces: Compilable `core` and `bukkit` Maven modules targeting Java 25 and `io.papermc.paper:paper-api:[26.1.build,)`, with `maven-shade-plugin` configured in `bukkit/pom.xml` and `bstats-bukkit:3.1.0`.

- [ ] **Step 1: Remove `bungee/` and `bundle/` directories**

Remove `bungee` and `bundle` from the repository (`rm -rf bungee bundle`).

- [ ] **Step 2: Update root `pom.xml`**

In `pom.xml`:
- Keep only `<module>core</module>` and `<module>bukkit</module>` in `<modules>`.
- Remove `<defaultGoal>clean package install javadoc:javadoc</defaultGoal>` or keep `clean package` (so `mvn package` doesn't fail on strict Javadoc 25 lints unless needed; or update `maven-javadoc-plugin` to `3.11.2` with `<source>25</source>` and `<doclint>none</doclint>`).
- Update `maven-compiler-plugin` to `3.13.0` with `<release>25</release>`.
- Update `maven-surefire-plugin` to `3.5.2` and `junit5.version` to `5.11.4` (so JUnit 5 works cleanly on Java 25/27).

- [ ] **Step 3: Update `core/pom.xml`**

In `core/pom.xml`:
- Update `gson` to `2.11.0` (`provided` scope, matching Paper) and ensure `commons-io`, `commons-lang3`, `HikariCP`, `hsqldb`, `slf4j-jdk14` compile cleanly.

- [ ] **Step 4: Update `bukkit/pom.xml`**

In `bukkit/pom.xml`:
- Replace `spigot-repo` with `papermc` (`https://repo.papermc.io/repository/maven-public/`).
- Replace `org.spigotmc:spigot-api:1.12-R0.1-SNAPSHOT` with `io.papermc.paper:paper-api:[26.1.build,)` (`provided`).
- Update `org.bstats:bstats-bukkit` to `3.1.0`.
- Add `maven-shade-plugin` (`3.6.0`) to `bukkit/pom.xml` relocating `org.apache.commons`, `org.slf4j`, `com.zaxxer.hikari`, `org.hsqldb`, and `org.bstats` under `${project.groupId}.shaded.*`, with `ServicesResourceTransformer`.

- [ ] **Step 5: Update `bukkit/src/main/resources/plugin.yml`**

Set `api-version: '26.1'` in `bukkit/src/main/resources/plugin.yml`.

- [ ] **Step 6: Verify `core` tests compile and pass**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk /opt/homebrew/bin/mvn test -pl core`
Expected: `core` compiles on Java 25 and all existing JUnit tests pass.

---

### Task 2: Replace `org.json.simple` with Gson and Modernize `BukkitMethods` & `Command.java`

**Files:**
- Modify: `bukkit/src/main/java/me/leoko/advancedban/bukkit/BukkitMethods.java`
- Modify: `core/src/main/java/me/leoko/advancedban/utils/Command.java:514`
- Test: `core/src/test/java/me/leoko/advancedban/PunishmentTest.java` (and new unit tests if needed)

**Interfaces:**
- Consumes: Paper 26.1 API (`LegacyComponentSerializer`, `PlainTextComponentSerializer`, `Bukkit.getAsyncScheduler()`, `Bukkit.getGlobalRegionScheduler()`, `Metrics` from bStats 3.1.0), `com.google.gson.JsonParser` / `JsonObject`.
- Produces: Paper-native `BukkitMethods` with zero `org.json.simple` or `org.bukkit.ChatColor` imports.

- [ ] **Step 1: Replace `org.json.simple` in `BukkitMethods.java` with Gson**

Update `getFromUrlJson(String url, String key)`, `parseJSON(InputStreamReader json, String key)`, and `parseJSON(String json, String key)` to use `JsonParser.parseReader` / `JsonParser.parseString` and `JsonObject`, returning `null` safely on missing keys, non-objects, or parse/IO errors.

- [ ] **Step 2: Update bStats `Metrics` constructor in `BukkitMethods.setupMetrics()`**

In bStats `3.x`, `new Metrics(getPlugin(), pluginId)` requires the bStats plugin ID (`SimplePie` is `org.bstats.charts.SimplePie`). Check existing `bstats` usage or `BukkitMethods.java` and update `setupMetrics()` (use AdvancedBan's bStats ID or check if it was passed in `Metrics(getPlugin())` — note: bStats 1.5 took `(Plugin)` because ID was hardcoded or read; in bStats 3.1.0 `new Metrics(getPlugin(), 6389)` or similar, or check if `bstats-bukkit` 3.1.0 requires an int pluginId).

- [ ] **Step 3: Migrate `ChatColor`, `kickPlayer`, `sendMessage`, `log`, and schedulers in `BukkitMethods.java`**

- `clearFormatting(String text)`: handle `null` safely, use `PlainTextComponentSerializer.plainText().serialize(LegacyComponentSerializer.legacySection().deserialize(text))`.
- `sendMessage(Object player, String msg)`: convert `msg` via `LegacyComponentSerializer.legacySection().deserialize(msg)` and call `((CommandSender) player).sendMessage(...)`.
- `kickPlayer(String player, String reason)`: use `target.kick(LegacyComponentSerializer.legacySection().deserialize(reason))`.
- `log(String msg)`: convert `&` to `§` (or `legacyAmpersand()` / `legacySection()`) and send `Component` to `Bukkit.getConsoleSender()`.
- `scheduleAsyncRep`, `scheduleAsync`, `runAsync`, `runSync`: use `Bukkit.getAsyncScheduler()` (`runAtFixedRate`, `runDelayed`, `runNow` with `TimeUnit.MILLISECONDS` converting ticks `ticks * 50L`) and `Bukkit.getGlobalRegionScheduler().run(getPlugin(), task -> rn.run())`.

- [ ] **Step 4: Update server label in `Command.java`**

In `core/src/main/java/me/leoko/advancedban/utils/Command.java:514`, change `"Spigot/Bukkit"` to `"Paper"`.

---

### Task 3: Modernize `BukkitMain` and Listeners (`ChatListener`, `ConnectionListener`, `InternalListener`)

**Files:**
- Modify: `bukkit/src/main/java/me/leoko/advancedban/bukkit/BukkitMain.java`
- Modify: `bukkit/src/main/java/me/leoko/advancedban/bukkit/listener/ChatListener.java`
- Modify: `bukkit/src/main/java/me/leoko/advancedban/bukkit/listener/ConnectionListener.java`
- Modify: `bukkit/src/main/java/me/leoko/advancedban/bukkit/listener/InternalListener.java`

**Interfaces:**
- Consumes: Paper `AsyncChatEvent`, Adventure `LegacyComponentSerializer`, `Bukkit.getAsyncScheduler()`, `player.kick(Component)`.
- Produces: Warning-free Paper 26.1 listeners and plugin main class.

- [ ] **Step 1: Update `BukkitMain.java`**

In `BukkitMain.onEnable()`: replace `player.kickPlayer(apple.getKickMessage())` with `player.kick(apple.kickMessage())` (using Paper's Adventure `kickMessage()` on `AsyncPlayerPreLoginEvent`, or `LegacyComponentSerializer.legacySection().deserialize(apple.getKickMessage())`).

- [ ] **Step 2: Update `ChatListener.java`**

Switch `org.bukkit.event.player.AsyncPlayerChatEvent` to `io.papermc.paper.event.player.AsyncChatEvent`.

- [ ] **Step 3: Update `ConnectionListener.java`**

- Replace `event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_BANNED, result)` with `event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_BANNED, LegacyComponentSerializer.legacySection().deserialize(result))`.
- Replace `Bukkit.getScheduler().runTaskLaterAsynchronously` with `Bukkit.getAsyncScheduler().runDelayed(...)` and `Bukkit.broadcastMessage(...)` with `Bukkit.broadcast(LegacyComponentSerializer.legacySection().deserialize(...))`, and `event.getPlayer().sendMessage(...)` with `Component`.

- [ ] **Step 4: Check `InternalListener.java`**

Check if `Bukkit.getBanList(BanList.Type.NAME)` / `BanList.Type.IP` compiles cleanly on Paper 26.1 without errors or if `BanList` API needs `Instant` / `Date` adjustment.

---

### Task 4: Full Build, Shade & Test Verification

**Files:**
- Verify: `pom.xml`, `core/`, `bukkit/`

- [ ] **Step 1: Run full Maven clean package**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk /opt/homebrew/bin/mvn clean package`
Expected: `BUILD SUCCESS`, all `core` unit tests pass, and `bukkit/target/AdvancedBan-*.jar` is produced with shaded/relocated dependencies.

- [ ] **Step 2: Verify shaded jar contents and `plugin.yml`**

Inspect `jar tf bukkit/target/AdvancedBan-*.jar` to confirm `plugin.yml` has `api-version: '26.1'`, `me/leoko/advancedban/shaded/` relocations exist, and no `bungee` classes are present.
