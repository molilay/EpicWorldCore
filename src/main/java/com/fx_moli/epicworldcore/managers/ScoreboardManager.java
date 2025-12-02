package com.fx_moli.epicworldcore.managers;

import com.fx_moli.epicworldcore.EpicWorldCore;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.*;

public class ScoreboardManager {
    private final EpicWorldCore plugin;
    private final Scoreboard scoreboard;
    private final Objective objective;

    public ScoreboardManager(EpicWorldCore plugin) {
        this.plugin = plugin;
        this.scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
        this.objective = scoreboard.registerNewObjective("ewc", "dummy", "EpicWorldCore");
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
    }

    public void updatePlayerScoreboard(Player player) {
        Score energyScore = objective.getScore(ChatColor.YELLOW + "Energy:");
        energyScore.setScore(plugin.getEnergyManager().getPlayerEnergy(player));

        Score dungeonScore = objective.getScore(ChatColor.AQUA + "Dungeons:");
        dungeonScore.setScore(plugin.getDungeonManager().getActiveDungeonsCount());

        Score bossScore = objective.getScore(ChatColor.RED + "Boss:");
        bossScore.setScore(plugin.getBossManager().isBossActive() ? 1 : 0);

        player.setScoreboard(scoreboard);
    }

    public void clearPlayerScoreboard(Player player) {
        player.setScoreboard(Bukkit.getScoreboardManager().getNewScoreboard());
    }
}
