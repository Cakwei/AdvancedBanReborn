package me.leoko.advancedban.bukkit.gui;

import me.leoko.advancedban.bukkit.BukkitMain;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Cross-version (1.9-26.*) moderation inventory GUI opened via /punish <player>.
 */
public class PunishGUI implements Listener {

    private static final String TITLE_PREFIX = ChatColor.DARK_RED + "Punish: ";
    private static final Map<Integer, String> SLOT_COMMANDS = new HashMap<>();

    static {
        SLOT_COMMANDS.put(10, "warn %TARGET% Misconduct");
        SLOT_COMMANDS.put(11, "tempmute %TARGET% 1h Chat offense");
        SLOT_COMMANDS.put(12, "mute %TARGET% Severe chat offense");
        SLOT_COMMANDS.put(13, "kick %TARGET% Kicked by staff");
        SLOT_COMMANDS.put(14, "tempban %TARGET% 1d Rule violation");
        SLOT_COMMANDS.put(15, "tempban %TARGET% 7d Major rule violation");
        SLOT_COMMANDS.put(16, "ban %TARGET% Permanently banned");
        SLOT_COMMANDS.put(22, "history %TARGET%");
    }

    public static void open(Player staff, String targetName) {
        Inventory inv = Bukkit.createInventory(null, 27, TITLE_PREFIX + targetName);

        inv.setItem(10, createItem(safeMaterial("PAPER"), ChatColor.YELLOW + "Warn",
                ChatColor.GRAY + "Issue a warning to " + targetName));
        inv.setItem(11, createItem(safeMaterial("BOOK"), ChatColor.GOLD + "Mute (1 Hour)",
                ChatColor.GRAY + "Temp-mute " + targetName + " for 1h"));
        inv.setItem(12, createItem(safeMaterial("BOOKSHELF"), ChatColor.RED + "Permanent Mute",
                ChatColor.GRAY + "Permanently mute " + targetName));
        inv.setItem(13, createItem(safeMaterial("FEATHER"), ChatColor.AQUA + "Kick",
                ChatColor.GRAY + "Kick " + targetName + " from the server"));
        inv.setItem(14, createItem(safeMaterial("WOODEN_AXE", "WOOD_AXE"), ChatColor.GOLD + "TempBan (1 Day)",
                ChatColor.GRAY + "Temp-ban " + targetName + " for 1d"));
        inv.setItem(15, createItem(safeMaterial("IRON_SWORD"), ChatColor.RED + "TempBan (7 Days)",
                ChatColor.GRAY + "Temp-ban " + targetName + " for 7d"));
        inv.setItem(16, createItem(safeMaterial("BARRIER"), ChatColor.DARK_RED + "Permanent Ban",
                ChatColor.GRAY + "Permanently ban " + targetName));
        inv.setItem(22, createItem(safeMaterial("COMPASS"), ChatColor.GREEN + "View History",
                ChatColor.GRAY + "Check " + targetName + "'s punishment history"));

        Bukkit.getScheduler().runTask(BukkitMain.get(), () -> staff.openInventory(inv));
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        String title = event.getView().getTitle();
        if (!title.startsWith(TITLE_PREFIX)) {
            return;
        }
        event.setCancelled(true);

        String commandTemplate = SLOT_COMMANDS.get(event.getRawSlot());
        if (commandTemplate == null) {
            return;
        }
        String targetName = ChatColor.stripColor(title.substring(TITLE_PREFIX.length()));
        Player staff = (Player) event.getWhoClicked();
        staff.closeInventory();
        staff.performCommand(commandTemplate.replace("%TARGET%", targetName));
    }

    private static Material safeMaterial(String... names) {
        for (String name : names) {
            Material mat = Material.matchMaterial(name);
            if (mat != null) {
                return mat;
            }
        }
        return Material.STONE;
    }

    private static ItemStack createItem(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(lore.length == 0 ? Collections.emptyList() : Arrays.asList(lore));
            item.setItemMeta(meta);
        }
        return item;
    }
}
