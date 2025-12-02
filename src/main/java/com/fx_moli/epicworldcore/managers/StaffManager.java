package com.fx_moli.epicworldcore.managers;

import com.fx_moli.epicworldcore.EpicWorldCore;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.ChatColor;

import java.util.*;

public class StaffManager {
    private final EpicWorldCore plugin;
    private final Map<UUID, StaffType> playerActiveStaff;
    private final Random random;

    public StaffManager(EpicWorldCore plugin) {
        this.plugin = plugin;
        this.playerActiveStaff = new HashMap<>();
        this.random = new Random();
    }

    public enum StaffType {
        APPRENTICE("Посох Ученика", Material.STICK, 1, 0.8,
                  "§7Базовый посох начинающего мага",
                  Arrays.asList("fireball", "heal"), 50, ChatColor.GRAY),

        WIZARD("Посох Волшебника", Material.BLAZE_ROD, 2, 0.7,
               "§bПосох опытного волшебника",
               Arrays.asList("fireball", "teleport", "heal", "shield"), 100, ChatColor.BLUE),


        ARCHMAGE("Посох Архимага", Material.END_ROD, 3, 0.6,

                 "§dПосох могущественного архимага",

                 Arrays.asList("fireball", "teleport", "heal", "shield", "lightning", "chainlightning", "frostnova"), 150, ChatColor.LIGHT_PURPLE),



        GRANDMASTER("Посох Великого Мастера", Material.TRIDENT, 4, 0.5,

                    "§6Легендарный посох великого мастера",

                    Arrays.asList("fireball", "teleport", "heal", "shield", "lightning", "chainlightning", "frostnova", "winddash", "meteor", "earthwall", "summonwolf", "gravitywell"), 200, ChatColor.GOLD),



        CELESTIAL("Небесный Посох", Material.MACE, 5, 0.4,

                  "§eMифический посох небесной силы",

                  Arrays.asList("fireball", "teleport", "heal", "shield", "lightning", "chainlightning", "frostnova", "winddash", "meteor", "earthwall", "summonwolf", "gravitywell", "timewarp", "voidstrike", "phoenix"), 250, ChatColor.YELLOW);


        private final String name;
        private final Material material;
        private final int tier;
        private final double energyMultiplier;
        private final String description;
        private final List<String> availableSpells;
        private final int unlockCost;
        private final ChatColor color;

        StaffType(String name, Material material, int tier, double energyMultiplier,
                 String description, List<String> availableSpells, int unlockCost, ChatColor color) {
            this.name = name;
            this.material = material;
            this.tier = tier;
            this.energyMultiplier = energyMultiplier;
            this.description = description;
            this.availableSpells = new ArrayList<>(availableSpells);
            this.unlockCost = unlockCost;
            this.color = color;
        }

        public String getName() { return name; }
        public Material getMaterial() { return material; }
        public int getTier() { return tier; }
        public double getEnergyMultiplier() { return energyMultiplier; }
        public String getDescription() { return description; }
        public List<String> getAvailableSpells() { return availableSpells; }
        public int getUnlockCost() { return unlockCost; }
        public ChatColor getColor() { return color; }
    }

    public ItemStack createStaff(StaffType type) {
        ItemStack staff = new ItemStack(type.getMaterial());
        ItemMeta meta = staff.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(type.getColor() + "§l" + type.getName());

            List<String> lore = new ArrayList<>();
            lore.add(type.getDescription());
            lore.add("§7Уровень: §e" + type.getTier());
            lore.add("§7Экономия энергии: §a" + (int)((1 - type.getEnergyMultiplier()) * 100) + "%");
            lore.add("§7Доступные заклинания: §b" + type.getAvailableSpells().size());
            lore.add("");
            lore.add("§6Заклинания:");
            for (String spell : type.getAvailableSpells()) {
                lore.add("  §e• " + getSpellDisplayName(spell));
            }
            lore.add("");
            lore.add("§8Магический посох FX_MOLI");
            lore.add("§8ПКМ - выбрать заклинание");
            lore.add("§8Shift + ПКМ - информация");

            meta.setLore(lore);

            // Добавляем свечение
            meta.addEnchant(Enchantment.UNBREAKING, type.getTier(), true);
            meta.addEnchant(Enchantment.MENDING, 1, true);

            staff.setItemMeta(meta);
        }

        return staff;
    }

    public boolean isStaff(ItemStack item) {
        if (item == null || !item.hasItemMeta() || !item.getItemMeta().hasDisplayName()) {
            return false;
        }

        String displayName = item.getItemMeta().getDisplayName();
        for (StaffType type : StaffType.values()) {
            if (displayName.contains(type.getName())) {
                return true;
            }
        }
        return false;
    }

    public StaffType getStaffType(ItemStack item) {
        if (!isStaff(item)) return null;

        String displayName = item.getItemMeta().getDisplayName();
        for (StaffType type : StaffType.values()) {
            if (displayName.contains(type.getName())) {
                return type;
            }
        }
        return null;
    }

    public void giveStaff(Player player, StaffType type) {
        ItemStack staff = createStaff(type);
        player.getInventory().addItem(staff);

        player.sendMessage("§6§l[МАГИЯ] §eВы получили " + type.getColor() + type.getName() + "§e!");
        player.getWorld().spawnParticle(Particle.ENCHANT, player.getLocation().add(0, 2, 0), 30, 1, 1, 1, 0.5);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.5f);
    }

    public boolean canUseSpell(Player player, String spell) {
        return canUseSpell(player, spell, true);
    }

    public boolean canUseSpellSilent(Player player, String spell) {
        return canUseSpell(player, spell, false);
    }

    private boolean canUseSpell(Player player, String spell, boolean showMessages) {
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        if (!isStaff(mainHand)) {
            if (showMessages) {
                player.sendMessage("§cВам нужен магический посох для использования заклинаний!");
            }
            return false;
        }

        StaffType staffType = getStaffType(mainHand);
        if (staffType == null) return false;

        if (!staffType.getAvailableSpells().contains(spell)) {
            if (showMessages) {
                player.sendMessage("§cВаш посох не поддерживает это заклинание!");
                player.sendMessage("§7Доступные заклинания: " + String.join(", ", staffType.getAvailableSpells()));
            }
            return false;
        }

        return true;
    }

    public int calculateEnergyCost(Player player, String spell, int baseCost) {
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        if (!isStaff(mainHand)) {
            return baseCost;
        }

        StaffType staffType = getStaffType(mainHand);
        if (staffType == null) return baseCost;

        // Посох снижает затраты энергии
        int reducedCost = (int) (baseCost * staffType.getEnergyMultiplier());

        // Учитываем уровень энергии игрока для дополнительной скидки
        int playerLevel = plugin.getEnergyManager().getPlayerEnergyLevel(player);
        double levelDiscount = Math.min(0.3, playerLevel * 0.02); // Максимум 30% скидка

        return (int) (reducedCost * (1 - levelDiscount));
    }

    public void showStaffInfo(Player player, ItemStack staff) {
        StaffType type = getStaffType(staff);
        if (type == null) return;

        player.sendMessage("§6§l=== " + type.getName() + " ===");
        player.sendMessage("§7" + type.getDescription());
        player.sendMessage("§7Уровень посоха: §e" + type.getTier());
        player.sendMessage("§7Экономия энергии: §a" + (int)((1 - type.getEnergyMultiplier()) * 100) + "%");
        player.sendMessage("");
        player.sendMessage("§6Доступные заклинания:");

        for (String spell : type.getAvailableSpells()) {
            int baseCost = getSpellBaseCost(spell);
            int actualCost = calculateEnergyCost(player, spell, baseCost);
            player.sendMessage("  §e• " + getSpellDisplayName(spell) + " §7(" + actualCost + " энергии)");
        }
    }

    public void upgradeStaff(Player player, ItemStack staff) {
        StaffType currentType = getStaffType(staff);
        if (currentType == null) return;

        StaffType nextType = getNextTier(currentType);
        if (nextType == null) {
            player.sendMessage("§cВаш посох уже максимального уровня!");
            return;
        }

        int upgradeCost = nextType.getUnlockCost();
        if (!plugin.getEnergyManager().useEnergy(player, upgradeCost)) {
            player.sendMessage("§cНедостаточно энергии для улучшения посоха!");
            player.sendMessage("§7Требуется: §e" + upgradeCost + " энергии");
            return;
        }

        // Удаляем старый посох и даем новый
        staff.setAmount(0);
        giveStaff(player, nextType);

        player.sendMessage("§6§l[УЛУЧШЕНИЕ] §aПосох улучшен до " + nextType.getColor() + nextType.getName() + "§a!");
        player.getWorld().spawnParticle(Particle.FIREWORK, player.getLocation().add(0, 2, 0), 50, 1, 2, 1, 0.1);
        player.getWorld().playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.2f);
    }

    private StaffType getNextTier(StaffType current) {
        StaffType[] types = StaffType.values();
        for (int i = 0; i < types.length - 1; i++) {
            if (types[i] == current) {
                return types[i + 1];
            }
        }
        return null;
    }


    private String getSpellDisplayName(String spell) {

        switch (spell.toLowerCase()) {

            case "fireball": return "Огненный шар";

            case "teleport": return "Телепортация";

            case "heal": return "Исцеление";

            case "shield": return "Магический щит";

            case "lightning": return "Молния";

            case "frostnova": return "Ледяная волна";

            case "winddash": return "Ветряной рывок";

            case "meteor": return "Метеор";

            case "timewarp": return "Искажение времени";

            case "voidstrike": return "Удар Пустоты";

            // Новые заклинания
            case "chainlightning": return "Цепная молния";
            case "earthwall": return "Земляная стена";
            case "summonwolf": return "Призыв волка";
            case "gravitywell": return "Гравитационная воронка";
            case "phoenix": return "Феникс";
            default: return spell;
        }

    }



    private int getSpellBaseCost(String spell) {

        switch (spell.toLowerCase()) {

            case "fireball": return 20;

            case "teleport": return 50;

            case "heal": return 40;

            case "shield": return 30;

            case "lightning": return 75;

            case "frostnova": return 60;

            case "winddash": return 30;

            case "meteor": return 100;

            case "timewarp": return 120;

            case "voidstrike": return 150;

            // Новые заклинания (базовые стоимости по умолчанию)
            case "chainlightning": return 80;
            case "earthwall": return 45;
            case "summonwolf": return 70;
            case "gravitywell": return 65;
            case "phoenix": return 110;
            default: return 25;
        }

    }


    public List<String> getAvailableUpgrades(Player player) {
        List<String> upgrades = new ArrayList<>();
        int playerLevel = plugin.getEnergyManager().getPlayerEnergyLevel(player);

        for (StaffType type : StaffType.values()) {
            if (playerLevel >= type.getTier() * 5) { // Уровень 5 для посоха уровня 1, и т.д.
                upgrades.add(type.getName());
            }
        }

        return upgrades;
    }

    public void addStaffParticles(Player player) {
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        if (!isStaff(mainHand)) return;

        StaffType type = getStaffType(mainHand);
        if (type == null) return;

        // Создаем частицы вокруг игрока в зависимости от типа посоха
        Particle particle;
        switch (type) {
            case APPRENTICE:
                particle = Particle.ENCHANT;
                break;
            case WIZARD:
                particle = Particle.PORTAL;
                break;
            case ARCHMAGE:
                particle = Particle.END_ROD;
                break;
            case GRANDMASTER:
                particle = Particle.FLAME;
                break;
            case CELESTIAL:
                particle = Particle.TOTEM_OF_UNDYING;
                break;
            default:
                return;
        }

        player.getWorld().spawnParticle(particle, player.getLocation().add(0, 2.5, 0), 1, 0.3, 0.3, 0.3, 0);
    }

    public String getStaffListInfo() {
        StringBuilder info = new StringBuilder("§6§l=== МАГИЧЕСКИЕ ПОСОХИ ===\n");

        for (StaffType type : StaffType.values()) {
            info.append(type.getColor()).append("§l").append(type.getName())
                .append(" §7(Ур.").append(type.getTier()).append(")\n");
            info.append("  §7Экономия: §a").append((int)((1 - type.getEnergyMultiplier()) * 100))
                .append("% §7| Заклинаний: §b").append(type.getAvailableSpells().size()).append("\n");
            info.append("  §7Стоимость: §e").append(type.getUnlockCost()).append(" энергии\n");
        }

        return info.toString();
    }
}
