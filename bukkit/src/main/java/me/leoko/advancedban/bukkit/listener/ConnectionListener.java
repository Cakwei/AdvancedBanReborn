package me.leoko.advancedban.bukkit.listener;

import me.leoko.advancedban.Universal;
import me.leoko.advancedban.bukkit.BukkitMain;
import me.leoko.advancedban.bukkit.BukkitMethods;
import me.leoko.advancedban.manager.PunishmentManager;
import me.leoko.advancedban.manager.UUIDManager;
import me.leoko.advancedban.utils.Punishment;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Created by Leoko @ dev.skamps.eu on 16.07.2016.
 */
public class ConnectionListener implements Listener {
    @EventHandler(priority = EventPriority.HIGH)
    public void onConnect(AsyncPlayerPreLoginEvent event) {
        if(event.getLoginResult() == AsyncPlayerPreLoginEvent.Result.ALLOWED){
            UUIDManager.get().supplyInternUUID(event.getName(), event.getUniqueId());
            String ip = event.getAddress().getHostAddress();
            String result = Universal.get().callConnection(event.getName(), ip);
            if (result != null) {
                event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_BANNED,
                        LegacyComponentSerializer.legacySection().serialize(BukkitMethods.parseComponent(result)));
                return;
            }

            List<Punishment> alts = PunishmentManager.get().getAltPunishments(event.getName(), ip);
            if (!alts.isEmpty()) {
                String matched = alts.stream()
                        .map(p -> p.getName() + " (" + p.getType().getName() + ")")
                        .distinct()
                        .collect(Collectors.joining(", "));
                String alert = "<dark_gray>[<red>AltAlert</red>]</dark_gray> <yellow>" + event.getName()
                        + "</yellow> <gray>shares an IP with active punishment(s): </gray><red>" + matched + "</red>";
                Universal.get().getMethods().runSync(() -> Bukkit.getOnlinePlayers().stream()
                        .filter(p -> p.hasPermission("ab.notify.alts"))
                        .forEach(p -> Universal.get().getMethods().sendMessage(p, alert)));
            }
        }
    }

    @EventHandler
    public void onDisconnect(PlayerQuitEvent event){
        PunishmentManager.get().discard(event.getPlayer().getName());
    }

    @EventHandler
    public void onJoin(final PlayerJoinEvent event) {
        Universal.get().getMethods().scheduleAsync(() -> {
            if (event.getPlayer().getName().equalsIgnoreCase("Leoko")) {
                Bukkit.getScheduler().runTaskLaterAsynchronously(BukkitMain.get(), () -> {
                    if (Universal.get().broadcastLeoko()) {
                        Bukkit.broadcastMessage("");
                        Bukkit.broadcastMessage("§c§lAdvancedBan §8§l» §7My creator §c§oLeoko §7just joined the game ^^");
                        Bukkit.broadcastMessage("");
                    } else {
                        event.getPlayer().sendMessage("§c§lAdvancedBan v2 §8§l» §cHey Leoko we are using your Plugin (NO-BC)");
                    }
                }, 20);
            }
        }, 20);
    }


}