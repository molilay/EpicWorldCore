package com.fx_moli.epicworldcore.tasks;

import com.fx_moli.epicworldcore.EpicWorldCore;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.scheduler.BukkitRunnable;

public class AIEntityTask extends BukkitRunnable {
    private final EpicWorldCore plugin;

    public AIEntityTask(EpicWorldCore plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        for (org.bukkit.World world : plugin.getServer().getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (entity instanceof Monster) {
                    Monster monster = (Monster) entity;
                    // Smart AI logic here
                    // For now, just make them look at nearest player
                    if (monster.getTarget() == null) {
                        org.bukkit.entity.Player nearestPlayer = monster.getLocation().getWorld()
                            .getNearbyEntities(monster.getLocation(), 10, 10, 10)
                            .stream()
                            .filter(e -> e instanceof org.bukkit.entity.Player)
                            .map(e -> (org.bukkit.entity.Player) e)
                            .findFirst()
                            .orElse(null);
                        if (nearestPlayer != null) {
                            monster.setTarget(nearestPlayer);
                        }
                    }
                }
            }
        }
    }
}
