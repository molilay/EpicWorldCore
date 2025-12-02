package com.fx_moli.epicworldcore.listeners;

import com.fx_moli.epicworldcore.EpicWorldCore;
import com.fx_moli.epicworldcore.managers.EnergyManager;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.block.Chest;

public class BlockListener implements Listener {
    private final EpicWorldCore plugin;

    public BlockListener(EpicWorldCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        if (!plugin.getConfigManager().isFeatureEnabled("dynamic-world")) return;

        EnergyManager energyManager = plugin.getEnergyManager();
        energyManager.onBlockBreak(event.getBlock(), event.getPlayer());

        // Special blocks for dungeon generation
        Material blockType = event.getBlock().getType();
        if (blockType == Material.SPAWNER || blockType == Material.ANCIENT_DEBRIS) {
            double chance = plugin.getConfig().getDouble("dungeons.spawn-chance", 0.05);
            if (Math.random() < chance) {
                plugin.getDungeonManager().generateDungeon(event.getBlock(), event.getPlayer());
                event.getPlayer().sendMessage("§6Разрушение этого блока открыло древний проход!");
            }
        }
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        if (!plugin.getConfigManager().isFeatureEnabled("dynamic-world")) return;

        EnergyManager energyManager = plugin.getEnergyManager();
        energyManager.onBlockPlace(event.getBlock(), event.getPlayer());
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (!plugin.getConfigManager().isFeatureEnabled("dungeons")) return;

        if (event.getClickedBlock() != null) {
            Material blockType = event.getClickedBlock().getType();

            // Handle pressure plate traps
            if (blockType == Material.STONE_PRESSURE_PLATE || blockType == Material.HEAVY_WEIGHTED_PRESSURE_PLATE) {
                plugin.getDungeonManager().handleTrapActivation(event.getPlayer(), event.getClickedBlock().getLocation());
            }
        }
    }

    @EventHandler
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (!plugin.getConfigManager().isFeatureEnabled("dungeons")) return;

        if (event.getInventory().getHolder() instanceof Chest) {
            Chest chest = (Chest) event.getInventory().getHolder();
            plugin.getDungeonManager().handleTreasureFound((org.bukkit.entity.Player) event.getPlayer(), chest.getLocation());
        }
    }
}
