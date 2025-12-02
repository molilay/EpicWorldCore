package com.fx_moli.epicworldcore.managers;

import com.fx_moli.epicworldcore.EpicWorldCore;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class LevelManager {
    private final EpicWorldCore plugin;
    private final Map<UUID, PlayerLevel> playerLevels;
    private final Map<UUID, Map<SkillType, Integer>> playerSkills;
    private final Map<UUID, Set<Ability>> unlockedAbilities;
    private final File levelDataFile;
    private FileConfiguration levelConfig;

    public LevelManager(EpicWorldCore plugin) {
        this.plugin = plugin;
        this.playerLevels = new HashMap<>();
        this.playerSkills = new HashMap<>();
        this.unlockedAbilities = new HashMap<>();
        this.levelDataFile = new File(plugin.getDataFolder(), "levels.yml");
        loadLevelData();
        startPrestigeResetTask();
    }

    public enum SkillType {
        DESTRUCTION("Разрушение", "§cУрон заклинаний", Material.BLAZE_POWDER),
        PROTECTION("Защита", "§bЗащитные заклинания", Material.SHIELD),
        RESTORATION("Восстановление", "§aИсцеление и регенерация", Material.GOLDEN_APPLE),
        ALTERATION("Изменение", "§5Изменение реальности", Material.ENDER_EYE),
        CONJURATION("Призыв", "§6Призыв существ", Material.SPAWNER),
        ILLUSION("Иллюзия", "§8Скрытность и обман", Material.PHANTOM_MEMBRANE),
        ENCHANTMENT("Зачарование", "§eПовышение предметов", Material.ENCHANTING_TABLE),
        ALCHEMY("Алхимия", "§9Зелья и трансмутация", Material.BREWING_STAND);

        private final String name;
        private final String description;
        private final Material icon;

        SkillType(String name, String description, Material icon) {
            this.name = name;
            this.description = description;
            this.icon = icon;
        }

        public String getName() { return name; }
        public String getDescription() { return description; }
        public Material getIcon() { return icon; }
    }

    public enum Ability {
        // Destruction abilities
        SPELL_POWER_I("Сила Заклинаний I", SkillType.DESTRUCTION, 5, "+25% урон заклинаний"),
        SPELL_POWER_II("Сила Заклинаний II", SkillType.DESTRUCTION, 15, "+50% урон заклинаний"),
        ELEMENTAL_MASTERY("Стихийное Мастерство", SkillType.DESTRUCTION, 25, "Заклинания получают случайный элемент"),
        ARCANE_OVERLOAD("Магическая Перегрузка", SkillType.DESTRUCTION, 40, "Шанс двойного урона"),

        // Protection abilities
        MAGIC_RESISTANCE_I("Магическое Сопротивление I", SkillType.PROTECTION, 5, "+25% сопротивление магии"),
        MAGIC_RESISTANCE_II("Магическое Сопротивление II", SkillType.PROTECTION, 15, "+50% сопротивление магии"),
        SPELL_ABSORPTION("Поглощение Заклинаний", SkillType.PROTECTION, 25, "Поглощает враждебную магию"),
        WARD_MASTER("Мастер Защиты", SkillType.PROTECTION, 40, "Щиты отражают урон"),

        // Restoration abilities
        HEALING_POWER_I("Сила Исцеления I", SkillType.RESTORATION, 5, "+25% эффективность исцеления"),
        HEALING_POWER_II("Сила Исцеления II", SkillType.RESTORATION, 15, "+50% эффективность исцеления"),
        REGENERATION_AURA("Аура Регенерации", SkillType.RESTORATION, 25, "Постоянная регенерация"),
        RESURRECTION("Воскрешение", SkillType.RESTORATION, 50, "Воскрешение при смерти"),

        // Alteration abilities
        REALITY_BEND("Искривление Реальности", SkillType.ALTERATION, 10, "Изменение физических законов"),
        TIME_MASTER("Мастер Времени", SkillType.ALTERATION, 20, "Контроль над временем"),
        SPACE_WEAVER("Ткач Пространства", SkillType.ALTERATION, 30, "Манипуляция пространством"),
        DIMENSION_WALKER("Путешественник Измерений", SkillType.ALTERATION, 45, "Путешествие между мирами"),

        // Conjuration abilities
        SUMMON_FAMILIAR("Призыв Фамильяра", SkillType.CONJURATION, 8, "Призывает волка-помощника"),
        ELEMENTAL_SUMMON("Призыв Элементаля", SkillType.CONJURATION, 18, "Призывает стихийного элементаля"),
        UNDEAD_MASTERY("Мастерство Нежити", SkillType.CONJURATION, 28, "Контроль над нежитью"),
        DEMON_PACT("Договор с Демоном", SkillType.CONJURATION, 35, "Призывает демона-союзника"),

        // Illusion abilities
        INVISIBILITY_MASTERY("Мастерство Невидимости", SkillType.ILLUSION, 7, "Улучшенная невидимость"),
        MIND_CONTROL("Контроль Разума", SkillType.ILLUSION, 17, "Контроль над мобами"),
        SHADOW_CLONE("Теневые Клоны", SkillType.ILLUSION, 27, "Создает ложные копии"),
        NIGHTMARE_WEAVER("Ткач Кошмаров", SkillType.ILLUSION, 37, "Наводит ужас на врагов"),

        // Enchantment abilities
        ITEM_ENHANCEMENT("Улучшение Предметов", SkillType.ENCHANTMENT, 6, "Улучшает характеристики предметов"),
        WEAPON_BLESSING("Благословение Оружия", SkillType.ENCHANTMENT, 16, "Оружие получает магические свойства"),
        ARMOR_INFUSION("Наполнение Брони", SkillType.ENCHANTMENT, 26, "Броня получает защитные чары"),
        LEGENDARY_CRAFT("Легендарный Крафт", SkillType.ENCHANTMENT, 36, "Создание легендарных предметов"),

        // Alchemy abilities
        POTION_MASTERY("Мастерство Зелий", SkillType.ALCHEMY, 9, "Улучшенные эффекты зелий"),
        TRANSMUTATION("Трансмутация", SkillType.ALCHEMY, 19, "Превращение материалов"),
        PHILOSOPHER_STONE("Философский Камень", SkillType.ALCHEMY, 29, "Создание золота из любых материалов"),
        ELIXIR_OF_LIFE("Эликсир Жизни", SkillType.ALCHEMY, 39, "Бессмертие на время");

        private final String name;
        private final SkillType skillType;
        private final int requiredLevel;
        private final String description;

        Ability(String name, SkillType skillType, int requiredLevel, String description) {
            this.name = name;
            this.skillType = skillType;
            this.requiredLevel = requiredLevel;
            this.description = description;
        }

        public String getName() { return name; }
        public SkillType getSkillType() { return skillType; }
        public int getRequiredLevel() { return requiredLevel; }
        public String getDescription() { return description; }
    }

    public static class PlayerLevel {
        private int level;
        private long experience;
        private int prestige;
        private long totalExperience;
        private int skillPoints;
        private long lastLogin;

        public PlayerLevel() {
            this.level = 1;
            this.experience = 0;
            this.prestige = 0;
            this.totalExperience = 0;
            this.skillPoints = 0;
            this.lastLogin = System.currentTimeMillis();
        }

        // Getters and setters
        public int getLevel() { return level; }
        public void setLevel(int level) { this.level = level; }
        public long getExperience() { return experience; }
        public void setExperience(long experience) { this.experience = experience; }
        public int getPrestige() { return prestige; }
        public void setPrestige(int prestige) { this.prestige = prestige; }
        public long getTotalExperience() { return totalExperience; }
        public void setTotalExperience(long totalExperience) { this.totalExperience = totalExperience; }
        public int getSkillPoints() { return skillPoints; }
        public void setSkillPoints(int skillPoints) { this.skillPoints = skillPoints; }
        public long getLastLogin() { return lastLogin; }
        public void setLastLogin(long lastLogin) { this.lastLogin = lastLogin; }
    }

    public void addExperience(Player player, long amount, String source) {
        UUID playerId = player.getUniqueId();
        PlayerLevel playerLevel = playerLevels.computeIfAbsent(playerId, k -> new PlayerLevel());

        long oldExp = playerLevel.getExperience();
        long newExp = oldExp + amount;
        playerLevel.setExperience(newExp);
        playerLevel.setTotalExperience(playerLevel.getTotalExperience() + amount);

        // Check for level up
        int oldLevel = playerLevel.getLevel();
        int newLevel = calculateLevel(newExp);

        if (newLevel > oldLevel) {
            levelUp(player, oldLevel, newLevel);
        }

        // Show experience gain
        if (amount > 0) {
            player.sendMessage("§e+" + amount + " опыта §7(" + source + ")");
            player.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, player.getLocation().add(0, 2, 0), 5, 0.5, 0.5, 0.5, 0);
        }
    }

    private void levelUp(Player player, int oldLevel, int newLevel) {
        PlayerLevel playerLevel = playerLevels.get(player.getUniqueId());
        playerLevel.setLevel(newLevel);

        // Calculate skill points gained
        int skillPointsGained = (newLevel - oldLevel) * 2;
        playerLevel.setSkillPoints(playerLevel.getSkillPoints() + skillPointsGained);

        // Level up effects
        player.sendMessage("§6§l★ УРОВЕНЬ ПОВЫШЕН! ★");
        player.sendMessage("§eУровень: §a" + oldLevel + " §7→ §a" + newLevel);
        player.sendMessage("§eПолучено очков навыков: §b+" + skillPointsGained);
        player.sendMessage("§7Используй §e/skills §7чтобы потратить очки навыков!");

        // Epic level up effects
        player.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), 50, 2, 3, 2, 0.1);
        player.getWorld().playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.2f);

        // Lightning effect every 10 levels
        if (newLevel % 10 == 0) {
            player.getWorld().strikeLightningEffect(player.getLocation());
            plugin.getServer().broadcast(net.kyori.adventure.text.Component.text(
                "§6§l✦ " + player.getName() + " достиг " + newLevel + " уровня! ✦"
            ));
        }

        // Check for prestige milestone
        if (newLevel >= 100) {
            offerPrestige(player);
        }

        // Give rewards based on level milestones
        giveRewardsForLevel(player, newLevel);
    }

    public void upgradeSkill(Player player, SkillType skillType) {
        UUID playerId = player.getUniqueId();
        PlayerLevel playerLevel = playerLevels.get(playerId);

        if (playerLevel == null || playerLevel.getSkillPoints() <= 0) {
            player.sendMessage("§cНедостаточно очков навыков!");
            return;
        }

        Map<SkillType, Integer> skills = playerSkills.computeIfAbsent(playerId, k -> new HashMap<>());
        int currentLevel = skills.getOrDefault(skillType, 0);
        int maxSkillLevel = 50;

        if (currentLevel >= maxSkillLevel) {
            player.sendMessage("§cНавык уже максимального уровня!");
            return;
        }

        // Upgrade skill
        skills.put(skillType, currentLevel + 1);
        playerLevel.setSkillPoints(playerLevel.getSkillPoints() - 1);

        player.sendMessage("§a✓ Навык улучшен!");
        player.sendMessage("§e" + skillType.getName() + " §7→ §aУровень " + (currentLevel + 1));
        player.getWorld().spawnParticle(Particle.ENCHANT, player.getLocation().add(0, 2, 0), 20, 1, 1, 1, 0.3);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.5f);

        // Check for ability unlocks
        checkAbilityUnlocks(player, skillType, currentLevel + 1);
        saveLevelData();
    }

    private void checkAbilityUnlocks(Player player, SkillType skillType, int skillLevel) {
        UUID playerId = player.getUniqueId();
        Set<Ability> unlockedAbils = unlockedAbilities.computeIfAbsent(playerId, k -> new HashSet<>());

        for (Ability ability : Ability.values()) {
            if (ability.getSkillType() == skillType &&
                ability.getRequiredLevel() == skillLevel &&
                !unlockedAbils.contains(ability)) {

                unlockedAbils.add(ability);
                player.sendMessage("§6§l🎉 СПОСОБНОСТЬ РАЗБЛОКИРОВАНА!");
                player.sendMessage("§e" + ability.getName());
                player.sendMessage("§7" + ability.getDescription());

                player.getWorld().spawnParticle(Particle.FIREWORK, player.getLocation().add(0, 2, 0), 30, 1, 2, 1, 0.2);
                player.getWorld().playSound(player.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_BLAST, 1.0f, 1.8f);
            }
        }
    }

    public void prestige(Player player) {
        UUID playerId = player.getUniqueId();
        PlayerLevel playerLevel = playerLevels.get(playerId);

        if (playerLevel == null || playerLevel.getLevel() < 100) {
            player.sendMessage("§cДля престижа нужен 100 уровень!");
            return;
        }

        // Prestige bonuses
        int newPrestige = playerLevel.getPrestige() + 1;
        playerLevel.setPrestige(newPrestige);
        playerLevel.setLevel(1);
        playerLevel.setExperience(0);
        playerLevel.setSkillPoints(newPrestige * 10); // Bonus skill points

        // Reset skills but keep some bonuses
        Map<SkillType, Integer> skills = playerSkills.get(playerId);
        if (skills != null) {
            // Keep 25% of skill levels
            skills.replaceAll((skill, level) -> level / 4);
        }

        player.sendMessage("§5§l★ ПРЕСТИЖ ДОСТИГНУТ! ★");
        player.sendMessage("§dПрестиж: §a" + newPrestige);
        player.sendMessage("§dБонусные очки навыков: §b+" + (newPrestige * 10));
        player.sendMessage("§7Вы сохранили 25% уровней навыков!");

        // Epic prestige effects
        for (int i = 0; i < 5; i++) {
            new BukkitRunnable() {
                @Override
                public void run() {
                    player.getWorld().strikeLightningEffect(player.getLocation());
                    player.getWorld().spawnParticle(Particle.DRAGON_BREATH, player.getLocation(), 100, 3, 4, 3, 0.3);
                }
            }.runTaskLater(plugin, i * 10L);
        }

        plugin.getServer().broadcast(net.kyori.adventure.text.Component.text(
            "§5§l🌟 " + player.getName() + " достиг " + newPrestige + " престижа! 🌟"
        ));

        saveLevelData();
    }

    private void offerPrestige(Player player) {
        player.sendMessage("§5§l=== ПРЕСТИЖ ДОСТУПЕН ===");
        player.sendMessage("§dВы достигли 100 уровня!");
        player.sendMessage("§dПрестиж даст вам:");
        player.sendMessage("§7• Перезапуск с 1 уровня");
        player.sendMessage("§7• Сохранение 25% навыков");
        player.sendMessage("§7• Бонусные очки навыков");
        player.sendMessage("§7• Эксклюзивные награды");
        player.sendMessage("§eИспользуй §6/prestige §eдля престижа!");
    }

    private void giveRewardsForLevel(Player player, int level) {
        // Staff rewards (handled by EnergyManager)
        if (plugin.getStaffManager() != null) {
            switch (level) {
                case 1:
                    plugin.getStaffManager().giveStaff(player, StaffManager.StaffType.APPRENTICE);
                    break;
                case 10:
                    plugin.getStaffManager().giveStaff(player, StaffManager.StaffType.WIZARD);
                    break;
                case 25:
                    plugin.getStaffManager().giveStaff(player, StaffManager.StaffType.ARCHMAGE);
                    break;
                case 50:
                    plugin.getStaffManager().giveStaff(player, StaffManager.StaffType.GRANDMASTER);
                    break;
                case 100:
                    plugin.getStaffManager().giveStaff(player, StaffManager.StaffType.CELESTIAL);
                    break;
            }
        }

        // Additional rewards
        if (level % 25 == 0) {
            // Give legendary items every 25 levels
            giveRewardItems(player, level);
        }
    }

    private void giveRewardItems(Player player, int level) {
        List<ItemStack> rewards = new ArrayList<>();

        if (level == 25) {
            rewards.add(createRewardItem(Material.DIAMOND_SWORD, "§6Клинок Чемпиона",
                Arrays.asList("§7Урон: §c+5", "§7Награда за 25 уровень")));
        } else if (level == 50) {
            rewards.add(createRewardItem(Material.NETHERITE_CHESTPLATE, "§5Доспехи Героя",
                Arrays.asList("§7Защита: §9+8", "§7Награда за 50 уровень")));
        } else if (level == 75) {
            rewards.add(createRewardItem(Material.ELYTRA, "§eКрылья Легенды",
                Arrays.asList("§7Полет без ограничений", "§7Награда за 75 уровень")));
        } else if (level == 100) {
            rewards.add(createRewardItem(Material.NETHER_STAR, "§bЗвезда Мастера",
                Arrays.asList("§7Мистический артефакт", "§7Открывает престиж")));
        }

        for (ItemStack reward : rewards) {
            player.getInventory().addItem(reward);
            player.sendMessage("§6§l✨ Получена награда за уровень!");
        }
    }

    private ItemStack createRewardItem(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private int calculateLevel(long experience) {
        // Progressive level calculation
        // Level 1-50: 1000 exp per level
        // Level 51-100: 2000 exp per level
        // Level 100+: 5000 exp per level

        if (experience < 50000) { // Levels 1-50
            return Math.max(1, (int) (experience / 1000) + 1);
        } else if (experience < 150000) { // Levels 51-100
            return 50 + (int) ((experience - 50000) / 2000) + 1;
        } else { // Level 100+
            return 100 + (int) ((experience - 150000) / 5000) + 1;
        }
    }

    private void startPrestigeResetTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                // Weekly prestige bonuses
                for (UUID playerId : playerLevels.keySet()) {
                    PlayerLevel level = playerLevels.get(playerId);
                    if (level.getPrestige() > 0) {
                        Player player = plugin.getServer().getPlayer(playerId);
                        if (player != null && player.isOnline()) {
                            int bonusPoints = level.getPrestige();
                            level.setSkillPoints(level.getSkillPoints() + bonusPoints);
                            player.sendMessage("§5§l[ПРЕСТИЖ] §dЕженедельный бонус: +" + bonusPoints + " очков навыков!");
                        }
                    }
                }
            }
        }.runTaskTimer(plugin, 20L * 60 * 60 * 24 * 7, 20L * 60 * 60 * 24 * 7); // Weekly
    }

    // Data management methods
    private void loadLevelData() {
        if (!levelDataFile.exists()) {
            plugin.getDataFolder().mkdirs();
            try {
                levelDataFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().warning("Could not create level data file: " + e.getMessage());
                return;
            }
        }

        levelConfig = YamlConfiguration.loadConfiguration(levelDataFile);

        if (levelConfig.contains("players")) {
            for (String uuidString : levelConfig.getConfigurationSection("players").getKeys(false)) {
                try {
                    UUID uuid = UUID.fromString(uuidString);
                    PlayerLevel level = new PlayerLevel();

                    level.setLevel(levelConfig.getInt("players." + uuidString + ".level", 1));
                    level.setExperience(levelConfig.getLong("players." + uuidString + ".experience", 0));
                    level.setPrestige(levelConfig.getInt("players." + uuidString + ".prestige", 0));
                    level.setTotalExperience(levelConfig.getLong("players." + uuidString + ".totalExp", 0));
                    level.setSkillPoints(levelConfig.getInt("players." + uuidString + ".skillPoints", 0));
                    level.setLastLogin(levelConfig.getLong("players." + uuidString + ".lastLogin", System.currentTimeMillis()));

                    playerLevels.put(uuid, level);

                    // Load skills
                    Map<SkillType, Integer> skills = new HashMap<>();
                    if (levelConfig.contains("players." + uuidString + ".skills")) {
                        for (String skillName : levelConfig.getConfigurationSection("players." + uuidString + ".skills").getKeys(false)) {
                            try {
                                SkillType skillType = SkillType.valueOf(skillName);
                                int skillLevel = levelConfig.getInt("players." + uuidString + ".skills." + skillName);
                                skills.put(skillType, skillLevel);
                            } catch (IllegalArgumentException ignored) {}
                        }
                    }
                    playerSkills.put(uuid, skills);

                    // Load abilities
                    Set<Ability> abilities = new HashSet<>();
                    if (levelConfig.contains("players." + uuidString + ".abilities")) {
                        for (String abilityName : levelConfig.getStringList("players." + uuidString + ".abilities")) {
                            try {
                                Ability ability = Ability.valueOf(abilityName);
                                abilities.add(ability);
                            } catch (IllegalArgumentException ignored) {}
                        }
                    }
                    unlockedAbilities.put(uuid, abilities);

                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Invalid UUID in level data: " + uuidString);
                }
            }
        }

        plugin.getLogger().info("Loaded level data for " + playerLevels.size() + " players");
    }

    public void saveLevelData() {
        try {
            levelConfig = new YamlConfiguration();

            for (Map.Entry<UUID, PlayerLevel> entry : playerLevels.entrySet()) {
                String uuidString = entry.getKey().toString();
                PlayerLevel level = entry.getValue();

                levelConfig.set("players." + uuidString + ".level", level.getLevel());
                levelConfig.set("players." + uuidString + ".experience", level.getExperience());
                levelConfig.set("players." + uuidString + ".prestige", level.getPrestige());
                levelConfig.set("players." + uuidString + ".totalExp", level.getTotalExperience());
                levelConfig.set("players." + uuidString + ".skillPoints", level.getSkillPoints());
                levelConfig.set("players." + uuidString + ".lastLogin", level.getLastLogin());

                // Save skills
                Map<SkillType, Integer> skills = playerSkills.get(entry.getKey());
                if (skills != null) {
                    for (Map.Entry<SkillType, Integer> skillEntry : skills.entrySet()) {
                        levelConfig.set("players." + uuidString + ".skills." + skillEntry.getKey().name(), skillEntry.getValue());
                    }
                }

                // Save abilities
                Set<Ability> abilities = unlockedAbilities.get(entry.getKey());
                if (abilities != null) {
                    List<String> abilityNames = new ArrayList<>();
                    for (Ability ability : abilities) {
                        abilityNames.add(ability.name());
                    }
                    levelConfig.set("players." + uuidString + ".abilities", abilityNames);
                }
            }

            levelConfig.save(levelDataFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save level data: " + e.getMessage());
        }
    }

    // Getters
    public PlayerLevel getPlayerLevel(Player player) {
        return playerLevels.computeIfAbsent(player.getUniqueId(), k -> new PlayerLevel());
    }

    public Map<SkillType, Integer> getPlayerSkills(Player player) {
        return playerSkills.computeIfAbsent(player.getUniqueId(), k -> new HashMap<>());
    }

    public Set<Ability> getUnlockedAbilities(Player player) {
        return unlockedAbilities.computeIfAbsent(player.getUniqueId(), k -> new HashSet<>());
    }

    public void onPlayerJoin(Player player) {
        PlayerLevel level = getPlayerLevel(player);
        level.setLastLogin(System.currentTimeMillis());
    }

    public void onPlayerQuit(Player player) {
        saveLevelData();
    }

    public String getPlayerInfo(Player player) {
        PlayerLevel level = getPlayerLevel(player);
        Map<SkillType, Integer> skills = getPlayerSkills(player);
        Set<Ability> abilities = getUnlockedAbilities(player);

        StringBuilder info = new StringBuilder("§6§l=== ПРОФИЛЬ МАГА ===\n");
        info.append("§eУровень: §a").append(level.getLevel()).append("\n");
        info.append("§eОпыт: §b").append(level.getExperience()).append("\n");
        info.append("§eПрестиж: §d").append(level.getPrestige()).append("\n");
        info.append("§eОчки навыков: §c").append(level.getSkillPoints()).append("\n\n");

        info.append("§6Навыки:\n");
        for (SkillType skillType : SkillType.values()) {
            int skillLevel = skills.getOrDefault(skillType, 0);
            info.append("§e").append(skillType.getName()).append(": §a").append(skillLevel).append("/50\n");
        }

        info.append("\n§6Разблокированные способности: §a").append(abilities.size());

        return info.toString();
    }
}
