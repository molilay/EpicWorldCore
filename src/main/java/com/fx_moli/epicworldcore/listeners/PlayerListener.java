package com.fx_moli.epicworldcore.listeners;

import com.fx_moli.epicworldcore.EpicWorldCore;
import com.fx_moli.epicworldcore.managers.MagicManager;
import com.fx_moli.epicworldcore.utils.Permissions;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import net.kyori.adventure.text.Component;

public class PlayerListener implements Listener {
    private final EpicWorldCore plugin;

    public PlayerListener(EpicWorldCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        // Handle rune activation first
        if (plugin.getConfigManager().isFeatureEnabled("magic")) {
            plugin.getRuneManager().handleRuneActivation(event);
        }

        if (!plugin.getConfigManager().isFeatureEnabled("magic")) return;

        if (event.getPlayer().hasPermission(Permissions.MAGIC_USE)) {
            MagicManager magicManager = plugin.getMagicManager();
            magicManager.handlePlayerInteract(event);
        }
    }

    @EventHandler
    public void onPlayerSwapHandItems(PlayerSwapHandItemsEvent event) {
        if (!plugin.getConfigManager().isFeatureEnabled("magic")) return;

        if (event.getPlayer().hasPermission(Permissions.MAGIC_USE)) {
            MagicManager magicManager = plugin.getMagicManager();
            magicManager.handlePlayerSwap(event);
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        plugin.getEnergyManager().onPlayerJoin(event.getPlayer());
        event.joinMessage(Component.text("§6[§a+§6] §e" + event.getPlayer().getName() + " §aприсоединился к миру!"));
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        plugin.getEnergyManager().onPlayerQuit(event.getPlayer());
        plugin.getScoreboardManager().clearPlayerScoreboard(event.getPlayer());
        event.quitMessage(Component.text("§6[§c-§6] §e" + event.getPlayer().getName() + " §cпокинул мир!"));
    }
}
