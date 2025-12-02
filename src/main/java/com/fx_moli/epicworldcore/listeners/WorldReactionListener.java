package com.fx_moli.epicworldcore.listeners;

import com.fx_moli.epicworldcore.EpicWorldCore;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;

public class WorldReactionListener implements Listener {
    private final EpicWorldCore plugin;

    public WorldReactionListener(EpicWorldCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        if (!plugin.getConfigManager().isFeatureEnabled("world-reactions")) return;
    }
}