# CakweiBan Features & 1.9–26.* Cross-Version Compatibility Design

## Intent
Make CakweiBan compatible with Minecraft **1.9–26.\*** (Spigot & Paper) while adding Ban UUID lookup, MiniMessage support, clickable moderation lists, a Moderation GUI, alt-account alerts, and updated GitHub Actions CI/CD.

## Goals & Non-Goals
- **Goals:**
  1. **Cross-Version (1.9–26.\*) Compatibility:** Target **Java 8** bytecode (`<release>8</release>`), compile against `spigot-api:1.13.2-R0.1-SNAPSHOT` (`api-version: '1.13'`), shade Kyori Adventure (`adventure-api`, `adventure-text-minimessage`, `adventure-text-serializer-legacy`, `adventure-text-serializer-plain`, `adventure-platform-bukkit`), use `AsyncPlayerChatEvent` + `BukkitScheduler` (with reflective Paper/Folia `AsyncScheduler` / `GlobalRegionScheduler` fallback when present).
  2. **Lookup by Ban UUID (`/lookup <ban-uuid>`):** Search active punishments and punishment history in `PunishmentManager` by `Punishment#getBanUuid()`, displaying target, type, operator, reason, duration/date, status, and Ban UUID. Also allow `/unpunish <id|ban-uuid>` to revoke by Ban UUID.
  3. **MiniMessage Support:** Parse messages containing MiniMessage tags (`<...>`) alongside legacy `&`/`§` color codes via a shared Adventure text helper in `BukkitMethods` (using `LegacyComponentSerializer` + `MiniMessage` fallback/conversion).
  4. **Clickable Moderation Lists:** Enhance `/banlist` and `/history` (in `ListProcessor`) with MiniMessage/Adventure click & hover actions (click to copy Ban UUID, click `[Revoke]` to run `/unpunish <id>`, and clickable `<< Prev` / `Next >>` page navigation).
  5. **Moderation GUI (`/punish <player>`):** A cross-version `Inventory` GUI (1.9–26.\* safe materials) allowing staff with `ab.punish.gui` (or punishment perms) to select punishment type/preset reason & duration (including `Layouts.yml` presets) and confirm/execute punishments.
  6. **Alt-Account Alerts:** On `ConnectionListener#onConnect` (`AsyncPlayerPreLoginEvent`), check `PunishmentManager` for active punishments sharing the joining player's IP (or previously recorded IP for that UUID/name) and notify online staff with `ab.notify.alts`.
  7. **CI/CD Update (`.github/workflows/test.yml`):** Update to `actions/checkout@v4`, `actions/setup-java@v4` (Java 25), run `mvn -B clean package`, and upload `bukkit/target/CakweiBan-Bukkit-*.jar` as a workflow artifact.
- **Non-Goals:**
  - 1.8.9 or BungeeCord support.
  - Database schema migrations (Ban UUID lookup scans/filters existing `Punishments` and `PunishmentHistory` tables).

## Constraints
- Java 8 bytecode (`<release>8</release>`) so the shaded JAR runs on Java 8 through Java 25+.
- All `adventure` and `kyori` packages shaded and relocated under `me.leoko.advancedban.shaded.net.kyori` in `bukkit/pom.xml` to avoid conflicts with Paper's bundled Adventure.
- No 1.13+-only `Material` enums used without cross-version safe resolution (or use `Material.matchMaterial` / 1.9-safe materials in the GUI).
- All existing `core` JUnit 5 tests plus new unit tests for Ban UUID lookup and clickable list formatting must pass.

## Architecture Summary
- **Build (`pom.xml`, `bukkit/pom.xml`, `.github/workflows/test.yml`):**
  - Root `pom.xml`: `<release>8</release>`, `maven-javadoc-plugin` `<source>8</source>`.
  - `bukkit/pom.xml`: `spigot-api:1.13.2-R0.1-SNAPSHOT`, `adventure-platform-bukkit:4.3.4`, `adventure-text-minimessage:4.17.0`, relocated under `me.leoko.advancedban.shaded.net.kyori`.
  - `plugin.yml`: `api-version: '1.13'`, add `lookup` and `punish` commands.
- **Core (`PunishmentManager`, `Command`, `ListProcessor`, `Messages.yml`):**
  - `PunishmentManager#getPunishmentByBanUuid(String banUuid)` searches loaded/DB punishments and history.
  - `Command.LOOKUP` (`/lookup <ban-uuid>`) and `Command.PUNISH` (`/punish <player>`) wired in `Command.java`.
  - `ListProcessor` emits MiniMessage `<click:...>` / `<hover:...>` tags when formatting entries/pagination (rendered cleanly on Bukkit via Adventure, and stripped/readable in console/tests).
- **Bukkit (`BukkitMethods`, `ConnectionListener`, `PunishGUI`):**
  - `BukkitMethods` initializes `BukkitAudiences`, parses MiniMessage + legacy `&`/`§` into Adventure `Component`s, and uses `BukkitScheduler` (or reflective Paper/Folia `AsyncScheduler` / `GlobalRegionScheduler` when available).
  - `PunishGUI` implements `Listener` for inventory clicks, opening a clean 27-slot moderation menu for `/punish <player>`.
  - `ConnectionListener` checks IP-linked active punishments and notifies `ab.notify.alts` staff.
