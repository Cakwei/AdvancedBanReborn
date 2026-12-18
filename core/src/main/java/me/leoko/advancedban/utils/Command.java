package me.leoko.advancedban.utils;

import me.leoko.advancedban.MethodInterface;
import me.leoko.advancedban.Universal;
import me.leoko.advancedban.manager.DatabaseManager;
import me.leoko.advancedban.manager.MessageManager;
import me.leoko.advancedban.manager.PunishmentManager;
import me.leoko.advancedban.manager.UUIDManager;
import me.leoko.advancedban.utils.commands.ListProcessor;
import me.leoko.advancedban.utils.commands.PunishmentProcessor;
import me.leoko.advancedban.utils.commands.RevokeByIdProcessor;
import me.leoko.advancedban.utils.commands.RevokeProcessor;
import me.leoko.advancedban.utils.tabcompletion.BasicTabCompleter;
import me.leoko.advancedban.utils.tabcompletion.CleanTabCompleter;
import me.leoko.advancedban.utils.tabcompletion.PunishmentTabCompleter;
import me.leoko.advancedban.utils.tabcompletion.TabCompleter;
import org.apache.commons.lang3.ArrayUtils;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

import static me.leoko.advancedban.utils.CommandUtils.*;
import static me.leoko.advancedban.utils.tabcompletion.MutableTabCompleter.list;

public enum Command {
    BAN(
            PunishmentType.BAN.getPerms(),
            ".+",
            new PunishmentTabCompleter(false),
            new PunishmentProcessor(PunishmentType.BAN),
            PunishmentType.BAN.getConfSection("Usage"),
            "ban"),

    TEMP_BAN(
            PunishmentType.TEMP_BAN.getPerms(),
            "(-s )?\\S+ ?([1-9][0-9]*([wdhms]|mo)|#.+)( .*)?",
            new PunishmentTabCompleter(true),
            new PunishmentProcessor(PunishmentType.TEMP_BAN),
            PunishmentType.TEMP_BAN.getConfSection("Usage"),
            "tempban"),

    IP_BAN(
            PunishmentType.IP_BAN.getPerms(),
            ".+",
            new PunishmentTabCompleter(false),
            new PunishmentProcessor(PunishmentType.IP_BAN),
            PunishmentType.IP_BAN.getConfSection("Usage"),
            "ipban", "banip", "ban-ip"),

    TEMP_IP_BAN(
            PunishmentType.TEMP_IP_BAN.getPerms(),
            "(-s )?\\S+ ?([1-9][0-9]*([wdhms]|mo)|#.+)( .*)?",
            new PunishmentTabCompleter(true),
            new PunishmentProcessor(PunishmentType.TEMP_IP_BAN),
            PunishmentType.TEMP_IP_BAN.getConfSection("Usage"),
            "tempipban"),

    MUTE(
            PunishmentType.MUTE.getPerms(),
            ".+",
            new PunishmentTabCompleter(false),
            new PunishmentProcessor(PunishmentType.MUTE),
            PunishmentType.MUTE.getConfSection("Usage"),
            "mute"),

    TEMP_MUTE(
            PunishmentType.TEMP_MUTE.getPerms(),
            "(-s )?\\S+ ?([1-9][0-9]*([wdhms]|mo)|#.+)( .*)?",
            new PunishmentTabCompleter(true),
            new PunishmentProcessor(PunishmentType.TEMP_MUTE),
            PunishmentType.TEMP_MUTE.getConfSection("Usage"),
            "tempmute"),

    WARN(
            PunishmentType.WARNING.getPerms(),
            ".+",
            new PunishmentTabCompleter(false),
            new PunishmentProcessor(PunishmentType.WARNING),
            PunishmentType.WARNING.getConfSection("Usage"),
            "warn"),

    TEMP_WARN(
            PunishmentType.TEMP_WARNING.getPerms(),
            "(-s )?\\S+ ?([1-9][0-9]*([wdhms]|mo)|#.+)( .*)?",
            new PunishmentTabCompleter(true),
            new PunishmentProcessor(PunishmentType.TEMP_WARNING),
            PunishmentType.TEMP_WARNING.getConfSection("Usage"),
            "tempwarn"),

    NOTE(
            PunishmentType.NOTE.getPerms(),
            ".+",
            new PunishmentTabCompleter(false),
            new PunishmentProcessor(PunishmentType.NOTE),
            PunishmentType.NOTE.getConfSection("Usage"),
            "note"),

    KICK(
            PunishmentType.KICK.getPerms(),
            ".+",
            new PunishmentTabCompleter(false),
            input -> {
                if (!Universal.get().getMethods().isOnline(input.getPrimaryData())) {
                    MessageManager.sendMessage(input.getSender(), "Kick.NotOnline", true,
                            "NAME", input.getPrimary());
                    return;
                }

                new PunishmentProcessor(PunishmentType.KICK).accept(input);
            },
            PunishmentType.KICK.getConfSection("Usage"),
            "kick"),

    UN_BAN("ab." + PunishmentType.BAN.getName() + ".undo",
            "\\S+",
            new BasicTabCompleter("[Name/IP]"),
            new RevokeProcessor(PunishmentType.BAN),
            "Un" + PunishmentType.BAN.getConfSection("Usage"),
            "unban"),

    UN_MUTE("ab." + PunishmentType.MUTE.getName() + ".undo",
            "\\S+",
            new BasicTabCompleter(CleanTabCompleter.PLAYER_PLACEHOLDER, "[Name]"),
            new RevokeProcessor(PunishmentType.MUTE),
            "Un" + PunishmentType.MUTE.getConfSection("Usage"),
            "unmute"),

    UN_WARN("ab." + PunishmentType.WARNING.getName() + ".undo",
            "[0-9]+|(?i:clear \\S+)",
            new CleanTabCompleter((user, args) -> {
                if(args.length == 1) {
                    return list("[ID]", "clear");
                }else if(args.length == 2 && args[0].equalsIgnoreCase("clear")){
                    return list(CleanTabCompleter.PLAYER_PLACEHOLDER, "[Name]");
                } else {
                    return list();
                }
            }),
            input -> {
                final String confSection = PunishmentType.WARNING.getName();
                if (input.getPrimaryData().equals("clear")) {
                    input.next();
                    String name = input.getPrimary();
                    String uuid = processName(input);
                    if (uuid == null)
                        return;

                    List<Punishment> punishments = PunishmentManager.get().getWarns(uuid);
                    if (punishments.isEmpty()) {
                        MessageManager.sendMessage(input.getSender(), "Un" + confSection + ".Clear.Empty",
                                true, "NAME", name);
                        return;
                    }

                    String operator = Universal.get().getMethods().getName(input.getSender());
                    for (Punishment punishment : punishments) {
                        punishment.delete(operator, true, true);
                    }
                    MessageManager.sendMessage(input.getSender(), "Un" + confSection + ".Clear.Done",
                            true, "COUNT", String.valueOf(punishments.size()));
                } else {
                    new RevokeByIdProcessor("Un" + confSection, PunishmentManager.get()::getWarn).accept(input);
                }
            },
            "Un" + PunishmentType.WARNING.getConfSection("Usage"),
            "unwarn"),
    UN_NOTE("ab." + PunishmentType.NOTE.getName() + ".undo",
            "[0-9]+|(?i:clear \\S+)",
            new CleanTabCompleter((user, args) -> {
                if(args.length == 1) {
                    return list("[ID]", "clear");
                }else if(args.length == 2 && args[0].equalsIgnoreCase("clear")){
                    return list(CleanTabCompleter.PLAYER_PLACEHOLDER, "[Name]");
                } else {
                    return list();
                }
            }),
            input -> {
                final String confSection = PunishmentType.NOTE.getName();
                if (input.getPrimaryData().equals("clear")) {
                    input.next();
                    String name = input.getPrimary();
                    String uuid = processName(input);
                    if (uuid == null)
                        return;

                    List<Punishment> punishments = PunishmentManager.get().getNotes(uuid);
                    if (punishments.isEmpty()) {
                        MessageManager.sendMessage(input.getSender(), "Un" + confSection + ".Clear.Empty",
                                true, "NAME", name);
                        return;
                    }

                    String operator = Universal.get().getMethods().getName(input.getSender());
                    for (Punishment punishment : punishments) {
                        punishment.delete(operator, true, true);
                    }
                    MessageManager.sendMessage(input.getSender(), "Un" + confSection + ".Clear.Done",
                            true, "COUNT", String.valueOf(punishments.size()));
                } else {
                    new RevokeByIdProcessor("Un" + confSection, PunishmentManager.get()::getNote).accept(input);
                }
            },
            "Un" + PunishmentType.NOTE.getConfSection("Usage"),
            "unnote"),

    UN_PUNISH("ab.all.undo",
            "([0-9]+|[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})",
            new BasicTabCompleter("<ID/Ban-UUID>"),
            new RevokeByIdProcessor("UnPunish", PunishmentManager.get()::getPunishment),
            "UnPunish.Usage",
            "unpunish"),

    LOOKUP("ab.lookup",
            "([0-9]+|[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})",
            new BasicTabCompleter("<Ban-UUID|ID>"),
            input -> {
                MethodInterface mi = Universal.get().getMethods();
                String arg = input.getPrimary();
                Punishment p = arg.matches("[0-9]+")
                        ? PunishmentManager.get().getPunishment(Integer.parseInt(arg))
                        : PunishmentManager.get().getPunishmentByBanUuid(arg, true);
                if (p == null) {
                    mi.sendMessage(input.getSender(), MessageManager.getMessage("General.Prefix") + " &cNo punishment found for &e" + arg);
                    return;
                }
                mi.sendMessage(input.getSender(), "&8&l&m-=====&r &c&lPunishment Lookup &8&l&m=====-&r");
                mi.sendMessage(input.getSender(), "  &cID &8• &7#" + p.getId() + " &8(&7" + p.getType().getName() + "&8)");
                mi.sendMessage(input.getSender(), "  &cTarget &8• &7" + p.getName());
                mi.sendMessage(input.getSender(), "  &cOperator &8• &7" + p.getOperator());
                mi.sendMessage(input.getSender(), "  &cReason &8• &7" + p.getReason());
                mi.sendMessage(input.getSender(), "  &cDuration &8• &7" + p.getDuration(false));
                mi.sendMessage(input.getSender(), "  &cDate &8• &7" + p.getDate(p.getStart()));
                mi.sendMessage(input.getSender(), "  &cBan UUID &8• <click:copy_to_clipboard:'" + p.getBanUuid() + "'><hover:show_text:'<gray>Click to copy'><aqua>" + p.getBanUuid() + "</aqua></hover></click>");
                if (PunishmentManager.get().getPunishment(p.getId()) != null) {
                    mi.sendMessage(input.getSender(), "  <click:run_command:'/unpunish " + p.getId() + "'><hover:show_text:'<red>Click to revoke'><red>[Revoke Punishment]</red></hover></click>");
                }
            },
            "Lookup.Usage",
            "lookup"),

    PUNISH("ab.punish.gui",
            "\\S+",
            new CleanTabCompleter((user, args) -> args.length == 1 ? list(CleanTabCompleter.PLAYER_PLACEHOLDER, "[Name]") : list()),
            input -> Universal.get().getMethods().openPunishGUI(input.getSender(), input.getPrimary()),
            "Punish.Usage",
            "punish"),

    CHANGE_REASON("ab.changeReason",
            "([0-9]+|(?i)(ban|mute) \\S+) .+",
            new CleanTabCompleter((user, args) -> {
                if(args.length <= 1) {
                    return list("<ID>", "ban", "mute");
                }else {
                    boolean playerTarget = args[0].equalsIgnoreCase("ban") || args[0].equalsIgnoreCase("mute");
                    if(args.length == 2 && playerTarget){
                        return list(CleanTabCompleter.PLAYER_PLACEHOLDER, "[Name]");
                    } else if((playerTarget && args.length == 3) || args.length == 2){
                        return list("new reason...");
                    } else {
                        return list();
                    }
                }
            }),
            input -> {
                Punishment punishment;

                if (input.getPrimaryData().matches("[0-9]*")) {
                    int id = Integer.parseInt(input.getPrimaryData());
                    input.next();

                    punishment = PunishmentManager.get().getPunishment(id);
                } else {
                    PunishmentType type = PunishmentType.valueOf(input.getPrimary().toUpperCase());
                    input.next();

                    String target = input.getPrimary();
                    if (!target.matches("^(?:[0-9]{1,3}\\.){3}[0-9]{1,3}$")) {
                        target = processName(input);
                        if (target == null)
                            return;
                    } else {
                        input.next();
                    }

                    punishment = getPunishment(target, type);
                }

                String reason = processReason(input);
                if (reason == null)
                    return;

                if (punishment != null) {
                    punishment.updateReason(reason);
                    MessageManager.sendMessage(input.getSender(), "ChangeReason.Done",
                            true, "ID", String.valueOf(punishment.getId()));
                } else {
                    MessageManager.sendMessage(input.getSender(), "ChangeReason.NotFound", true);
                }
            },
            "ChangeReason.Usage",
            "change-reason"),

    BAN_LIST("ab.banlist",
            "([1-9][0-9]*)?",
            new BasicTabCompleter("<Page>"),
            new ListProcessor(
                    target -> PunishmentManager.get().getPunishments(SQLQuery.SELECT_ALL_PUNISHMENTS_LIMIT, 150),
                    "Banlist", false, false),
            "Banlist.Usage",
            "banlist"),

    HISTORY("ab.history",
            "\\S+( [1-9][0-9]*)?",
            new CleanTabCompleter((user, args) -> {
                if(args.length == 1)
                    return list(CleanTabCompleter.PLAYER_PLACEHOLDER, "[Name]");
                else if(args.length == 2)
                    return list("<Page>");
                else
                    return list();
            }),
            new ListProcessor(
                    target -> PunishmentManager.get().getPunishments(target, null, false),
                    "History", true, true),
            "History.Usage",
            "history"),

    WARNS(null,
            "\\S+( [1-9][0-9]*)?|\\S+|",
            new CleanTabCompleter((user, args) -> {
                if(args.length == 1)
                    if(Universal.get().getMethods().hasPerms(user, "ab.notes.other"))
                        return list(CleanTabCompleter.PLAYER_PLACEHOLDER, "<Name>", "<Page>");
                    else
                        return list("<Page>");
                else if(args.length == 2 && !args[0].matches("\\d+"))
                    return list("<Page>");
                else
                    return list();
            }),
            input -> {
                if (input.hasNext() && !input.getPrimary().matches("[1-9][0-9]*")) {
                    if (!Universal.get().hasPerms(input.getSender(), "ab.warns.other")) {
                        MessageManager.sendMessage(input.getSender(), "General.NoPerms", true);
                        return;
                    }

                    new ListProcessor(
                            target -> PunishmentManager.get().getPunishments(target, PunishmentType.WARNING, true),
                            "Warns", false, true).accept(input);
                } else {
                    if (!Universal.get().hasPerms(input.getSender(), "ab.warns.own")) {
                        MessageManager.sendMessage(input.getSender(), "General.NoPerms", true);
                        return;
                    }

                    String name = Universal.get().getMethods().getName(input.getSender());
                    String identifier = processName(new Command.CommandInput(input.getSender(), new String[]{name}));
                    new ListProcessor(
                            target -> PunishmentManager.get().getPunishments(identifier, PunishmentType.WARNING, true),
                            "WarnsOwn", false, false).accept(input);
                }
            },
            "Warns.Usage",
            "warns"),
    NOTES(null,
            "\\S+( [1-9][0-9]*)?|\\S+|",
            new CleanTabCompleter((user, args) -> {
                if(args.length == 1)
                    if(Universal.get().getMethods().hasPerms(user, "ab.notes.other"))
                        return list(CleanTabCompleter.PLAYER_PLACEHOLDER, "<Name>", "<Page>");
                    else
                        return list("<Page>");
                else if(args.length == 2 && !args[0].matches("\\d+"))
                    return list("<Page>");
                else
                    return list();
            }),
            input -> {
                if (input.hasNext() && !input.getPrimary().matches("[1-9][0-9]*")) {
                    if (!Universal.get().hasPerms(input.getSender(), "ab.notes.other")) {
                        MessageManager.sendMessage(input.getSender(), "General.NoPerms", true);
                        return;
                    }

                    new ListProcessor(
                            target -> PunishmentManager.get().getPunishments(target, PunishmentType.NOTE, true),
                            "Notes", false, true).accept(input);
                } else {
                    if (!Universal.get().hasPerms(input.getSender(), "ab.notes.own")) {
                        MessageManager.sendMessage(input.getSender(), "General.NoPerms", true);
                        return;
                    }

                    String name = Universal.get().getMethods().getName(input.getSender());
                    String identifier = processName(new Command.CommandInput(input.getSender(), new String[]{name}));
                    new ListProcessor(
                            target -> PunishmentManager.get().getPunishments(identifier, PunishmentType.NOTE, true),
                            "NotesOwn", false, false).accept(input);
                }
            },
            "Notes.Usage",
            "notes"),

    CHECK("ab.check",
            "\\S+",
            new BasicTabCompleter(CleanTabCompleter.PLAYER_PLACEHOLDER, "[Name]"),
            input -> {
                String name = input.getPrimary();

                String uuid = processName(input);
                if (uuid == null)
                    return;

                String ip = Universal.get().getIps().getOrDefault(name.toLowerCase(), "none cashed");
                String loc = Universal.get().getMethods().getFromUrlJson("http://ip-api.com/json/" + ip, "country");
                Punishment mute = PunishmentManager.get().getMute(uuid);
                Punishment ban = PunishmentManager.get().getBan(uuid);

                String cached = MessageManager.getMessage("Check.Cached", false);
                String notCached = MessageManager.getMessage("Check.NotCached", false);

                boolean nameCached = PunishmentManager.get().isCached(name.toLowerCase());
                boolean ipCached = PunishmentManager.get().isCached(ip);
                boolean uuidCached = PunishmentManager.get().isCached(uuid);

                Object sender = input.getSender();
                MessageManager.sendMessage(sender, "Check.Header", true, "NAME", name, "CACHED", nameCached ? cached : notCached);
                MessageManager.sendMessage(sender, "Check.UUID", false, "UUID", uuid, "CACHED", uuidCached ? cached : notCached);
                if (Universal.get().hasPerms(sender, "ab.check.ip")) {
                    MessageManager.sendMessage(sender, "Check.IP", false, "IP", ip, "CACHED", ipCached ? cached : notCached);
                }
                MessageManager.sendMessage(sender, "Check.Geo", false, "LOCATION", loc == null ? "failed!" : loc);
                MessageManager.sendMessage(sender, "Check.Mute", false, "DURATION", mute == null ? "§anone" : mute.getType().isTemp() ? "§e" + mute.getDuration(false) : "§cperma");
                if (mute != null) {
                    MessageManager.sendMessage(sender, "Check.MuteReason", false, "REASON", mute.getReason());
                }
                MessageManager.sendMessage(sender, "Check.Ban", false, "DURATION", ban == null ? "§anone" : ban.getType().isTemp() ? "§e" + ban.getDuration(false) : "§cperma");
                if (ban != null) {
                    MessageManager.sendMessage(sender, "Check.BanReason", false, "REASON", ban.getReason());
                }
                MessageManager.sendMessage(sender, "Check.Warn", false, "COUNT", PunishmentManager.get().getCurrentWarns(uuid) + "");

                MessageManager.sendMessage(sender, "Check.Note", false, "COUNT", PunishmentManager.get().getCurrentNotes(uuid) + "");
            },
            "Check.Usage",
            "check"),

    SYSTEM_PREFERENCES("ab.systemprefs",
            ".*",
            null,
            input -> {
                MethodInterface mi = Universal.get().getMethods();
                Calendar calendar = new GregorianCalendar();
                Object sender = input.getSender();
                mi.sendMessage(sender, "§c§lCakweiBan v2 §cSystemPrefs");
                mi.sendMessage(sender, "§cServer-Time §8» §7" + calendar.get(Calendar.HOUR_OF_DAY) + ":" + calendar.get(Calendar.MINUTE));
                mi.sendMessage(sender, "§cYour UUID (Intern) §8» §7" + mi.getInternUUID(sender));
                if (input.hasNext()) {
                    String target = input.getPrimaryData();
                    mi.sendMessage(sender, "§c" + target + "'s UUID (Intern) §8» §7" + mi.getInternUUID(target));
                    mi.sendMessage(sender, "§c" + target + "'s UUID (Fetched) §8» §7" + UUIDManager.get().getUUID(target));
                }
            },
            null,
            "systemprefs"),

    ADVANCED_BAN(null,
            ".*",
            new BasicTabCompleter("help", "reload"),
            input -> {
                MethodInterface mi = Universal.get().getMethods();
                Object sender = input.getSender();
                if (input.hasNext()) {
                    if (input.getPrimaryData().equals("reload")) {
                        if (Universal.get().hasPerms(sender, "ab.reload")) {
                            mi.loadFiles();
                            mi.sendMessage(sender, "§a§lCakweiBan §8§l» §7Reloaded!");
                        } else {
                            MessageManager.sendMessage(sender, "General.NoPerms", true);
                        }
                        return;
                    } else if (input.getPrimaryData().equals("help")) {
                        if (Universal.get().hasPerms(sender, "ab.help")) {
                            mi.sendMessage(sender, "§8");
                            mi.sendMessage(sender, "§c§lCakweiBan §7Command-Help");
                            mi.sendMessage(sender, "§8");
                            mi.sendMessage(sender, "§c/ban [Name] [Reason/@Layout]");
                            mi.sendMessage(sender, "§8» §7Ban a user permanently");
                            mi.sendMessage(sender, "§c/banip [Name/IP] [Reason/@Layout]");
                            mi.sendMessage(sender, "§8» §7Ban a user by IP");
                            mi.sendMessage(sender, "§c/tempban [Name] [Xmo/Xd/Xh/Xm/Xs/#TimeLayout] [Reason/@Layout]");
                            mi.sendMessage(sender, "§8» §7Ban a user temporary");
                            mi.sendMessage(sender, "§c/mute [Name] [Reason/@Layout]");
                            mi.sendMessage(sender, "§8» §7Mute a user permanently");
                            mi.sendMessage(sender, "§c/tempmute [Name] [Xmo/Xd/Xh/Xm/Xs/#TimeLayout] [Reason/@Layout]");
                            mi.sendMessage(sender, "§8» §7Mute a user temporary");
                            mi.sendMessage(sender, "§c/warn [Name] [Reason/@Layout]");
                            mi.sendMessage(sender, "§8» §7Warn a user permanently");
                            mi.sendMessage(sender, "§c/note [Name] [Note]");
                            mi.sendMessage(sender, "§8» §7Adds a note to a user");
                            mi.sendMessage(sender, "§c/tempwarn [Name] [Xmo/Xd/Xh/Xm/Xs/#TimeLayout] [Reason/@Layout]");
                            mi.sendMessage(sender, "§8» §7Warn a user temporary");
                            mi.sendMessage(sender, "§c/kick [Name] [Reason/@Layout]");
                            mi.sendMessage(sender, "§8» §7Kick a user");
                            mi.sendMessage(sender, "§c/unban [Name/IP]");
                            mi.sendMessage(sender, "§8» §7Unban a user");
                            mi.sendMessage(sender, "§c/unmute [Name]");
                            mi.sendMessage(sender, "§8» §7Unmute a user");
                            mi.sendMessage(sender, "§c/unwarn [ID] or /unwarn clear [Name]");
                            mi.sendMessage(sender, "§8» §7Deletes a warn");
                            mi.sendMessage(sender, "§c/unnote [ID] or /unnote clear [Name]");
                            mi.sendMessage(sender, "§8» §7Deletes a note");
                            mi.sendMessage(sender, "§c/change-reason [ID or ban/mute USER] [New reason]");
                            mi.sendMessage(sender, "§8» §7Changes the reason of a punishment");
                            mi.sendMessage(sender, "§c/unpunish [ID]");
                            mi.sendMessage(sender, "§8» §7Deletes a punishment by ID");
                            mi.sendMessage(sender, "§c/banlist <Page>");
                            mi.sendMessage(sender, "§8» §7See all punishments");
                            mi.sendMessage(sender, "§c/history [Name/IP] <Page>");
                            mi.sendMessage(sender, "§8» §7See a users history");
                            mi.sendMessage(sender, "§c/warns [Name] <Page>");
                            mi.sendMessage(sender, "§8» §7See your or a users warnings");
                            mi.sendMessage(sender, "§c/notes [Name] <Page>");
                            mi.sendMessage(sender, "§8» §7See your or a users notes");
                            mi.sendMessage(sender, "§c/check [Name]");
                            mi.sendMessage(sender, "§8» §7Get all information about a user");
                            mi.sendMessage(sender, "§c/CakweiBan <reload/help>");
                            mi.sendMessage(sender, "§8» §7Reloads the plugin or shows help page");
                            mi.sendMessage(sender, "§8");
                        } else {
                            MessageManager.sendMessage(sender, "General.NoPerms", true);
                        }
                        return;
                    }
                }


                mi.sendMessage(sender, "");
                mi.sendMessage(sender, "<dark_gray><st>          </st></dark_gray> <gradient:#ff5555:#ffaa00><bold>CakweiBan</bold></gradient> <gray>v" + mi.getVersion() + "</gray> <dark_gray><st>          </st></dark_gray>");
                mi.sendMessage(sender, "  <gray>Dev</gray> <dark_gray>»</dark_gray> <white>Cakwei</white> <dark_gray>(orig. Leoko)</dark_gray>");
                mi.sendMessage(sender, "  <gray>Status</gray> <dark_gray>»</dark_gray> <green>● Stable</green>");
                mi.sendMessage(sender, "  <gray>Storage</gray> <dark_gray>»</dark_gray> <aqua>" + (DatabaseManager.get().isUseMySQL() ? "MySQL (External)" : "HSQLDB (Local)") + "</aqua>");
                mi.sendMessage(sender, "  <gray>UUID Mode</gray> <dark_gray>»</dark_gray> <yellow>" + UUIDManager.get().getMode() + "</yellow>");
                mi.sendMessage(sender, "  <dark_gray>[</dark_gray><click:run_command:'/cakweiban help'><hover:show_text:'<gray>View command help'><aqua>Help</aqua></hover></click><dark_gray>] [</dark_gray><click:run_command:'/cakweiban reload'><hover:show_text:'<gray>Reload configuration'><green>Reload</green></hover></click><dark_gray>]</dark_gray>");
                mi.sendMessage(sender, "");
            },
            null,
            "cakweiban",
            "advancedban");

    private final String permission;
    private final Predicate<String[]> syntaxValidator;
    private final TabCompleter tabCompleter;
    private final Consumer<CommandInput> commandHandler;
    private final String usagePath;
    private final String[] names;

    Command(String permission, Predicate<String[]> syntaxValidator,
            TabCompleter tabCompleter, Consumer<CommandInput> commandHandler, String usagePath, String... names) {
        this.permission = permission;
        this.syntaxValidator = syntaxValidator;
        this.tabCompleter = tabCompleter;
        this.commandHandler = commandHandler;
        this.usagePath = usagePath;
        this.names = names;
    }

    Command(String permission, String regex, TabCompleter tabCompleter, Consumer<CommandInput> commandHandler,
            String usagePath, String... names) {
        this(permission, (args) -> String.join(" ", args).matches(regex), tabCompleter, commandHandler, usagePath, names);
    }

    public boolean validateArguments(String[] args) {
        return syntaxValidator.test(args);
    }

    public void execute(Object player, String[] args) {
        commandHandler.accept(new CommandInput(player, args));
    }



    public TabCompleter getTabCompleter() {
        return tabCompleter;
    }

    public static Command getByName(String name) {
        String lowerCase = name.toLowerCase();
        for (Command command : values()) {
            for (String s : command.names) {
                if (s.equals(lowerCase))
                    return command;
            }
        }
        return null;
    }

    public String getPermission() {
        return this.permission;
    }

    public Predicate<String[]> getSyntaxValidator() {
        return this.syntaxValidator;
    }

    public Consumer<CommandInput> getCommandHandler() {
        return this.commandHandler;
    }

    public String getUsagePath() {
        return this.usagePath;
    }

    public String[] getNames() {
        return this.names;
    }

    public static class CommandInput {
        private Object sender;
        private String[] args;

        CommandInput(Object sender, String[] args) {
            this.sender = sender;
            this.args = args;
        }

        public String getPrimary() {
            return args.length == 0 ? null : args[0];
        }

        String getPrimaryData() {
            return getPrimary().toLowerCase();
        }

        public void removeArgument(int index) {
            args = ArrayUtils.remove(args, index);
        }

        public void next() {
            args = ArrayUtils.remove(args, 0);
        }

        public boolean hasNext() {
            return args.length > 0;
        }

        public Object getSender() {
            return this.sender;
        }

        public String[] getArgs() {
            return this.args;
        }
    }
}
