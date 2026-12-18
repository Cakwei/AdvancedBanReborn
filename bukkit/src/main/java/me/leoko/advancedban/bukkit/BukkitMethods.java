package me.leoko.advancedban.bukkit;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import me.leoko.advancedban.MethodInterface;
import me.leoko.advancedban.Universal;
import me.leoko.advancedban.bukkit.event.PunishmentEvent;
import me.leoko.advancedban.bukkit.event.RevokePunishmentEvent;
import me.leoko.advancedban.bukkit.gui.PunishGUI;
import me.leoko.advancedban.bukkit.listener.CommandReceiver;
import me.leoko.advancedban.manager.DatabaseManager;
import me.leoko.advancedban.manager.PunishmentManager;
import me.leoko.advancedban.manager.UUIDManager;
import me.leoko.advancedban.utils.Permissionable;
import me.leoko.advancedban.utils.Punishment;
import me.leoko.advancedban.utils.tabcompletion.TabCompleter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bstats.bukkit.Metrics;
import org.bstats.charts.SimplePie;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Created by Leoko @ dev.skamps.eu on 23.07.2016.
 */
public class BukkitMethods implements MethodInterface {

    private final File messageFile = new File(getDataFolder(), "Messages.yml");
    private final File layoutFile = new File(getDataFolder(), "Layouts.yml");
    private final File mysqlFile = new File(getDataFolder(), "MySQL.yml");
    private YamlConfiguration config;
    private File configFile = new File(getDataFolder(), "config.yml");
    private YamlConfiguration messages;
    private YamlConfiguration layouts;
    private YamlConfiguration mysql;
    private BiFunction<OfflinePlayer, String, Boolean> permissionVault;

    public BukkitMethods() {
        // Vault support
        if (Bukkit.getServer().getPluginManager().getPlugin("Vault") != null) {
            RegisteredServiceProvider<net.milkbowl.vault.permission.Permission> rsp = Bukkit.getServer().getServicesManager().getRegistration(net.milkbowl.vault.permission.Permission.class);
            permissionVault = (player, perms) -> rsp.getProvider().playerHas(null, player, perms);
        }
    }

    @Override
    public void loadFiles() {
        if (!configFile.exists()) {
            getPlugin().saveResource("config.yml", true);
        }
        if (!messageFile.exists()) {
            getPlugin().saveResource("Messages.yml", true);
        }
        if (!layoutFile.exists()) {
            getPlugin().saveResource("Layouts.yml", true);
        }

        try {
            config = YamlConfiguration.loadConfiguration(new InputStreamReader(new FileInputStream(configFile), StandardCharsets.UTF_8));
            messages = YamlConfiguration.loadConfiguration(new InputStreamReader(new FileInputStream(messageFile), StandardCharsets.UTF_8));
            layouts = YamlConfiguration.loadConfiguration(new InputStreamReader(new FileInputStream(layoutFile), StandardCharsets.UTF_8));

            if (mysqlFile.exists()) {
                mysql = YamlConfiguration.loadConfiguration(new InputStreamReader(new FileInputStream(mysqlFile), StandardCharsets.UTF_8));
            } else {
                mysql = YamlConfiguration.loadConfiguration(new InputStreamReader(new FileInputStream(configFile), StandardCharsets.UTF_8));
            }
        } catch (FileNotFoundException exc) {
            // We just saved the files, so that should really not happen.
            Universal.get().debugException(exc);
        }
    }

    private String extractJsonString(JsonElement root, String... keys) {
        if (root == null || !root.isJsonObject()) {
            return null;
        }
        JsonObject json = root.getAsJsonObject();
        for (int i = 0; i < keys.length - 1; i++) {
            JsonElement child = json.get(keys[i]);
            if (child == null || !child.isJsonObject()) {
                return null;
            }
            json = child.getAsJsonObject();
        }
        JsonElement value = json.get(keys[keys.length - 1]);
        if (value == null || value.isJsonNull()) {
            return null;
        }
        return value.isJsonPrimitive() ? value.getAsString() : value.toString();
    }

    @Override
    public String getFromUrlJson(String url, String key) {
        try {
            HttpURLConnection request = (HttpURLConnection) URI.create(url).toURL().openConnection();
            request.connect();

            try (InputStreamReader reader = new InputStreamReader(request.getInputStream(), StandardCharsets.UTF_8)) {
                return extractJsonString(new JsonParser().parse(reader), key.split("\\|"));
            }
        } catch (Exception exc) {
            return null;
        }
    }

    @Override
    public String getVersion() {
        return getPlugin().getDescription().getVersion();
    }

    @Override
    public String[] getKeys(Object file, String path) {
        return ((YamlConfiguration) file).getConfigurationSection(path).getKeys(false).toArray(new String[0]);
    }

    @Override
    public YamlConfiguration getConfig() {
        return config;
    }

    @Override
    public YamlConfiguration getMessages() {
        return messages;
    }

    @Override
    public YamlConfiguration getLayouts() {
        return layouts;
    }

    @Override
    public void setupMetrics() {
        Metrics metrics = new Metrics(getPlugin(), 6389);
        metrics.addCustomChart(new SimplePie("MySQL", () -> DatabaseManager.get().isUseMySQL() ? "yes" : "no"));
    }

    @Override
    public boolean isBungee() {
        return false;
    }

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private static final Pattern LEGACY_CODE_PATTERN = Pattern.compile("[&§]([0-9a-fA-Fk-oK-OrR])");

    /**
     * Parses mixed legacy (&/§) and MiniMessage (<tag>) text into an Adventure Component.
     */
    public static Component parseComponent(String text) {
        if (text == null || text.isEmpty()) {
            return Component.empty();
        }
        int lt = text.indexOf('<');
        int gt = lt >= 0 ? text.indexOf('>', lt) : -1;
        if (lt >= 0 && gt > lt) {
            String converted = convertLegacyToMiniMessage(text);
            return MINI_MESSAGE.deserialize(converted);
        }
        return LegacyComponentSerializer.legacySection().deserialize(ChatColor.translateAlternateColorCodes('&', text));
    }

    private static String convertLegacyToMiniMessage(String text) {
        Matcher matcher = LEGACY_CODE_PATTERN.matcher(text);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String tag = legacyCharToMiniMessageTag(Character.toLowerCase(matcher.group(1).charAt(0)));
            matcher.appendReplacement(sb, Matcher.quoteReplacement(tag));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private static String legacyCharToMiniMessageTag(char c) {
        switch (c) {
            case '0': return "<black>";
            case '1': return "<dark_blue>";
            case '2': return "<dark_green>";
            case '3': return "<dark_aqua>";
            case '4': return "<dark_red>";
            case '5': return "<dark_purple>";
            case '6': return "<gold>";
            case '7': return "<gray>";
            case '8': return "<dark_gray>";
            case '9': return "<blue>";
            case 'a': return "<green>";
            case 'b': return "<aqua>";
            case 'c': return "<red>";
            case 'd': return "<light_purple>";
            case 'e': return "<yellow>";
            case 'f': return "<white>";
            case 'k': return "<obfuscated>";
            case 'l': return "<bold>";
            case 'm': return "<strikethrough>";
            case 'n': return "<underlined>";
            case 'o': return "<italic>";
            case 'r': return "<reset>";
            default: return "";
        }
    }

    @Override
    public String clearFormatting(String text) {
        if (text == null) {
            return null;
        }
        return ChatColor.stripColor(LegacyComponentSerializer.legacySection().serialize(parseComponent(text)));
    }

    @Override
    public JavaPlugin getPlugin() {
        return BukkitMain.get();
    }

    @Override
    public File getDataFolder() {
        return getPlugin().getDataFolder();
    }

    @Override
    public void setCommandExecutor(String cmd, String permission, TabCompleter tabCompleter) {
        boolean friendly = getBoolean(getConfig(), "Friendly Register Commands", false);
        PluginCommand command = (friendly) ? getPlugin().getCommand(cmd) : Bukkit.getPluginCommand(cmd);
        if (command != null) {
            command.setExecutor(CommandReceiver.get());
            if (tabCompleter != null)
                command.setTabCompleter((commandSender, c, s, args) -> {
                    if (permission != null && !hasPerms(commandSender, permission))
                        return Collections.emptyList();
                    return tabCompleter.onTabComplete(commandSender, args);
                });
        } else {
            getPlugin().getLogger().warning("Failed to register command " + cmd);
        }
    }

    @Override
    public void sendMessage(Object player, String msg) {
        BukkitMain.get().getAudiences().sender((CommandSender) player).sendMessage(parseComponent(msg));
    }

    @Override
    public boolean hasPerms(Object player, String perms) {
        return ((CommandSender) player).hasPermission(perms);
    }

    @Override
    public Permissionable getOfflinePermissionPlayer(String name) {
        OfflinePlayer player = Bukkit.getOfflinePlayer(name);
        if (permissionVault == null || player == null || !player.hasPlayedBefore())
            return permission -> false;

        return permission -> permissionVault.apply(player, permission);
    }

    @SuppressWarnings("deprecation")
    @Override
    public boolean isOnline(String name) {
        return Bukkit.getOfflinePlayer(name).isOnline();
    }

    @Override
    public Player getPlayer(String name) {
        return Bukkit.getPlayer(name);
    }

    @Override
    public void kickPlayer(String player, String reason) {
        Player target = getPlayer(player);
        if (target != null && target.isOnline()) {
            target.kickPlayer(LegacyComponentSerializer.legacySection().serialize(parseComponent(reason)));
        }
    }

    @Override
    public Player[] getOnlinePlayers() {
        return Bukkit.getOnlinePlayers().toArray(new Player[]{});
    }

    @Override
    public void scheduleAsyncRep(Runnable rn, long l1, long l2) {
        Bukkit.getScheduler().runTaskTimerAsynchronously(getPlugin(), rn, l1, l2);
    }

    @Override
    public void scheduleAsync(Runnable rn, long l1) {
        Bukkit.getScheduler().runTaskLaterAsynchronously(getPlugin(), rn, l1);
    }

    @Override
    public void runAsync(Runnable rn) {
        Bukkit.getScheduler().runTaskAsynchronously(getPlugin(), rn);
    }

    @Override
    public void runSync(Runnable rn) {
        Bukkit.getScheduler().runTask(getPlugin(), rn);
    }

    @Override
    public void executeCommand(String cmd) {
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
    }

    @Override
    public String getName(Object player) {
        return ((CommandSender) player).getName();
    }

    @Override
    public String getName(String uuid) {
        return Bukkit.getOfflinePlayer(UUID.fromString(uuid)).getName();
    }

    @Override
    public String getIP(Object player) {
        return ((Player) player).getAddress().getHostName();
    }

    @Override
    public String getInternUUID(Object player) {
        return player instanceof OfflinePlayer ? ((OfflinePlayer) player).getUniqueId().toString().replaceAll("-", "") : "none";
    }

    @SuppressWarnings("deprecation")
    @Override
    public String getInternUUID(String player) {
        return Bukkit.getOfflinePlayer(player).getUniqueId().toString().replaceAll("-", "");
    }

    @Override
    public boolean callChat(Object player) {
        Punishment pnt = PunishmentManager.get().getMute(UUIDManager.get().getUUID(getName(player)));
        if (pnt != null) {
            pnt.getLayout().forEach(str -> sendMessage(player, str));
            return true;
        }
        return false;
    }

    @Override
    public boolean callCMD(Object player, String cmd) {
        Punishment pnt;
        if (Universal.get().isMuteCommand(cmd.substring(1)) && (pnt = PunishmentManager.get().getMute(UUIDManager.get().getUUID(getName(player)))) != null) {
            pnt.getLayout().forEach(str -> sendMessage(player, str));
            return true;
        }
        return false;
    }

    @Override
    public YamlConfiguration getMySQLFile() {
        return mysql;
    }

    @Override
    public String parseJSON(InputStreamReader json, String key) {
        try {
            return extractJsonString(new JsonParser().parse(json), key);
        } catch (Exception e) {
            getPlugin().getLogger().warning("Failed to parse JSON: " + e.getMessage());
            return null;
        }
    }

    @Override
    public String parseJSON(String json, String key) {
        try {
            return extractJsonString(new JsonParser().parse(json), key);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public Boolean getBoolean(Object file, String path) {
        return ((YamlConfiguration) file).getBoolean(path);
    }

    @Override
    public String getString(Object file, String path) {
        if (path == null) {
            return null;
        }
        return ((YamlConfiguration) file).getString(path);
    }

    @Override
    public Long getLong(Object file, String path) {
        return ((YamlConfiguration) file).getLong(path);
    }

    @Override
    public Integer getInteger(Object file, String path) {
        return ((YamlConfiguration) file).getInt(path);
    }

    @Override
    public List<String> getStringList(Object file, String path) {
        return ((YamlConfiguration) file).getStringList(path);
    }

    @Override
    public boolean getBoolean(Object file, String path, boolean def) {
        return ((YamlConfiguration) file).getBoolean(path, def);
    }

    @Override
    public String getString(Object file, String path, String def) {
        return ((YamlConfiguration) file).getString(path, def);
    }

    @Override
    public long getLong(Object file, String path, long def) {
        return ((YamlConfiguration) file).getLong(path, def);
    }

    @Override
    public int getInteger(Object file, String path, int def) {
        return ((YamlConfiguration) file).getInt(path, def);
    }

    @Override
    public boolean contains(Object file, String path) {
        return ((YamlConfiguration) file).contains(path);
    }

    @Override
    public String getFileName(Object file) {
        return ((YamlConfiguration) file).getName();
    }

    @Override
    public void callPunishmentEvent(Punishment punishment) {
        runSync(() -> Bukkit.getPluginManager().callEvent(new PunishmentEvent(punishment)));
    }

    @Override
    public void callRevokePunishmentEvent(Punishment punishment, boolean massClear) {
        runSync(() -> Bukkit.getPluginManager().callEvent(new RevokePunishmentEvent(punishment, massClear)));
    }

    @Override
    public boolean isOnlineMode() {
        return Bukkit.getOnlineMode();
    }

    @Override
    public void notify(String perm, List<String> notification) {
        Bukkit.getOnlinePlayers()
                .stream()
                .filter(player -> hasPerms(player, perm))
                .forEach(player -> notification.forEach(str -> sendMessage(player, str)));
    }

    @Override
    public void log(String msg) {
        BukkitMain.get().getAudiences().console().sendMessage(parseComponent(msg));
    }

    @Override
    public boolean isUnitTesting() {
        return false;
    }

    @Override
    public void openPunishGUI(Object sender, String target) {
        if (!(sender instanceof Player)) {
            sendMessage(sender, "&cOnly players can open the moderation GUI.");
            return;
        }
        PunishGUI.open((Player) sender, target);
    }
}