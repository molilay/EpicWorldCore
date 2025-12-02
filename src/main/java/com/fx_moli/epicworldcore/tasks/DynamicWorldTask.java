package com.fx_moli.epicworldcore.tasks;

import com.fx_moli.epicworldcore.EpicWorldCore;
import org.bukkit.World;
import org.bukkit.scheduler.BukkitRunnable;

public class DynamicWorldTask extends BukkitRunnable {
    private final EpicWorldCore plugin;

    public DynamicWorldTask(EpicWorldCore plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        if (!plugin.getConfigManager().isFeatureEnabled("dynamic-world")) return;

        for (World world : plugin.getServer().getWorlds()) {
            // Apply dynamic world effects here
            // For now, just log
            plugin.getLogger().info("Dynamic world task running...");
        }
    }
}