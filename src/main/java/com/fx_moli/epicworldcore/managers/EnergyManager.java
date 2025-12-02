package com.fx_moli.epicworldcore.managers;

import com.fx_moli.epicworldcore.EpicWorldCore;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class EnergyManager {
    private final EpicWorldCore plugin;
    private final Map<UUID, Integer> playerEnergy;
    private final Map<UUID, Integer> playerEnergyLevel;
    private final Map<UUID, Integer> playerEnergyExp;
    private final File dataFile;
    private FileConfiguration dataConfig;

    public EnergyManager(EpicWorldCore plugin) {
        this.plugin = plugin;
        this.playerEnergy = new HashMap<>();
        this.playerEnergyLevel = new HashMap<>();
        this.playerEnergyExp = new HashMap<>();
        this.dataFile = new File(plugin.getDataFolder(), "playerdata.yml");
        loadPlayerData();
        startEnergyRechargeTask();
        startAutoSaveTask();
    }

    public void onBlockBreak(Block block, Player player) {
        if (block.getType() == Material.ANCIENT_DEBRIS) {
            addEnergy(player, 50);
            addEnergyExp(player, 25);
            player.sendMessage("§6Вы нашли энергию! +50 энергии, +25 опыта");
        } else if (block.getType() == Material.DIAMOND_ORE) {
            addEnergy(player, 20);
            addEnergyExp(player, 10);
            player.sendMessage("§b+20 энергии, +10 опыта");
        }
    }

    public void onBlockPlace(Block block, Player player) {
        // Nothing yet
    }

    public int getPlayerEnergy(Player player) {
        UUID playerId = player.getUniqueId();
        return playerEnergy.getOrDefault(playerId, 0);
    }

    public void addEnergy(Player player, int amount) {
        UUID playerId = player.getUniqueId();
        int current = playerEnergy.getOrDefault(playerId, 0);
        int max = getMaxEnergyForPlayer(player);
        playerEnergy.put(playerId, Math.min(max, current + amount));
    }

    public boolean useEnergy(Player player, int amount) {
        UUID playerId = player.getUniqueId();
        int current = playerEnergy.getOrDefault(playerId, 0);
        if (current >= amount) {
            playerEnergy.put(playerId, current - amount);
            return true;
        }
        return false;
    }

    public void chargeTool(Player player) {
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || item.getType() == Material.AIR) {
            player.sendMessage("§cВозьмите инструмент в руки!");
            return;
        }

        int energyCost = getToolChargeCost(item.getType());
        if (energyCost == 0) {
            player.sendMessage("§cЭтот предмет нельзя зарядить!");
            return;
        }

        if (useEnergy(player, energyCost)) {
            chargeItemWithEnergy(item, player);
            player.sendMessage("§aИнструмент заряжен энергией! Стоимость: " + energyCost);
        } else {
            player.sendMessage("§cНедостаточно энергии! Требуется: " + energyCost);
        }
    }

    private int getToolChargeCost(Material material) {
        switch (material) {
            case DIAMOND_PICKAXE:
            case DIAMOND_AXE:
            case DIAMOND_SHOVEL:
                return 100;
            case IRON_PICKAXE:
            case IRON_AXE:
            case IRON_SHOVEL:
                return 75;
            case STONE_PICKAXE:
            case STONE_AXE:
            case STONE_SHOVEL:
                return 50;
            case DIAMOND_SWORD:
            case IRON_SWORD:
            case STONE_SWORD:
                return 80;
            case BOW:
                return 60;
            default:
                return 0;
        }
    }

    private void chargeItemWithEnergy(ItemStack item, Player player) {
        Material type = item.getType();

        if (type.toString().contains("PICKAXE") || type.toString().contains("AXE") || type.toString().contains("SHOVEL")) {
            item.addUnsafeEnchantment(Enchantment.EFFICIENCY, 3);
            item.addUnsafeEnchantment(Enchantment.UNBREAKING, 2);
        } else if (type.toString().contains("SWORD")) {
            item.addUnsafeEnchantment(Enchantment.SHARPNESS, 2);
            item.addUnsafeEnchantment(Enchantment.FIRE_ASPECT, 1);
        } else if (type == Material.BOW) {
            item.addUnsafeEnchantment(Enchantment.POWER, 2);
            item.addUnsafeEnchantment(Enchantment.FLAME, 1);
        }

        // Add energy glow effect
        player.getWorld().spawnParticle(Particle.ENCHANT,
            player.getLocation().add(0, 1, 0), 20, 0.5, 0.5, 0.5, 1);
        player.getWorld().playSound(player.getLocation(),
            Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 1.2f);
    }

    private void startEnergyRechargeTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                int baseRechargeRate = plugin.getConfig().getInt("energy-system.recharge-rate", 10);
                for (UUID playerId : playerEnergy.keySet()) {
                    Player player = plugin.getServer().getPlayer(playerId);
                    if (player != null) {
                        int current = playerEnergy.get(playerId);
                        int max = getMaxEnergyForPlayer(player);
                        int level = getPlayerEnergyLevel(player);
                        int rechargeRate = baseRechargeRate + (level * 2); // Bonus recharge per level
                        if (current < max) {
                            playerEnergy.put(playerId, Math.min(max, current + rechargeRate));
                        }
                    }
                }
            }
        }.runTaskTimer(plugin, 20L, 20L); // Every second
    }

    private void loadPlayerData() {
        if (!dataFile.exists()) {
            plugin.getDataFolder().mkdirs();
            try {
                dataFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().warning("Could not create player data file: " + e.getMessage());
                return;
            }
        }

        dataConfig = YamlConfiguration.loadConfiguration(dataFile);

        if (dataConfig.contains("players")) {
            for (String uuidString : dataConfig.getConfigurationSection("players").getKeys(false)) {
                try {
                    UUID uuid = UUID.fromString(uuidString);
                    int energy = dataConfig.getInt("players." + uuidString + ".energy", 0);
                    int level = dataConfig.getInt("players." + uuidString + ".level", 1);
                    int exp = dataConfig.getInt("players." + uuidString + ".exp", 0);
                    playerEnergy.put(uuid, energy);
                    playerEnergyLevel.put(uuid, level);
                    playerEnergyExp.put(uuid, exp);
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Invalid UUID in player data: " + uuidString);
                }
            }
        }

        plugin.getLogger().info("Loaded energy data for " + playerEnergy.size() + " players");
    }

    public void savePlayerData() {
        try {
            dataConfig = new YamlConfiguration();

            for (Map.Entry<UUID, Integer> entry : playerEnergy.entrySet()) {
                String uuidString = entry.getKey().toString();
                UUID uuid = entry.getKey();
                dataConfig.set("players." + uuidString + ".energy", entry.getValue());
                dataConfig.set("players." + uuidString + ".level", playerEnergyLevel.getOrDefault(uuid, 1));
                dataConfig.set("players." + uuidString + ".exp", playerEnergyExp.getOrDefault(uuid, 0));
            }

            dataConfig.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save player data: " + e.getMessage());
        }
    }

    private void startAutoSaveTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                savePlayerData();
            }
        }.runTaskTimer(plugin, 20L * 60 * 5, 20L * 60 * 5); // Every 5 minutes
    }

    public void onPlayerJoin(Player player) {
        UUID playerId = player.getUniqueId();
        if (!playerEnergy.containsKey(playerId)) {
            playerEnergy.put(playerId, 0);
            playerEnergyLevel.put(playerId, 1);
            playerEnergyExp.put(playerId, 0);
        }
    }

    public void onPlayerQuit(Player player) {
        savePlayerData(); // Save data when player leaves
    }

    public int getPlayerEnergyLevel(Player player) {
        return playerEnergyLevel.getOrDefault(player.getUniqueId(), 1);
    }

    public int getPlayerEnergyExp(Player player) {
        return playerEnergyExp.getOrDefault(player.getUniqueId(), 0);
    }

    public int getExpRequiredForLevel(int level) {
        return level * 100; // 100 exp per level
    }

    public int getMaxEnergyForPlayer(Player player) {
        int baseMax = plugin.getConfig().getInt("energy-system.max-energy", 1000);
        int level = getPlayerEnergyLevel(player);
        return baseMax + (level - 1) * 50; // +50 max energy per level
    }

    public void addEnergyExp(Player player, int amount) {
        UUID playerId = player.getUniqueId();
        int currentExp = playerEnergyExp.getOrDefault(playerId, 0);
        int currentLevel = playerEnergyLevel.getOrDefault(playerId, 1);
        int newExp = currentExp + amount;

        int expRequired = getExpRequiredForLevel(currentLevel);

        if (newExp >= expRequired) {
            // Level up!
            int newLevel = currentLevel + 1;
            int remainingExp = newExp - expRequired;

            playerEnergyLevel.put(playerId, newLevel);
            playerEnergyExp.put(playerId, remainingExp);

            player.sendMessage("§6§l[УРОВЕНЬ ПОВЫШЕН!] §eЭнергетический уровень: §a" + newLevel);
            player.sendMessage("§7Максимальная энергия увеличена до: §b" + getMaxEnergyForPlayer(player));
            player.getWorld().playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);

            // Add bonus energy on level up
            addEnergy(player, 100);

            // Check for staff rewards
            checkStaffRewards(player, newLevel);
        } else {
            playerEnergyExp.put(playerId, newExp);
        }
    }

    public String getEnergyInfo(Player player) {
        int energy = getPlayerEnergy(player);
        int maxEnergy = getMaxEnergyForPlayer(player);
        int level = getPlayerEnergyLevel(player);
        int exp = getPlayerEnergyExp(player);
        int expRequired = getExpRequiredForLevel(level);

        return String.format("§6=== Энергетическая информация ===\n" +
                           "§eУровень: §a%d\n" +
                           "§eЭнергия: §b%d§7/§b%d\n" +
                           "§eОпыт: §d%d§7/§d%d\n" +
                           "§7Скорость восстановления: §a%d§7/сек",
                           level, energy, maxEnergy, exp, expRequired,
                           plugin.getConfig().getInt("energy-system.recharge-rate", 10) + (level * 2));
    }

    private void checkStaffRewards(Player player, int level) {
        // Give staff rewards at specific levels
        if (plugin.getStaffManager() != null) {
            switch (level) {
                case 1:
                    plugin.getStaffManager().giveStaff(player, com.fx_moli.epicworldcore.managers.StaffManager.StaffType.APPRENTICE);
                    player.sendMessage("§6§l[НАГРАДА] §eВы получили свой первый магический посох!");
                    break;
                case 5:
                    plugin.getStaffManager().giveStaff(player, com.fx_moli.epicworldcore.managers.StaffManager.StaffType.WIZARD);
                    player.sendMessage("§6§l[НАГРАДА] §eВаши магические способности возросли! Получен посох волшебника!");
                    break;
                case 10:
                    plugin.getStaffManager().giveStaff(player, com.fx_moli.epicworldcore.managers.StaffManager.StaffType.ARCHMAGE);
                    player.sendMessage("§6§l[НАГРАДА] §dВы достигли ранга архимага! Великая сила в ваших руках!");
                    break;
                case 15:
                    plugin.getStaffManager().giveStaff(player, com.fx_moli.epicworldcore.managers.StaffManager.StaffType.GRANDMASTER);
                    player.sendMessage("§6§l[НАГРАДА] §6Вы стали великим мастером магии! Легендарный посох ваш!");
                    break;
                case 20:
                    plugin.getStaffManager().giveStaff(player, com.fx_moli.epicworldcore.managers.StaffManager.StaffType.CELESTIAL);
                    player.sendMessage("§6§l[НАГРАДА] §eНебесная сила течет через вас! Мифический посох принадлежит вам!");
                    break;
            }
        }
    }
}
