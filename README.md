# CakweiBan

Paper `26.*` punishment plugin (updated fork of [AdvancedBan](https://github.com/DevLeoko/AdvancedBan) by Leoko).

![Paper 26.1+](https://img.shields.io/badge/Paper-26.1%2B-blue.svg)
![Java 25+](https://img.shields.io/badge/Java-25%2B-orange.svg)
![license GPL-3.0](https://img.shields.io/badge/license-GPL--3.0-lightgrey.svg)

_Maintained by Cakwei · Originally coded by Leoko_

## Description
CakweiBan is an all-in-one punishment system for Paper `26.*` servers with warns, tempwarns, mutes, tempmutes, bans, tempbans, IP bans, kicks, and notes.

Features include:
- Player punishment history and `/check` lookup
- Configurable time and message layouts that automatically calculate and escalate punishment durations
- Full `Messages.yml` customization and detailed `config.yml` settings
- MySQL and local HSQLDB storage
- Paper-native `AsyncChatEvent`, Adventure `Component` messaging/kicks, and Paper `AsyncScheduler` / `GlobalRegionScheduler`

## Building & Installation
Requirements: **Java 25+** and **Maven 3.10+**.

```bash
mvn clean package
```

Copy the shaded plugin JAR from `bukkit/target/CakweiBan-Bukkit-2.3.0-RELEASE.jar` into your Paper server's `plugins/` folder.

## API
To use the CakweiBan API in your Paper plugin, declare `CakweiBan` as a dependency in your `plugin.yml` (`depend: [CakweiBan]` or `softdepend: [CakweiBan]`) and add the built JAR (`CakweiBan-Bukkit-2.3.0-RELEASE.jar` or `CakweiBan-Core-2.3.0-RELEASE.jar`) to your build path or local Maven repository (`mvn install`).
