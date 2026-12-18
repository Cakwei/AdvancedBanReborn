# CakweiBan

Cross-version **Minecraft 1.9–26.\*** punishment plugin for Spigot & Paper (updated fork of [AdvancedBan](https://github.com/DevLeoko/AdvancedBan) by Leoko).

![Minecraft 1.9-26.*](https://img.shields.io/badge/Minecraft-1.9--26.*-blue.svg)
![Java 8+](https://img.shields.io/badge/Java-8%2B-orange.svg)
![license GPL-3.0](https://img.shields.io/badge/license-GPL--3.0-lightgrey.svg)

_Maintained by Cakwei · Originally coded by Leoko_

## Description
CakweiBan is an all-in-one punishment system for Spigot & Paper (`1.9` through `26.*`) with warns, tempwarns, mutes, tempmutes, bans, tempbans, IP bans, kicks, and notes.

### Features
- **Unique Ban UUID (`%BAN_UUID%`):** Hypixel-style Ban IDs stored in a dedicated `banUuid` SQL column (`Punishments` & `PunishmentHistory`, with automatic MySQL/HSQLDB migration) and displayed on ban screens
- **Ban UUID Lookup & Revoke:** `/lookup <ban-uuid|id>` (`ab.lookup`) and `/unpunish <id|ban-uuid>` (`ab.all.undo`)
- **MiniMessage & Legacy Formatting:** Supports Adventure MiniMessage (`<gradient>`, `<click>`, `<hover>`, etc.) alongside `&`/`§` color codes in `Messages.yml` and `Layouts.yml`
- **Clickable Moderation Lists:** `/banlist` and `/history` include clickable `[Copy Ban ID]`, `[Revoke]`, and `« Prev` / `Next »` pagination
- **Moderation GUI:** `/punish <player>` (`ab.punish.gui`) opens an inventory menu with preset warns, mutes, kicks, tempbans, permanent bans, and history lookup
- **Alt-Account Alerts:** Notifies online staff with `ab.notify.alts` when a joining player shares an IP with an active punishment
- **Storage & Layouts:** MySQL and local HSQLDB storage, player history, `/check`, and configurable `Layouts.yml` escalation

## Building & Installation
Requirements: **Maven 3.10+** and **JDK 8–25+** (targets Java 8 bytecode so the plugin runs on Java 8 through Java 25+ servers).

```bash
mvn clean package
```

Copy the shaded plugin JAR from `bukkit/target/CakweiBan-Bukkit-2.3.1-RELEASE.jar` into your server's `plugins/` folder.

## API
To use the CakweiBan API in your plugin, declare `CakweiBan` as a dependency in your `plugin.yml` (`depend: [CakweiBan]` or `softdepend: [CakweiBan]`) and add `CakweiBan-Bukkit-2.3.1-RELEASE.jar` (or `CakweiBan-Core-2.3.1-RELEASE.jar`) to your build path or local Maven repository (`mvn install`).
