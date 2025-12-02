package com.fx_moli.epicworldcore.managers;

import com.fx_moli.epicworldcore.EpicWorldCore;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class CraftingManager implements Listener {
    private final EpicWorldCore plugin;
    private final Map<String, MagicalRecipe> magicalRecipes;

    public CraftingManager(EpicWorldCore plugin) {
        this.plugin = plugin;
        this.magicalRecipes = new HashMap<>();
        registerRecipes();
    }

    public static class MagicalRecipe {
        private final String name;
        private final ItemStack result;
        private final Map<Character, Material> ingredients;
        private final String[] pattern;
        private final int energyRequired;
        private final int levelRequired;
        private final String permission;

        public MagicalRecipe(String name, ItemStack result, Map<Character, Material> ingredients,
                           String[] pattern, int energyRequired, int levelRequired, String permission) {
            this.name = name;
            this.result = result;
            this.ingredients = ingredients;
            this.pattern = pattern;
            this.energyRequired = energyRequired;
            this.levelRequired = levelRequired;
            this.permission = permission;
        }

        public String getName() { return name; }
        public ItemStack getResult() { return result; }
        public Map<Character, Material> getIngredients() { return ingredients; }
        public String[] getPattern() { return pattern; }
        public int getEnergyRequired() { return energyRequired; }
        public int getLevelRequired() { return levelRequired; }
        public String getPermission() { return permission; }
    }

    private void registerRecipes() {
        // Посох Ученика
        Map<Character, Material> apprenticeIngredients = new HashMap<>();
        apprenticeIngredients.put('D', Material.DIAMOND);
        apprenticeIngredients.put('S', Material.STICK);

        registerStaffRecipe("apprentice_staff",
            plugin.getStaffManager().createStaff(StaffManager.StaffType.APPRENTICE),
            new String[]{"  D", " S ", "S  "},
            apprenticeIngredients,
            100, 5, "epicworldcore.craft.apprentice");

        // Посох Волшебника
        Map<Character, Material> wizardIngredients = new HashMap<>();
        wizardIngredients.put('B', Material.BLAZE_ROD);
        wizardIngredients.put('R', Material.GOLD_INGOT);

        registerStaffRecipe("wizard_staff",
            plugin.getStaffManager().createStaff(StaffManager.StaffType.WIZARD),
            new String[]{"  B", " R ", "R  "},
            wizardIngredients,
            200, 10, "epicworldcore.craft.wizard");

        // Магические предметы для заклинаний
        registerMagicalItems();

        // Зелья и артефакты
        registerPotionsAndArtifacts();
    }

    private void registerStaffRecipe(String name, ItemStack result, String[] pattern,
                                   Map<Character, Material> ingredients, int energy, int level, String permission) {
        MagicalRecipe recipe = new MagicalRecipe(name, result, ingredients, pattern, energy, level, permission);
        magicalRecipes.put(name, recipe);

        // Регистрируем обычный рецепт в Bukkit
        NamespacedKey key = new NamespacedKey(plugin, name);
        ShapedRecipe shapedRecipe = new ShapedRecipe(key, result);
        shapedRecipe.shape(pattern);

        for (Map.Entry<Character, Material> entry : ingredients.entrySet()) {
            shapedRecipe.setIngredient(entry.getKey(), entry.getValue());
        }

        plugin.getServer().addRecipe(shapedRecipe);
    }

    private void registerMagicalItems() {
        // Магический кристалл энергии
        ItemStack energyCrystal = createMagicalItem(Material.AMETHYST_SHARD,
            "§bКристалл Энергии",
            Arrays.asList("§7Восстанавливает 100 энергии", "§7при использовании", "§8Магический артефакт"));

        Map<Character, Material> crystalIngredients = new HashMap<>();
        crystalIngredients.put('A', Material.AMETHYST_SHARD);
        crystalIngredients.put('D', Material.DIAMOND);
        crystalIngredients.put('E', Material.EMERALD);

        registerMagicalRecipe("energy_crystal", energyCrystal,
            new String[]{"ADA", "DED", "ADA"},
            crystalIngredients,
            150, 8, "epicworldcore.craft.crystal");

        // Мантия мага (чеснплейт с магическими свойствами)
        ItemStack mageRobe = createMagicalItem(Material.LEATHER_CHESTPLATE,
            "§5Мантия Архимага",
            Arrays.asList("§7+20% к регенерации маны", "§7+15% к урону заклинаний",
                         "§7Сопротивление магии", "§8Легендарная броня"));
        mageRobe.addUnsafeEnchantment(Enchantment.PROTECTION, 5);
        mageRobe.addUnsafeEnchantment(Enchantment.UNBREAKING, 10);

        Map<Character, Material> robeIngredients = new HashMap<>();
        robeIngredients.put('P', Material.PHANTOM_MEMBRANE);
        robeIngredients.put('E', Material.ELYTRA);

        registerMagicalRecipe("mage_robe", mageRobe,
            new String[]{"P P", "PEP", "PPP"},
            robeIngredients,
            300, 15, "epicworldcore.craft.robe");

        // Магическое кольцо (морковка как аксессуар)
        ItemStack magicRing = createMagicalItem(Material.GOLDEN_CARROT,
            "§6Кольцо Силы",
            Arrays.asList("§7+50% экономия энергии заклинаний", "§7+25% скорость восстановления энергии",
                         "§7Носите в инвентаре для эффекта", "§8Мифический аксессуар"));

        Map<Character, Material> ringIngredients = new HashMap<>();
        ringIngredients.put('G', Material.GOLD_BLOCK);
        ringIngredients.put('N', Material.NETHER_STAR);

        registerMagicalRecipe("magic_ring", magicRing,
            new String[]{" G ", "GNG", " G "},
            ringIngredients,
            400, 20, "epicworldcore.craft.ring");
    }

    private void registerPotionsAndArtifacts() {
        // Эликсир Маны
        ItemStack manaPotion = createMagicalItem(Material.HONEY_BOTTLE,
            "§bЭликсир Маны",
            Arrays.asList("§7Мгновенно восстанавливает", "§7500 энергии", "§8Расходуемое зелье"));

        Map<Character, Material> potionIngredients = new HashMap<>();
        potionIngredients.put('B', Material.BLUE_DYE);
        potionIngredients.put('W', Material.HONEY_BOTTLE);

        registerMagicalRecipe("mana_potion", manaPotion,
            new String[]{" B ", "BWB", " B "},
            potionIngredients,
            200, 12, "epicworldcore.craft.potion");

        // Магический фокус
        ItemStack magicalFocus = createMagicalItem(Material.END_CRYSTAL,
            "§dМагический Фокус",
            Arrays.asList("§7Увеличивает силу заклинаний на 50%", "§7Снижает кулдауны на 25%",
                         "§7Держите в левой руке", "§8Эпический артефакт"));

        Map<Character, Material> focusIngredients = new HashMap<>();
        focusIngredients.put('E', Material.ENDER_EYE);
        focusIngredients.put('C', Material.END_CRYSTAL);
        focusIngredients.put('N', Material.NETHER_STAR);

        registerMagicalRecipe("magical_focus", magicalFocus,
            new String[]{"ECE", "CNC", "ECE"},
            focusIngredients,
            500, 25, "epicworldcore.craft.focus");

        // Свиток телепортации
        ItemStack teleportScroll = createMagicalItem(Material.PAPER,
            "§fСвиток Телепортации",
            Arrays.asList("§7Мгновенная телепортация", "§7в точку сохранения", "§7Одноразовое использование"));

        Map<Character, Material> scrollIngredients = new HashMap<>();
        scrollIngredients.put('E', Material.ENDER_PEARL);
        scrollIngredients.put('P', Material.PAPER);
        scrollIngredients.put('L', Material.LAPIS_LAZULI);

        registerMagicalRecipe("teleport_scroll", teleportScroll,
            new String[]{"EPE", "PLP", "EPE"},
            scrollIngredients,
            150, 10, "epicworldcore.craft.scroll");
    }

    private void registerMagicalRecipe(String name, ItemStack result, String[] pattern,
                                     Map<Character, Material> ingredients, int energy, int level, String permission) {
        MagicalRecipe recipe = new MagicalRecipe(name, result, ingredients, pattern, energy, level, permission);
        magicalRecipes.put(name, recipe);

        NamespacedKey key = new NamespacedKey(plugin, name);
        ShapedRecipe shapedRecipe = new ShapedRecipe(key, result);
        shapedRecipe.shape(pattern);

        for (Map.Entry<Character, Material> entry : ingredients.entrySet()) {
            shapedRecipe.setIngredient(entry.getKey(), entry.getValue());
        }

        plugin.getServer().addRecipe(shapedRecipe);
    }

    private ItemStack createMagicalItem(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(name);
            List<String> fullLore = new ArrayList<>(lore);
            fullLore.add("");
            fullLore.add("§8Создано магией FX_MOLI");
            meta.setLore(fullLore);
            item.setItemMeta(meta);
        }

        return item;
    }



    @EventHandler
    public void onCraftPrepare(PrepareItemCraftEvent event) {
        CraftingInventory inventory = event.getInventory();
        Recipe recipe = event.getRecipe();

        if (recipe == null || !(event.getView().getPlayer() instanceof Player)) {
            return;
        }

        Player player = (Player) event.getView().getPlayer();

        // Проверяем, является ли это магическим рецептом
        for (MagicalRecipe magicalRecipe : magicalRecipes.values()) {
            if (isMatchingRecipe(inventory, magicalRecipe)) {
                // Проверяем требования к крафту
                if (!canCraftMagicalItem(player, magicalRecipe)) {
                    inventory.setResult(null);
                    return;
                }

                // Если все требования выполнены, показываем результат с дополнительной информацией
                ItemStack result = magicalRecipe.getResult().clone();
                addCraftingInfo(result, magicalRecipe);
                inventory.setResult(result);
                return;
            }
        }
    }

    private boolean isMatchingRecipe(CraftingInventory inventory, MagicalRecipe recipe) {
        ItemStack[] matrix = inventory.getMatrix();
        String[] pattern = recipe.getPattern();

        // Простая проверка соответствия рецепта
        for (int i = 0; i < 9; i++) {
            int row = i / 3;
            int col = i % 3;

            if (row >= pattern.length || col >= pattern[row].length()) {
                if (matrix[i] != null && matrix[i].getType() != Material.AIR) {
                    return false;
                }
                continue;
            }

            char patternChar = pattern[row].charAt(col);
            if (patternChar == ' ') {
                if (matrix[i] != null && matrix[i].getType() != Material.AIR) {
                    return false;
                }
            } else {
                Material required = recipe.getIngredients().get(patternChar);
                if (matrix[i] == null || matrix[i].getType() != required) {
                    return false;
                }
            }
        }

        return true;
    }

    private boolean canCraftMagicalItem(Player player, MagicalRecipe recipe) {
        // Проверка энергии
        if (plugin.getEnergyManager().getPlayerEnergy(player) < recipe.getEnergyRequired()) {
            player.sendMessage("§cНедостаточно энергии для создания " + recipe.getResult().getItemMeta().getDisplayName());
            player.sendMessage("§7Требуется: §e" + recipe.getEnergyRequired() + " энергии");
            return false;
        }

        // Проверка уровня
        if (plugin.getEnergyManager().getPlayerEnergyLevel(player) < recipe.getLevelRequired()) {
            player.sendMessage("§cНедостаточный уровень энергии для создания " + recipe.getResult().getItemMeta().getDisplayName());
            player.sendMessage("§7Требуется: §e" + recipe.getLevelRequired() + " уровень");
            return false;
        }

        // Проверка разрешений
        if (recipe.getPermission() != null && !player.hasPermission(recipe.getPermission())) {
            player.sendMessage("§cУ вас нет разрешения на создание этого предмета!");
            return false;
        }

        return true;
    }

    private void addCraftingInfo(ItemStack item, MagicalRecipe recipe) {
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            List<String> lore = meta.getLore();
            if (lore == null) lore = new ArrayList<>();

            lore.add("");
            lore.add("§6Требования для создания:");
            lore.add("§7Энергия: §e" + recipe.getEnergyRequired());
            lore.add("§7Уровень: §e" + recipe.getLevelRequired());

            meta.setLore(lore);
            item.setItemMeta(meta);
        }
    }

    public void completeCrafting(Player player, MagicalRecipe recipe) {
        // Списываем энергию
        plugin.getEnergyManager().useEnergy(player, recipe.getEnergyRequired());

        // Добавляем опыт за крафт
        plugin.getEnergyManager().addEnergyExp(player, recipe.getEnergyRequired() / 10);

        // Эффекты
        player.getWorld().spawnParticle(org.bukkit.Particle.ENCHANT, player.getLocation().add(0, 1, 0), 30, 1, 1, 1, 0.5);
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 1.2f);

        player.sendMessage("§a✨ Магический предмет создан! §7(-" + recipe.getEnergyRequired() + " энергии, +" + (recipe.getEnergyRequired() / 10) + " опыта)");
    }

    public List<String> getAvailableRecipes(Player player) {
        List<String> available = new ArrayList<>();
        int playerLevel = plugin.getEnergyManager().getPlayerEnergyLevel(player);

        for (MagicalRecipe recipe : magicalRecipes.values()) {
            if (playerLevel >= recipe.getLevelRequired() &&
                (recipe.getPermission() == null || player.hasPermission(recipe.getPermission()))) {
                available.add("§e" + recipe.getName() + " §7(Ур." + recipe.getLevelRequired() + ", " + recipe.getEnergyRequired() + " энергии)");
            }
        }

        return available;
    }

    public String getCraftingGuide() {
        StringBuilder guide = new StringBuilder("§6§l=== МАГИЧЕСКИЕ РЕЦЕПТЫ ===\n");

        guide.append("§e🪄 Посохи:\n");
        guide.append("§7Посох Ученика: Алмаз + Палки (100 энергии, 5 ур.)\n");
        guide.append("§7Посох Волшебника: Огненный стержень + Золото (200 энергии, 10 ур.)\n\n");

        guide.append("§e⚡ Артефакты:\n");
        guide.append("§7Кристалл Энергии: +100 энергии (150 энергии, 8 ур.)\n");
        guide.append("§7Мантия Архимага: +20% регенерация маны (300 энергии, 15 ур.)\n");
        guide.append("§7Кольцо Силы: -50% затраты энергии (400 энергии, 20 ур.)\n\n");

        guide.append("§e🧪 Зелья:\n");
        guide.append("§7Эликсир Маны: +500 энергии (200 энергии, 12 ур.)\n");
        guide.append("§7Свиток Телепортации: ТП домой (150 энергии, 10 ур.)\n\n");

        guide.append("§8Используйте /craft recipes для полного списка");

        return guide.toString();
    }
}
