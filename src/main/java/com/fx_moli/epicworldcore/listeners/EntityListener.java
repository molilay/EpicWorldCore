package com.fx_moli.epicworldcore.listeners;

import com.fx_moli.epicworldcore.EpicWorldCore;
import com.fx_moli.epicworldcore.managers.BossManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;

public class EntityListener implements Listener {
    private final EpicWorldCore plugin;

    public EntityListener(EpicWorldCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        if (!plugin.getConfigManager().isFeatureEnabled("world-reactions")) return;

        BossManager bossManager = plugin.getBossManager();
        bossManager.onEntityDeath(event.getEntity(), event.getEntity().getKiller());
    }

    @EventHandler
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        if (!plugin.getConfigManager().isFeatureEnabled("dynamic-world")) return;
    }
}