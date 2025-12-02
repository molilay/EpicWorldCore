package com.fx_moli.epicworldcore.tasks;

import com.fx_moli.epicworldcore.EpicWorldCore;
import org.bukkit.scheduler.BukkitRunnable;

public class ScoreboardUpdateTask extends BukkitRunnable {
    private final EpicWorldCore plugin;

    public ScoreboardUpdateTask(EpicWorldCore plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        plugin.getServer().getOnlinePlayers().forEach(player -> {
            plugin.getScoreboardManager().updatePlayerScoreboard(player);
        });
    }
}