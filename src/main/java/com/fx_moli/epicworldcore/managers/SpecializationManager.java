package com.fx_moli.epicworldcore.managers;

import com.fx_moli.epicworldcore.EpicWorldCore;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class SpecializationManager {
    private final EpicWorldCore plugin;
    private final Map<UUID, PlayerSpecialization> playerSpecializations;
    private final Map<UUID, Map<String, Integer>> playerTalents;
    private final File dataFile;
    private FileConfiguration dataConfig;

    public SpecializationManager(EpicWorldCore plugin) {
        this.plugin = plugin;
        this.playerSpecializations = new HashMap<>();
        this.playerTalents = new HashMap<>();
        this.dataFile = new File(plugin.getDataFolder(), "specializations.yml");
        loadSpecializationData();
    }

    public enum Specialization {
        FIRE("Огненная магия", ChatColor.RED, Material.MAGMA_BLOCK,
             Arrays.asList("fireball", "meteor", "phoenix"),
             "§cМастер огня и разрушения"),

        ICE("Ледяная магия", ChatColor.AQUA, Material.PACKED_ICE,
            Arrays.asList("frostnova", "shield", "gravitywell"),
            "§bПовелитель холода и контроля"),

        TIME("Магия времени", ChatColor.LIGHT_PURPLE, Material.CLOCK,
             Arrays.asList("timewarp", "teleport", "winddash"),
             "§dВластелин времени и пространства"),

        DARKNESS("Темная магия", ChatColor.DARK_PURPLE, Material.OBSIDIAN,
                 Arrays.asList("voidstrike", "summonwolf", "chainlightning"),
                 "§5Повелитель тьмы и хаоса");

        private final String name;
        private final ChatColor color;
        private final Material icon;
        private final List<String> bonusSpells;
        private final String description;

        Specialization(String name, ChatColor color, Material icon, List<String> bonusSpells, String description) {
            this.name = name;
            this.color = color;
            this.icon = icon;
            this.bonusSpells = new ArrayList<>(bonusSpells);
            this.description = description;
        }

        public String getName() { return name; }
        public ChatColor getColor() { return color; }
        public Material getIcon() { return icon; }
        public List<String> getBonusSpells() { return bonusSpells; }
        public String getDescription() { return description; }
    }

    public enum Talent {
        // Огненные таланты
        FIRE_MASTERY("Мастерство огня", "Огненные заклинания на 25% сильнее", 3),
        FIRE_SHIELD("Огненный щит", "Поджигает атакующих врагов", 1),
        INFERNO("Инферно", "Огненные заклинания поджигают область", 2),

        // Ледяные таланты
        ICE_MASTERY("Мастерство льда", "Ледяные заклинания на 25% сильнее", 3),
        FROST_ARMOR("Ледяная броня", "Замедляет атакующих врагов", 1),
        DEEP_FREEZE("Глубокая заморозка", "Шанс полностью заморозить врага", 2),

        // Временные таланты
        TIME_MASTERY("Мастерство времени", "Заклинания времени на 25% сильнее", 3),
        TIME_SHIELD("Временной щит", "Шанс избежать урона", 1),
        CHRONOSTASIS("Хроностазис", "Периодически останавливает время", 2),

        // Темные таланты
        DARK_MASTERY("Мастерство тьмы", "Темные заклинания на 25% сильнее", 3),
        DARK_SHIELD("Темный щит", "Поглощает часть урона как энергию", 1),
        VOID_WALKER("Путник Пустоты", "Невидимость при низком здоровье", 2);

        private final String name;
        private final String description;
        private final int maxLevel;

        Talent(String name, String description, int maxLevel) {
            this.name = name;
            this.description = description;
            this.maxLevel = maxLevel;
        }

        public String getName() { return name; }
        public String getDescription() { return description; }
        public int getMaxLevel() { return maxLevel; }
    }

    public static class PlayerSpecialization {
        private Specialization specialization;
        private int level;
        private int experience;
        private int talentPoints;

        public PlayerSpecialization(Specialization specialization) {
            this.specialization = specialization;
            this.level = 1;
            this.experience = 0;
            this.talentPoints = 1;
        }

        // Геттеры и сеттеры
        public Specialization getSpecialization() { return specialization; }
        public int getLevel() { return level; }
        public int getExperience() { return experience; }
        public int getTalentPoints() { return talentPoints; }

        public void setLevel(int level) { this.level = level; }
        public void setExperience(int experience) { this.experience = experience; }
        public void setTalentPoints(int talentPoints) { this.talentPoints = talentPoints; }
    }

    public boolean hasSpecialization(Player player) {
        return playerSpecializations.containsKey(player.getUniqueId());
    }

    public PlayerSpecialization getPlayerSpecialization(Player player) {
        return playerSpecializations.get(player.getUniqueId());
    }

    public void setSpecialization(Player player, Specialization specialization) {
        UUID playerId = player.getUniqueId();
        PlayerSpecialization playerSpec = new PlayerSpecialization(specialization);
        playerSpecializations.put(playerId, playerSpec);
        playerTalents.put(playerId, new HashMap<>());

        player.sendMessage("§6§l[СПЕЦИАЛИЗАЦИЯ] §eВы выбрали специализацию: " +
                          specialization.getColor() + specialization.getName());
        player.sendMessage(specialization.getDescription());

        // Визуальные эффекты
        Particle particle = getSpecializationParticle(specialization);
        player.getWorld().spawnParticle(particle, player.getLocation().add(0, 2, 0), 50, 1, 2, 1, 0.1);
        player.getWorld().playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.2f);

        saveSpecializationData();
    }

    public void addSpecializationExp(Player player, int amount) {
        UUID playerId = player.getUniqueId();
        PlayerSpecialization spec = playerSpecializations.get(playerId);
        if (spec == null) return;

        int currentExp = spec.getExperience();
        int currentLevel = spec.getLevel();
        int newExp = currentExp + amount;

        int expRequired = getExpRequiredForLevel(currentLevel);

        if (newExp >= expRequired && currentLevel < 50) {
            // Повышение уровня специализации
            int newLevel = currentLevel + 1;
            spec.setLevel(newLevel);
            spec.setExperience(newExp - expRequired);
            spec.setTalentPoints(spec.getTalentPoints() + 1);

            player.sendMessage("§6§l[СПЕЦИАЛИЗАЦИЯ] §eУровень специализации повышен: §a" + newLevel);
            player.sendMessage("§7Получена очка таланта: §b" + spec.getTalentPoints());

            // Эффекты повышения уровня
            Particle particle = getSpecializationParticle(spec.getSpecialization());
            player.getWorld().spawnParticle(particle, player.getLocation().add(0, 2, 0), 30, 1, 2, 1, 0.1);
            player.getWorld().playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
        } else {
            spec.setExperience(newExp);
        }
    }

    public boolean upgradeTalent(Player player, Talent talent) {
        UUID playerId = player.getUniqueId();
        PlayerSpecialization spec = playerSpecializations.get(playerId);
        if (spec == null) {
            player.sendMessage("§cУ вас нет специализации!");
            return false;
        }

        if (spec.getTalentPoints() <= 0) {
            player.sendMessage("§cНедостаточно очков таланта!");
            return false;
        }

        // Проверка совместимости таланта со специализацией
        if (!isTalentCompatible(spec.getSpecialization(), talent)) {
            player.sendMessage("§cЭтот талант недоступен для вашей специализации!");
            return false;
        }

        Map<String, Integer> talents = playerTalents.get(playerId);
        int currentLevel = talents.getOrDefault(talent.name(), 0);

        if (currentLevel >= talent.getMaxLevel()) {
            player.sendMessage("§cТалант уже максимального уровня!");
            return false;
        }

        talents.put(talent.name(), currentLevel + 1);
        spec.setTalentPoints(spec.getTalentPoints() - 1);

        player.sendMessage("§6§l[ТАЛАНТ] §eУлучшен талант: §a" + talent.getName() +
                          " §7(Уровень " + (currentLevel + 1) + "/" + talent.getMaxLevel() + ")");
        player.sendMessage("§7" + talent.getDescription());

        // Визуальные эффекты
        Particle particle = getSpecializationParticle(spec.getSpecialization());
        player.getWorld().spawnParticle(particle, player.getLocation().add(0, 1.5, 0), 20, 0.5, 0.5, 0.5, 0.1);
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 1.5f);

        saveSpecializationData();
        return true;
    }

    public int getTalentLevel(Player player, Talent talent) {
        UUID playerId = player.getUniqueId();
        Map<String, Integer> talents = playerTalents.get(playerId);
        if (talents == null) return 0;
        return talents.getOrDefault(talent.name(), 0);
    }

    public double getSpellDamageMultiplier(Player player, String spell) {
        PlayerSpecialization spec = getPlayerSpecialization(player);
        if (spec == null) return 1.0;

        double multiplier = 1.0;

        // Бонус от специализации
        if (spec.getSpecialization().getBonusSpells().contains(spell)) {
            multiplier += 0.2; // 20% бонус к урону
        }

        // Бонус от талантов мастерства
        Talent masteryTalent = getMasteryTalent(spec.getSpecialization());
        if (masteryTalent != null) {
            int masteryLevel = getTalentLevel(player, masteryTalent);
            multiplier += masteryLevel * 0.25; // 25% за уровень мастерства
        }

        return multiplier;
    }

    public void applySpecializationPassives(Player player) {
        PlayerSpecialization spec = getPlayerSpecialization(player);
        if (spec == null) return;

        // Применение пассивных эффектов талантов
        applyTalentPassives(player, spec.getSpecialization());

        // Частицы специализации каждые 3 секунды
        if (System.currentTimeMillis() % 3000 < 100) {
            Particle particle = getSpecializationParticle(spec.getSpecialization());
            player.getWorld().spawnParticle(particle, player.getLocation().add(0, 2.5, 0), 3, 0.3, 0.3, 0.3, 0.01);
        }
    }

    private void applyTalentPassives(Player player, Specialization spec) {
        UUID playerId = player.getUniqueId();
        Map<String, Integer> talents = playerTalents.get(playerId);
        if (talents == null) return;

        // Щиты специализации
        if (spec == Specialization.FIRE && talents.getOrDefault("FIRE_SHIELD", 0) > 0) {
            // Огненный щит - обрабатывается в событиях урона
        }

        if (spec == Specialization.ICE && talents.getOrDefault("FROST_ARMOR", 0) > 0) {
            // Ледяная броня - обрабатывается в событиях урона
        }

        if (spec == Specialization.TIME && talents.getOrDefault("TIME_SHIELD", 0) > 0) {
            // Временной щит - шанс избежать урона
        }

        if (spec == Specialization.DARKNESS && talents.getOrDefault("DARK_SHIELD", 0) > 0) {
            // Темный щит - поглощение урона как энергия
        }

        // Путник Пустоты - невидимость при низком здоровье
        if (spec == Specialization.DARKNESS && talents.getOrDefault("VOID_WALKER", 0) > 0) {
            if (player.getHealth() <= player.getMaxHealth() * 0.3) {
                player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 60, 0), true);
            }
        }
    }

    public String getSpecializationInfo(Player player) {
        PlayerSpecialization spec = getPlayerSpecialization(player);
        if (spec == null) {
            return "§cУ вас нет специализации! Используйте §e/spec choose§c для выбора.";
        }

        StringBuilder info = new StringBuilder();
        info.append("§6§l=== СПЕЦИАЛИЗАЦИЯ ===\n");
        info.append(spec.getSpecialization().getColor()).append("§l").append(spec.getSpecialization().getName()).append("\n");
        info.append("§7").append(spec.getSpecialization().getDescription()).append("\n");
        info.append("§7Уровень: §e").append(spec.getLevel()).append("/50\n");
        info.append("§7Опыт: §b").append(spec.getExperience()).append("/").append(getExpRequiredForLevel(spec.getLevel())).append("\n");
        info.append("§7Очки таланта: §a").append(spec.getTalentPoints()).append("\n\n");

        info.append("§6Бонусные заклинания:\n");
        for (String spell : spec.getSpecialization().getBonusSpells()) {
            info.append("  §e• ").append(getSpellDisplayName(spell)).append(" §7(+20% урон)\n");
        }

        return info.toString();
    }

    public String getTalentsInfo(Player player) {
        PlayerSpecialization spec = getPlayerSpecialization(player);
        if (spec == null) {
            return "§cУ вас нет специализации!";
        }

        UUID playerId = player.getUniqueId();
        Map<String, Integer> talents = playerTalents.get(playerId);

        StringBuilder info = new StringBuilder();
        info.append("§6§l=== ТАЛАНТЫ ===\n");
        info.append("§7Доступные очки: §a").append(spec.getTalentPoints()).append("\n\n");

        // Показать доступные таланты для специализации
        for (Talent talent : getAvailableTalents(spec.getSpecialization())) {
            int currentLevel = talents != null ? talents.getOrDefault(talent.name(), 0) : 0;
            info.append("§e").append(talent.getName()).append(" §7(").append(currentLevel).append("/").append(talent.getMaxLevel()).append(")\n");
            info.append("  §7").append(talent.getDescription()).append("\n");
        }

        return info.toString();
    }

    private List<Talent> getAvailableTalents(Specialization spec) {
        List<Talent> talents = new ArrayList<>();
        switch (spec) {
            case FIRE:
                talents.add(Talent.FIRE_MASTERY);
                talents.add(Talent.FIRE_SHIELD);
                talents.add(Talent.INFERNO);
                break;
            case ICE:
                talents.add(Talent.ICE_MASTERY);
                talents.add(Talent.FROST_ARMOR);
                talents.add(Talent.DEEP_FREEZE);
                break;
            case TIME:
                talents.add(Talent.TIME_MASTERY);
                talents.add(Talent.TIME_SHIELD);
                talents.add(Talent.CHRONOSTASIS);
                break;
            case DARKNESS:
                talents.add(Talent.DARK_MASTERY);
                talents.add(Talent.DARK_SHIELD);
                talents.add(Talent.VOID_WALKER);
                break;
        }
        return talents;
    }

    private boolean isTalentCompatible(Specialization spec, Talent talent) {
        return getAvailableTalents(spec).contains(talent);
    }

    private Talent getMasteryTalent(Specialization spec) {
        switch (spec) {
            case FIRE: return Talent.FIRE_MASTERY;
            case ICE: return Talent.ICE_MASTERY;
            case TIME: return Talent.TIME_MASTERY;
            case DARKNESS: return Talent.DARK_MASTERY;
            default: return null;
        }
    }

    private Particle getSpecializationParticle(Specialization spec) {
        switch (spec) {
            case FIRE: return Particle.FLAME;
            case ICE: return Particle.SNOWFLAKE;
            case TIME: return Particle.PORTAL;
            case DARKNESS: return Particle.SMOKE;
            default: return Particle.ENCHANT;
        }
    }

    private int getExpRequiredForLevel(int level) {
        return level * 150 + (level * level * 10);
    }

    private String getSpellDisplayName(String spell) {
        // Интеграция с MagicManager для получения отображаемого имени
        switch (spell.toLowerCase()) {
            case "fireball": return "Огненный шар";
            case "meteor": return "Метеор";
            case "phoenix": return "Феникс";
            case "frostnova": return "Ледяная волна";
            case "shield": return "Магический щит";
            case "gravitywell": return "Гравитационная воронка";
            case "timewarp": return "Искажение времени";
            case "teleport": return "Телепортация";
            case "winddash": return "Ветряной рывок";
            case "voidstrike": return "Удар Пустоты";
            case "summonwolf": return "Призыв волка";
            case "chainlightning": return "Цепная молния";
            default: return spell;
        }
    }

    public void resetSpecialization(Player player) {
        UUID playerId = player.getUniqueId();
        playerSpecializations.remove(playerId);
        playerTalents.remove(playerId);

        player.sendMessage("§6§l[СПЕЦИАЛИЗАЦИЯ] §cВаша специализация сброшена!");
        saveSpecializationData();
    }

    private void loadSpecializationData() {
        if (!dataFile.exists()) {
            plugin.getDataFolder().mkdirs();
            try {
                dataFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().warning("Could not create specializations file: " + e.getMessage());
                return;
            }
        }

        dataConfig = YamlConfiguration.loadConfiguration(dataFile);

        if (dataConfig.contains("players")) {
            for (String uuidString : dataConfig.getConfigurationSection("players").getKeys(false)) {
                try {
                    UUID uuid = UUID.fromString(uuidString);
                    String specName = dataConfig.getString("players." + uuidString + ".specialization");
                    if (specName != null) {
                        Specialization spec = Specialization.valueOf(specName);
                        PlayerSpecialization playerSpec = new PlayerSpecialization(spec);
                        playerSpec.setLevel(dataConfig.getInt("players." + uuidString + ".level", 1));
                        playerSpec.setExperience(dataConfig.getInt("players." + uuidString + ".experience", 0));
                        playerSpec.setTalentPoints(dataConfig.getInt("players." + uuidString + ".talent_points", 1));

                        playerSpecializations.put(uuid, playerSpec);

                        // Загрузка талантов
                        Map<String, Integer> talents = new HashMap<>();
                        if (dataConfig.contains("players." + uuidString + ".talents")) {
                            for (String talentName : dataConfig.getConfigurationSection("players." + uuidString + ".talents").getKeys(false)) {
                                int level = dataConfig.getInt("players." + uuidString + ".talents." + talentName);
                                talents.put(talentName, level);
                            }
                        }
                        playerTalents.put(uuid, talents);
                    }
                } catch (Exception e) {
                    plugin.getLogger().warning("Error loading specialization for " + uuidString + ": " + e.getMessage());
                }
            }
        }

        plugin.getLogger().info("Loaded specialization data for " + playerSpecializations.size() + " players");
    }

    public void saveSpecializationData() {
        try {
            dataConfig = new YamlConfiguration();

            for (Map.Entry<UUID, PlayerSpecialization> entry : playerSpecializations.entrySet()) {
                String uuidString = entry.getKey().toString();
                PlayerSpecialization spec = entry.getValue();

                dataConfig.set("players." + uuidString + ".specialization", spec.getSpecialization().name());
                dataConfig.set("players." + uuidString + ".level", spec.getLevel());
                dataConfig.set("players." + uuidString + ".experience", spec.getExperience());
                dataConfig.set("players." + uuidString + ".talent_points", spec.getTalentPoints());

                // Сохранение талантов
                Map<String, Integer> talents = playerTalents.get(entry.getKey());
                if (talents != null && !talents.isEmpty()) {
                    for (Map.Entry<String, Integer> talentEntry : talents.entrySet()) {
                        dataConfig.set("players." + uuidString + ".talents." + talentEntry.getKey(), talentEntry.getValue());
                    }
                }
            }

            dataConfig.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save specialization data: " + e.getMessage());
        }
    }

    public void onPlayerJoin(Player player) {
        // Применение пассивных эффектов при входе
        applySpecializationPassives(player);
    }
}
