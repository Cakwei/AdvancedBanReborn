package me.leoko.advancedban.bukkit;

import me.leoko.advancedban.Universal;
import me.leoko.advancedban.bukkit.gui.PunishGUI;
import me.leoko.advancedban.bukkit.listener.ChatListener;
import me.leoko.advancedban.bukkit.listener.CommandListener;
import me.leoko.advancedban.bukkit.listener.ConnectionListener;
import me.leoko.advancedban.bukkit.listener.InternalListener;
import me.leoko.advancedban.manager.UUIDManager;
import net.kyori.adventure.platform.bukkit.BukkitAudiences;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public class BukkitMain extends JavaPlugin {
    private static BukkitMain instance;
    private BukkitAudiences audiences;

    public static BukkitMain get() {
        return instance;
    }

    public BukkitAudiences getAudiences() {
        return audiences;
    }

    @Override
    public void onEnable() {
        instance = this;
        audiences = BukkitAudiences.create(this);
        Universal.get().setup(new BukkitMethods());

        ConnectionListener connListener = new ConnectionListener();
        this.getServer().getPluginManager().registerEvents(connListener, this);
        this.getServer().getPluginManager().registerEvents(new ChatListener(), this);
        this.getServer().getPluginManager().registerEvents(new CommandListener(), this);
        this.getServer().getPluginManager().registerEvents(new InternalListener(), this);
        this.getServer().getPluginManager().registerEvents(new PunishGUI(), this);

        Bukkit.getOnlinePlayers().forEach(player -> {
            if (player.getAddress() == null) {
                return;
            }
            UUIDManager.get().supplyInternUUID(player.getName(), player.getUniqueId());
            String result = Universal.get().callConnection(player.getName(), player.getAddress().getAddress().getHostAddress());
            if (result != null) {
                player.kickPlayer(LegacyComponentSerializer.legacySection().serialize(BukkitMethods.parseComponent(result)));
            }
        });

    }

    @Override
    public void onDisable() {
        Universal.get().shutdown();
        if (audiences != null) {
            audiences.close();
            audiences = null;
        }
    }
}