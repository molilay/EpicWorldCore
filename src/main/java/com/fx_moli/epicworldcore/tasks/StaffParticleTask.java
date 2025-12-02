package com.fx_moli.epicworldcore.tasks;

import com.fx_moli.epicworldcore.EpicWorldCore;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

public class StaffParticleTask extends BukkitRunnable {
    private final EpicWorldCore plugin;
    private int tickCounter = 0;

    public StaffParticleTask(EpicWorldCore plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        tickCounter++;

        // Run every 10 ticks (0.5 seconds) to reduce lag
        if (tickCounter % 10 != 0) return;

        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (plugin.getStaffManager() != null) {
                // Add staff particles around player
                plugin.getStaffManager().addStaffParticles(player);

                // Add floating particles around staff every 2 seconds
                if (tickCounter % 40 == 0) {
                    addFloatingStaffParticles(player);
                }
            }
        }
    }

    private void addFloatingStaffParticles(Player player) {
        if (plugin.getStaffManager().isStaff(player.getInventory().getItemInMainHand())) {
            Location loc = player.getLocation().add(0, 2.2, 0);

            // Create a small circle of particles around the player's head
            for (int i = 0; i < 8; i++) {
                double angle = (2 * Math.PI * i) / 8;
                double x = Math.cos(angle) * 1.5;
                double z = Math.sin(angle) * 1.5;
                double y = Math.sin(tickCounter * 0.1 + i) * 0.3;

                Location particleLoc = loc.clone().add(x, y, z);
                player.getWorld().spawnParticle(Particle.ENCHANT, particleLoc, 1, 0, 0, 0, 0);
            }
        }
    }
}
