package com.fx_moli.epicworldcore.managers;

import com.fx_moli.epicworldcore.EpicWorldCore;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class RitualManager {
    private final EpicWorldCore plugin;
    private final Map<UUID, List<StaffEnchantment>> playerStaffEnchantments;
    private final Map<Location, ActiveRitual> activeRituals;
    private final File dataFile;
    private FileConfiguration dataConfig;

    public RitualManager(EpicWorldCore plugin) {
        this.plugin = plugin;
        this.playerStaffEnchantments = new HashMap<>();
        this.activeRituals = new HashMap<>();
        this.dataFile = new File(plugin.getDataFolder(), "rituals.yml");
        loadRitualData();
        startRitualCheckTask();
    }

    public enum RitualType {
        STAFF_ENHANCEMENT("Усиление посоха",
                         new Material[]{Material.DIAMOND, Material.EMERALD, Material.NETHER_STAR},
                         300, "§6Усиливает магические свойства посоха"),

        ELEMENTAL_BINDING("Привязка стихии",
                         new Material[]{Material.MAGMA_BLOCK, Material.PACKED_ICE, Material.END_STONE, Material.OBSIDIAN},
                         450, "§5Привязывает посох к определенной стихии"),

        SOUL_INFUSION("Вливание души",
                     new Material[]{Material.SOUL_SAND, Material.SOUL_SOIL, Material.GHAST_TEAR, Material.WITHER_ROSE},
                     600, "§8Наделяет посох частичкой души мага"),

        ARCANE_RESONANCE("Магический резонанс",
                        new Material[]{Material.AMETHYST_BLOCK, Material.CRYING_OBSIDIAN, Material.BEACON, Material.CONDUIT},
                        750, "§dСоздает магический резонанс с окружающим миром");

        private final String name;
        private final Material[] requiredItems;
        private final int duration; // в секундах
        private final String description;

        RitualType(String name, Material[] requiredItems, int duration, String description) {
            this.name = name;
            this.requiredItems = requiredItems;
            this.duration = duration;
            this.description = description;
        }

        public String getName() { return name; }
        public Material[] getRequiredItems() { return requiredItems; }
        public int getDuration() { return duration; }
        public String getDescription() { return description; }
    }

    public enum StaffEnchantment {
        // Базовые чары
        EFFICIENCY("Эффективность", "Снижает затраты энергии на 15%", 3),
        POWER("Мощь", "Увеличивает урон заклинаний на 20%", 3),
        VELOCITY("Скорость", "Уменьшает кулдауны на 20%", 2),

        // Элементальные чары
        FLAME_CORE("Огненное ядро", "Огненные заклинания поджигают врагов", 1),
        FROST_CORE("Ледяное ядро", "Ледяные заклинания замедляют врагов", 1),
        VOID_CORE("Ядро пустоты", "Темные заклинания накладывают иссушение", 1),
        TIME_CORE("Временное ядро", "Заклинания времени ускоряют владельца", 1),

        // Душевные чары
        SOUL_DRAIN("Вытягивание души", "Восстанавливает энергию при убийстве", 2),
        SOUL_SHIELD("Душевный щит", "Поглощает часть урона", 2),
        SOUL_SIGHT("Душевное зрение", "Видит врагов сквозь стены", 1),

        // Резонансные чары
        MANA_OVERFLOW("Переизбыток маны", "Увеличивает максимальную энергию", 2),
        SPELL_ECHO("Эхо заклинаний", "Шанс повторить заклинание", 1),
        ARCANE_MASTERY("Мастерство магии", "Улучшает все магические эффекты", 1);

        private final String name;
        private final String description;
        private final int maxLevel;

        StaffEnchantment(String name, String description, int maxLevel) {
            this.name = name;
            this.description = description;
            this.maxLevel = maxLevel;
        }

        public String getName() { return name; }
        public String getDescription() { return description; }
        public int getMaxLevel() { return maxLevel; }
    }

    public static class ActiveRitual {
        private final RitualType type;
        private final Player caster;
        private final Location center;
        private final long startTime;
        private final ItemStack staff;
        private int progress;

        public ActiveRitual(RitualType type, Player caster, Location center, ItemStack staff) {
            this.type = type;
            this.caster = caster;
            this.center = center;
            this.staff = staff;
            this.startTime = System.currentTimeMillis();
            this.progress = 0;
        }

        // Геттеры
        public RitualType getType() { return type; }
        public Player getCaster() { return caster; }
        public Location getCenter() { return center; }
        public long getStartTime() { return startTime; }
        public ItemStack getStaff() { return staff; }
        public int getProgress() { return progress; }
        public void setProgress(int progress) { this.progress = progress; }

        public boolean isComplete() {
            return System.currentTimeMillis() - startTime >= type.getDuration() * 1000L;
        }
    }

    public boolean startRitual(Player player, RitualType type, Location center) {
        // Проверка, что у игрока есть посох
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        if (plugin.getStaffManager() == null || !plugin.getStaffManager().isStaff(mainHand)) {
            player.sendMessage("§cДля ритуала нужен магический посох в руке!");
            return false;
        }

        // Проверка материалов вокруг алтаря
        if (!checkRitualMaterials(center, type)) {
            player.sendMessage("§cНеправильная конфигурация алтаря для ритуала!");
            showRitualPattern(player, type);
            return false;
        }

        // Проверка энергии
        int energyCost = type.getDuration() / 10; // 1 энергия за 10 секунд
        if (!plugin.getEnergyManager().useEnergy(player, energyCost)) {
            player.sendMessage("§cНедостаточно энергии для ритуала! Требуется: " + energyCost);
            return false;
        }

        // Запуск ритуала
        ActiveRitual ritual = new ActiveRitual(type, player, center, mainHand.clone());
        activeRituals.put(center, ritual);

        player.sendMessage("§6§l[РИТУАЛ] §eНачат ритуал: " + type.getName());
        player.sendMessage("§7Длительность: §a" + type.getDuration() + " секунд");
        player.sendMessage("§7Не отходите далеко от алтаря!");

        // Начальные эффекты
        center.getWorld().playSound(center, Sound.BLOCK_BEACON_ACTIVATE, 1.0f, 0.8f);
        spawnRitualParticles(center, type, 0);

        return true;
    }

    private boolean checkRitualMaterials(Location center, RitualType type) {
        // Проверяем наличие нужных материалов в радиусе 3x3 вокруг центра
        Material[] required = type.getRequiredItems();
        Set<Material> found = new HashSet<>();

        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (x == 0 && z == 0) continue; // Пропускаем центр

                Location checkLoc = center.clone().add(x, 0, z);
                Material blockType = checkLoc.getBlock().getType();

                for (Material mat : required) {
                    if (blockType == mat) {
                        found.add(mat);
                    }
                }
            }
        }

        return found.size() >= required.length;
    }

    private void showRitualPattern(Player player, RitualType type) {
        player.sendMessage("§6Схема ритуала " + type.getName() + ":");
        player.sendMessage("§7Разместите вокруг алтаря (3x3):");

        Material[] required = type.getRequiredItems();
        for (Material mat : required) {
            player.sendMessage("  §e• " + formatMaterialName(mat));
        }
    }

    private String formatMaterialName(Material material) {
        return material.name().toLowerCase().replace('_', ' ');
    }

    private void spawnRitualParticles(Location center, RitualType type, int progress) {
        Particle particle;
        switch (type) {
            case STAFF_ENHANCEMENT:
                particle = Particle.ENCHANT;
                break;
            case ELEMENTAL_BINDING:
                particle = Particle.FLAME;
                break;
            case SOUL_INFUSION:
                particle = Particle.SOUL;
                break;
            case ARCANE_RESONANCE:
                particle = Particle.PORTAL;
                break;
            default:
                particle = Particle.MAGIC;
        }

        // Создаем магический круг из частиц
        for (int i = 0; i < 360; i += 15) {
            double radians = Math.toRadians(i);
            double x = Math.cos(radians) * (2 + Math.sin(progress * 0.1) * 0.5);
            double z = Math.sin(radians) * (2 + Math.sin(progress * 0.1) * 0.5);
            double y = 1 + Math.sin(progress * 0.2 + radians * 0.1) * 0.5;

            Location particleLoc = center.clone().add(x, y, z);
            center.getWorld().spawnParticle(particle, particleLoc, 1, 0, 0, 0, 0.01);
        }

        // Столб частиц в центре
        for (int y = 0; y < 5; y++) {
            center.getWorld().spawnParticle(particle, center.clone().add(0, y, 0), 2, 0.1, 0.1, 0.1, 0.01);
        }
    }

    public void completeRitual(ActiveRitual ritual) {
        Location center = ritual.getCenter();
        Player player = ritual.getCaster();

        // Удаляем из активных ритуалов
        activeRituals.remove(center);

        if (!player.isOnline()) {
            return;
        }

        // Применяем эффект ритуала
        applyRitualEffect(player, ritual);

        // Финальные эффекты
        center.getWorld().playSound(center, Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.2f);
        center.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, center.clone().add(0, 2, 0), 50, 1, 2, 1, 0.1);

        player.sendMessage("§6§l[РИТУАЛ] §aРитуал завершен успешно!");
    }

    private void applyRitualEffect(Player player, ActiveRitual ritual) {
        ItemStack staff = player.getInventory().getItemInMainHand();
        if (plugin.getStaffManager() == null || !plugin.getStaffManager().isStaff(staff)) {
            player.sendMessage("§cПосох должен быть в руке для применения эффекта!");
            return;
        }

        switch (ritual.getType()) {
            case STAFF_ENHANCEMENT:
                applyRandomEnchantment(player, staff, Arrays.asList(
                    StaffEnchantment.EFFICIENCY, StaffEnchantment.POWER, StaffEnchantment.VELOCITY
                ));
                break;

            case ELEMENTAL_BINDING:
                applyRandomEnchantment(player, staff, Arrays.asList(
                    StaffEnchantment.FLAME_CORE, StaffEnchantment.FROST_CORE,
                    StaffEnchantment.VOID_CORE, StaffEnchantment.TIME_CORE
                ));
                break;

            case SOUL_INFUSION:
                applyRandomEnchantment(player, staff, Arrays.asList(
                    StaffEnchantment.SOUL_DRAIN, StaffEnchantment.SOUL_SHIELD, StaffEnchantment.SOUL_SIGHT
                ));
                break;

            case ARCANE_RESONANCE:
                applyRandomEnchantment(player, staff, Arrays.asList(
                    StaffEnchantment.MANA_OVERFLOW, StaffEnchantment.SPELL_ECHO, StaffEnchantment.ARCANE_MASTERY
                ));
                break;
        }
    }

    private void applyRandomEnchantment(Player player, ItemStack staff, List<StaffEnchantment> possible) {
        StaffEnchantment chosen = possible.get(new Random().nextInt(possible.size()));
        addStaffEnchantment(player, staff, chosen);
    }

    public void addStaffEnchantment(Player player, ItemStack staff, StaffEnchantment enchantment) {
        UUID playerId = player.getUniqueId();

        // Получаем текущие чары игрока
        List<StaffEnchantment> currentEnchantments = playerStaffEnchantments.getOrDefault(playerId, new ArrayList<>());

        // Проверяем, есть ли уже такая чара
        boolean hasEnchantment = currentEnchantments.stream()
            .anyMatch(e -> e == enchantment);

        if (hasEnchantment && enchantment.getMaxLevel() == 1) {
            player.sendMessage("§cЭта чара уже применена к посоху!");
            return;
        }

        // Добавляем чару
        currentEnchantments.add(enchantment);
        playerStaffEnchantments.put(playerId, currentEnchantments);

        // Обновляем описание посоха
        updateStaffLore(staff, currentEnchantments);

        player.sendMessage("§6§l[ЧАРА] §eК посоху применена чара: §a" + enchantment.getName());
        player.sendMessage("§7" + enchantment.getDescription());

        // Эффекты
        player.getWorld().spawnParticle(Particle.ENCHANT, player.getLocation().add(0, 1.5, 0), 30, 0.5, 0.5, 0.5, 0.1);
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 1.5f);

        saveRitualData();
    }

    private void updateStaffLore(ItemStack staff, List<StaffEnchantment> enchantments) {
        ItemMeta meta = staff.getItemMeta();
        if (meta == null) return;

        List<String> lore = meta.getLore();
        if (lore == null) lore = new ArrayList<>();

        // Удаляем старые чары из лора
        lore.removeIf(line -> line.startsWith("§8[ЧАРА]"));

        // Добавляем чары
        if (!enchantments.isEmpty()) {
            lore.add("");
            lore.add("§8=== ЧАРЫ ===");

            // Группируем одинаковые чары
            Map<StaffEnchantment, Integer> enchantCounts = new HashMap<>();
            for (StaffEnchantment ench : enchantments) {
                enchantCounts.put(ench, enchantCounts.getOrDefault(ench, 0) + 1);
            }

            for (Map.Entry<StaffEnchantment, Integer> entry : enchantCounts.entrySet()) {
                StaffEnchantment ench = entry.getKey();
                int level = Math.min(entry.getValue(), ench.getMaxLevel());

                String levelStr = level > 1 ? " " + toRoman(level) : "";
                lore.add("§8[ЧАРА] §6" + ench.getName() + levelStr);
                lore.add("  §7" + ench.getDescription());
            }
        }

        meta.setLore(lore);
        staff.setItemMeta(meta);
    }

    private String toRoman(int number) {
        switch (number) {
            case 1: return "I";
            case 2: return "II";
            case 3: return "III";
            case 4: return "IV";
            case 5: return "V";
            default: return String.valueOf(number);
        }
    }

    public double getEnchantmentMultiplier(Player player, String type) {
        List<StaffEnchantment> enchantments = playerStaffEnchantments.getOrDefault(player.getUniqueId(), new ArrayList<>());
        double multiplier = 1.0;

        Map<StaffEnchantment, Integer> enchantCounts = new HashMap<>();
        for (StaffEnchantment ench : enchantments) {
            enchantCounts.put(ench, enchantCounts.getOrDefault(ench, 0) + 1);
        }

        for (Map.Entry<StaffEnchantment, Integer> entry : enchantCounts.entrySet()) {
            StaffEnchantment ench = entry.getKey();
            int level = Math.min(entry.getValue(), ench.getMaxLevel());

            switch (type.toLowerCase()) {
                case "energy":
                    if (ench == StaffEnchantment.EFFICIENCY) {
                        multiplier -= 0.15 * level; // Снижение затрат энергии
                    }
                    break;
                case "damage":
                    if (ench == StaffEnchantment.POWER) {
                        multiplier += 0.20 * level; // Увеличение урона
                    }
                    break;
                case "cooldown":
                    if (ench == StaffEnchantment.VELOCITY) {
                        multiplier -= 0.20 * level; // Снижение кулдаунов
                    }
                    break;
            }
        }

        return Math.max(0.1, multiplier); // Минимум 10% от оригинала
    }

    public boolean hasStaffEnchantment(Player player, StaffEnchantment enchantment) {
        List<StaffEnchantment> enchantments = playerStaffEnchantments.getOrDefault(player.getUniqueId(), new ArrayList<>());
        return enchantments.contains(enchantment);
    }

    public int getStaffEnchantmentLevel(Player player, StaffEnchantment enchantment) {
        List<StaffEnchantment> enchantments = playerStaffEnchantments.getOrDefault(player.getUniqueId(), new ArrayList<>());
        return (int) enchantments.stream().filter(e -> e == enchantment).count();
    }

    public void applyStaffPassives(Player player) {
        List<StaffEnchantment> enchantments = playerStaffEnchantments.getOrDefault(player.getUniqueId(), new ArrayList<>());

        for (StaffEnchantment ench : enchantments) {
            switch (ench) {
                case SOUL_SIGHT:
                    // Эффект свечения врагов
                    player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 100, 0), true);
                    break;
                case MANA_OVERFLOW:
                    // Увеличение максимальной энергии обрабатывается в EnergyManager
                    break;
                case TIME_CORE:
                    // Небольшое ускорение от временного ядра
                    if (System.currentTimeMillis() % 5000 < 100) { // Каждые 5 секунд
                        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 100, 0), true);
                    }
                    break;
            }
        }
    }

    private void startRitualCheckTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                List<Location> completed = new ArrayList<>();

                for (Map.Entry<Location, ActiveRitual> entry : activeRituals.entrySet()) {
                    ActiveRitual ritual = entry.getValue();
                    Location center = entry.getKey();

                    // Проверяем, завершен ли ритуал
                    if (ritual.isComplete()) {
                        completed.add(center);
                        completeRitual(ritual);
                        continue;
                    }

                    // Проверяем, что игрок рядом (в радиусе 10 блоков)
                    Player caster = ritual.getCaster();
                    if (!caster.isOnline() || caster.getLocation().distance(center) > 10) {
                        completed.add(center);
                        caster.sendMessage("§c§l[РИТУАЛ] §cРитуал прерван! Вы отошли слишком далеко.");
                        continue;
                    }

                    // Обновляем прогресс и эффекты
                    int progress = (int) ((System.currentTimeMillis() - ritual.getStartTime()) / 1000);
                    ritual.setProgress(progress);

                    // Показываем частицы каждые 2 секунды
                    if (progress % 2 == 0) {
                        spawnRitualParticles(center, ritual.getType(), progress);
                        center.getWorld().playSound(center, Sound.BLOCK_BEACON_AMBIENT, 0.3f, 1.0f + (progress * 0.01f));
                    }

                    // Показываем прогресс каждые 30 секунд
                    if (progress % 30 == 0 && progress > 0) {
                        int remaining = ritual.getType().getDuration() - progress;
                        caster.sendMessage("§6[РИТУАЛ] §7Осталось: §e" + remaining + " секунд");
                    }
                }

                // Удаляем завершенные ритуалы
                for (Location loc : completed) {
                    activeRituals.remove(loc);
                }
            }
        }.runTaskTimer(plugin, 20L, 20L); // Каждую секунду
    }

    public String getRitualInfo() {
        StringBuilder info = new StringBuilder();
        info.append("§6§l=== ДОСТУПНЫЕ РИТУАЛЫ ===\n");

        for (RitualType type : RitualType.values()) {
            info.append("§e").append(type.getName()).append("\n");
            info.append("  §7").append(type.getDescription()).append("\n");
            info.append("  §7Длительность: §a").append(type.getDuration()).append(" сек\n");
            info.append("  §7Необходимые блоки:\n");

            for (Material mat : type.getRequiredItems()) {
                info.append("    §e• ").append(formatMaterialName(mat)).append("\n");
            }
            info.append("\n");
        }

        return info.toString();
    }

    private void loadRitualData() {
        if (!dataFile.exists()) {
            plugin.getDataFolder().mkdirs();
            try {
                dataFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().warning("Could not create rituals file: " + e.getMessage());
                return;
            }
        }

        dataConfig = YamlConfiguration.loadConfiguration(dataFile);

        if (dataConfig.contains("players")) {
            for (String uuidString : dataConfig.getConfigurationSection("players").getKeys(false)) {
                try {
                    UUID uuid = UUID.fromString(uuidString);
                    List<StaffEnchantment> enchantments = new ArrayList<>();

                    if (dataConfig.contains("players." + uuidString + ".enchantments")) {
                        for (String enchName : dataConfig.getStringList("players." + uuidString + ".enchantments")) {
                            try {
                                StaffEnchantment ench = StaffEnchantment.valueOf(enchName);
                                enchantments.add(ench);
                            } catch (IllegalArgumentException e) {
                                // Игнорируем неизвестные чары
                            }
                        }
                    }

                    if (!enchantments.isEmpty()) {
                        playerStaffEnchantments.put(uuid, enchantments);
                    }
                } catch (Exception e) {
                    plugin.getLogger().warning("Error loading ritual data for " + uuidString + ": " + e.getMessage());
                }
            }
        }

        plugin.getLogger().info("Loaded ritual data for " + playerStaffEnchantments.size() + " players");
    }

    public void saveRitualData() {
        try {
            dataConfig = new YamlConfiguration();

            for (Map.Entry<UUID, List<StaffEnchantment>> entry : playerStaffEnchantments.entrySet()) {
                String uuidString = entry.getKey().toString();
                List<String> enchantNames = new ArrayList<>();

                for (StaffEnchantment ench : entry.getValue()) {
                    enchantNames.add(ench.name());
                }

                if (!enchantNames.isEmpty()) {
                    dataConfig.set("players." + uuidString + ".enchantments", enchantNames);
                }
            }

            dataConfig.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save ritual data: " + e.getMessage());
        }
    }

    public void cancelRitual(Player player) {
        Location toRemove = null;
        for (Map.Entry<Location, ActiveRitual> entry : activeRituals.entrySet()) {
            if (entry.getValue().getCaster().equals(player)) {
                toRemove = entry.getKey();
                break;
            }
        }

        if (toRemove != null) {
            activeRituals.remove(toRemove);
            player.sendMessage("§6§l[РИТУАЛ] §cРитуал отменен!");
        } else {
            player.sendMessage("§cУ вас нет активного ритуала!");
        }
    }

    public boolean hasActiveRitual(Player player) {
        return activeRituals.values().stream()
            .anyMatch(ritual -> ritual.getCaster().equals(player));
    }
}
