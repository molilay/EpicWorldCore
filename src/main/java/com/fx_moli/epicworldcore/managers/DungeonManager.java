package com.fx_moli.epicworldcore.managers;

import com.fx_moli.epicworldcore.EpicWorldCore;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Inventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.block.data.BlockData;
import org.bukkit.attribute.Attribute;
import net.kyori.adventure.text.Component;

import java.util.*;

public class DungeonManager {
    private final EpicWorldCore plugin;
    private final List<DungeonInstance> activeDungeons;
    private final Random random;

    public DungeonManager(EpicWorldCore plugin) {
        this.plugin = plugin;
        this.activeDungeons = new ArrayList<>();
        this.random = new Random();
    }

    public class DungeonInstance {
        private final Location center;
        private final DungeonType type;
        private final long createdTime;
        private final Set<Location> treasureChests;
        private final Set<Location> traps;
        private final List<LivingEntity> guardians;
        private boolean treasureFound = false;

        public DungeonInstance(Location center, DungeonType type) {
            this.center = center;
            this.type = type;
            this.createdTime = System.currentTimeMillis();
            this.treasureChests = new HashSet<>();
            this.traps = new HashSet<>();
            this.guardians = new ArrayList<>();
        }

        public Location getCenter() { return center; }
        public DungeonType getType() { return type; }
        public long getCreatedTime() { return createdTime; }
        public boolean isTreasureFound() { return treasureFound; }
        public void setTreasureFound(boolean found) { this.treasureFound = found; }
        public Set<Location> getTreasureChests() { return treasureChests; }
        public Set<Location> getTraps() { return traps; }
        public List<LivingEntity> getGuardians() { return guardians; }
    }

    public enum DungeonType {
        FIRE_CAVE("Огненная пещера", Material.MAGMA_BLOCK, Material.NETHER_BRICKS, EntityType.BLAZE),
        ICE_TOMB("Ледяная гробница", Material.PACKED_ICE, Material.BLUE_ICE, EntityType.STRAY),
        SHADOW_VAULT("Теневое хранилище", Material.OBSIDIAN, Material.BLACKSTONE, EntityType.WITHER_SKELETON),
        CRYSTAL_CHAMBER("Кристальная палата", Material.QUARTZ_BLOCK, Material.AMETHYST_BLOCK, EntityType.GUARDIAN),
        ANCIENT_RUINS("Древние руины", Material.MOSSY_STONE_BRICKS, Material.CRACKED_STONE_BRICKS, EntityType.ZOMBIE);

        private final String name;
        private final Material primaryBlock;
        private final Material secondaryBlock;
        private final EntityType guardianType;

        DungeonType(String name, Material primaryBlock, Material secondaryBlock, EntityType guardianType) {
            this.name = name;
            this.primaryBlock = primaryBlock;
            this.secondaryBlock = secondaryBlock;
            this.guardianType = guardianType;
        }

        public String getName() { return name; }
        public Material getPrimaryBlock() { return primaryBlock; }
        public Material getSecondaryBlock() { return secondaryBlock; }
        public EntityType getGuardianType() { return guardianType; }
    }

    public void tryEnterDungeon(Player player) {
        Location playerLoc = player.getLocation();
        World world = playerLoc.getWorld();

        DungeonInstance nearestDungeon = null;
        double nearestDistance = Double.MAX_VALUE;

        for (DungeonInstance dungeon : activeDungeons) {
            if (dungeon.getCenter().getWorld().equals(world)) {
                double distance = dungeon.getCenter().distance(playerLoc);
                if (distance < 15 && distance < nearestDistance) {
                    nearestDistance = distance;
                    nearestDungeon = dungeon;
                }
            }
        }

        if (nearestDungeon != null) {
            enterDungeon(player, nearestDungeon);
        } else {
            player.sendMessage("§cПоблизости нет подземелий.");
        }
    }

    private void enterDungeon(Player player, DungeonInstance dungeon) {
        Location entrance = dungeon.getCenter().clone().add(0, 1, 0);
        player.teleport(entrance);

        // Entry effects
        player.getWorld().spawnParticle(Particle.PORTAL, entrance, 30, 1, 1, 1, 0.5);
        player.getWorld().playSound(entrance, Sound.BLOCK_PORTAL_TRAVEL, 1.0f, 0.8f);

        player.sendMessage("§6Вы вошли в " + dungeon.getType().getName() + "!");
        player.sendMessage("§7Будьте осторожны - здесь полно опасностей...");

        // Give temporary night vision
        player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 20 * 300, 0));

        // Add energy for entering
        plugin.getEnergyManager().addEnergyExp(player, 20);
    }

    public void generateDungeon(Block triggerBlock, Player player) {
        if (activeDungeons.size() >= plugin.getConfig().getInt("dungeons.max-active", 5)) {
            player.sendMessage("§cСлишком много активных подземелий!");
            return;
        }

        // Check energy cost
        if (!plugin.getEnergyManager().useEnergy(player, 150)) {
            player.sendMessage("§cНедостаточно энергии для создания подземелья! Требуется: 150");
            return;
        }

        Location center = triggerBlock.getLocation();
        DungeonType type = getRandomDungeonType();

        DungeonInstance dungeon = new DungeonInstance(center, type);
        generateDungeonStructure(dungeon);
        activeDungeons.add(dungeon);

        // Announce dungeon creation
        plugin.getServer().broadcast(net.kyori.adventure.text.Component.text("§6[ПОДЗЕМЕЛЬЕ] §e" + player.getName() +
            " §aобнаружил " + type.getName() + " §aв координатах §b" +
            center.getBlockX() + ", " + center.getBlockY() + ", " + center.getBlockZ()));

        // Schedule dungeon cleanup
        scheduleDungeonCleanup(dungeon);

        // Teleport creator into dungeon
        enterDungeon(player, dungeon);
    }

    private void generateDungeonStructure(DungeonInstance dungeon) {
        Location center = dungeon.getCenter();
        World world = center.getWorld();
        DungeonType type = dungeon.getType();

        // Clear area first
        for (int x = -8; x <= 8; x++) {
            for (int y = -5; y <= 5; y++) {
                for (int z = -8; z <= 8; z++) {
                    Block block = world.getBlockAt(center.getBlockX() + x, center.getBlockY() + y, center.getBlockZ() + z);
                    if (y <= 0) {
                        // Floor and walls
                        if (Math.abs(x) == 8 || Math.abs(z) == 8 || y == -5) {
                            block.setType(type.getPrimaryBlock());
                        } else if (y == 0) {
                            block.setType(type.getSecondaryBlock());
                        } else {
                            block.setType(Material.AIR);
                        }
                    } else {
                        block.setType(Material.AIR);
                    }
                }
            }
        }

        // Generate rooms
        generateTreasureRoom(dungeon);
        generateTrapRoom(dungeon);
        generateGuardianRoom(dungeon);

        // Add lighting
        addDungeonLighting(dungeon);

        // Spawn guardians
        spawnDungeonGuardians(dungeon);
    }

    private void generateTreasureRoom(DungeonInstance dungeon) {
        Location center = dungeon.getCenter();
        World world = center.getWorld();

        // Create treasure room in the back
        Location treasureRoom = center.clone().add(0, -2, -6);

        // Place treasure chest
        Block chestBlock = world.getBlockAt(treasureRoom.getBlockX(), treasureRoom.getBlockY(), treasureRoom.getBlockZ());
        chestBlock.setType(Material.CHEST);
        dungeon.getTreasureChests().add(chestBlock.getLocation());

        // Fill chest with loot
        if (chestBlock.getState() instanceof Chest) {
            Chest chest = (Chest) chestBlock.getState();
            fillTreasureChest(chest, dungeon.getType());
        }

        // Add decorative blocks around chest
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (x != 0 || z != 0) {
                    Block decorBlock = world.getBlockAt(treasureRoom.getBlockX() + x, treasureRoom.getBlockY() + 1, treasureRoom.getBlockZ() + z);
                    decorBlock.setType(Material.LANTERN);
                }
            }
        }
    }

    private void generateTrapRoom(DungeonInstance dungeon) {
        Location center = dungeon.getCenter();
        World world = center.getWorld();

        // Create trap corridor
        for (int z = -3; z <= 3; z++) {
            if (random.nextDouble() < 0.3) { // 30% chance for trap
                Location trapLoc = center.clone().add(random.nextInt(7) - 3, -1, z);
                Block trapBlock = world.getBlockAt(trapLoc);

                // Create pressure plate trap
                trapBlock.setType(Material.STONE_PRESSURE_PLATE);
                dungeon.getTraps().add(trapLoc);

                // Place TNT below
                Block tntBlock = world.getBlockAt(trapLoc.getBlockX(), trapLoc.getBlockY() - 1, trapLoc.getBlockZ());
                tntBlock.setType(Material.TNT);
            }
        }
    }

    private void generateGuardianRoom(DungeonInstance dungeon) {
        Location center = dungeon.getCenter();

        // Guardian room at the front
        Location guardianRoom = center.clone().add(0, -1, 6);

        // This room will have guardians spawned later
        World world = center.getWorld();

        // Add some pillars for cover
        for (int i = -2; i <= 2; i += 4) {
            for (int j = -2; j <= 2; j += 4) {
                Block pillar = world.getBlockAt(guardianRoom.getBlockX() + i, guardianRoom.getBlockY(), guardianRoom.getBlockZ() + j);
                pillar.setType(dungeon.getType().getPrimaryBlock());
                pillar = world.getBlockAt(guardianRoom.getBlockX() + i, guardianRoom.getBlockY() + 1, guardianRoom.getBlockZ() + j);
                pillar.setType(dungeon.getType().getPrimaryBlock());
            }
        }
    }

    private void addDungeonLighting(DungeonInstance dungeon) {
        Location center = dungeon.getCenter();
        World world = center.getWorld();

        // Add torches at regular intervals
        for (int x = -6; x <= 6; x += 3) {
            for (int z = -6; z <= 6; z += 3) {
                Block lightBlock = world.getBlockAt(center.getBlockX() + x, center.getBlockY() + 1, center.getBlockZ() + z);
                if (lightBlock.getType() == Material.AIR) {
                    lightBlock.setType(Material.TORCH);
                }
            }
        }
    }

    private void spawnDungeonGuardians(DungeonInstance dungeon) {
        Location center = dungeon.getCenter();
        World world = center.getWorld();
        EntityType guardianType = dungeon.getType().getGuardianType();

        // Spawn 3-5 guardians
        int guardianCount = 3 + random.nextInt(3);

        for (int i = 0; i < guardianCount; i++) {
            Location spawnLoc = center.clone().add(
                random.nextInt(15) - 7,
                0,
                random.nextInt(15) - 7
            );

            LivingEntity guardian = (LivingEntity) world.spawnEntity(spawnLoc, guardianType);
            guardian.customName(net.kyori.adventure.text.Component.text("§c" + dungeon.getType().getName() + " Страж"));
            guardian.setCustomNameVisible(true);

            // Make guardians stronger
            if (guardian.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH) != null) {
                double newMaxHealth = guardian.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH).getValue() * 1.5;
                guardian.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH).setBaseValue(newMaxHealth);
                guardian.setHealth(newMaxHealth);
            }
            guardian.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 0));
            guardian.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, Integer.MAX_VALUE, 0));

            dungeon.getGuardians().add(guardian);
        }
    }

    private void fillTreasureChest(Chest chest, DungeonType type) {
        List<ItemStack> loot = new ArrayList<>();

        // Base loot
        loot.add(new ItemStack(Material.DIAMOND, 1 + random.nextInt(3)));
        loot.add(new ItemStack(Material.EMERALD, 2 + random.nextInt(4)));
        loot.add(new ItemStack(Material.GOLD_INGOT, 3 + random.nextInt(6)));
        loot.add(new ItemStack(Material.EXPERIENCE_BOTTLE, 5 + random.nextInt(10)));

        // Type-specific loot
        switch (type) {
            case FIRE_CAVE:
                loot.add(new ItemStack(Material.FIRE_CHARGE, 3 + random.nextInt(5)));
                loot.add(new ItemStack(Material.BLAZE_ROD, 1 + random.nextInt(2)));
                break;
            case ICE_TOMB:
                loot.add(new ItemStack(Material.ICE, 8 + random.nextInt(16)));
                loot.add(new ItemStack(Material.BLUE_ICE, 2 + random.nextInt(4)));
                break;
            case SHADOW_VAULT:
                loot.add(new ItemStack(Material.WITHER_ROSE, 1 + random.nextInt(3)));
                loot.add(new ItemStack(Material.OBSIDIAN, 4 + random.nextInt(8)));
                break;
            case CRYSTAL_CHAMBER:
                loot.add(new ItemStack(Material.AMETHYST_SHARD, 5 + random.nextInt(10)));
                loot.add(new ItemStack(Material.QUARTZ, 8 + random.nextInt(16)));
                break;
            case ANCIENT_RUINS:
                loot.add(new ItemStack(Material.ANCIENT_DEBRIS, 1 + random.nextInt(2)));
                loot.add(new ItemStack(Material.NETHERITE_SCRAP, 1));
                break;
        }

        // Rare chance for special items
        if (random.nextDouble() < 0.1) { // 10% chance
            loot.add(new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 1));
        }

        if (random.nextDouble() < 0.05) { // 5% chance
            loot.add(new ItemStack(Material.NETHER_STAR, 1));
        }

        // Fill chest randomly
        for (ItemStack item : loot) {
            int slot = random.nextInt(27);
            while (chest.getInventory().getItem(slot) != null) {
                slot = random.nextInt(27);
            }
            chest.getInventory().setItem(slot, item);
        }

        chest.update();
    }

    public void handleTrapActivation(Player player, Location trapLocation) {
        for (DungeonInstance dungeon : activeDungeons) {
            if (dungeon.getTraps().contains(trapLocation)) {
                activateTrap(player, trapLocation, dungeon);
                break;
            }
        }
    }

    private void activateTrap(Player player, Location trapLoc, DungeonInstance dungeon) {
        World world = trapLoc.getWorld();

        // Explosion effect
        world.spawnParticle(Particle.EXPLOSION, trapLoc, 5, 1, 1, 1, 0);
        world.playSound(trapLoc, Sound.ENTITY_GENERIC_EXPLODE, 1.0f, 0.8f);

        // Damage player
        player.damage(6.0);
        player.sendMessage("§cВы активировали ловушку!");

        // Add negative effect
        switch (dungeon.getType()) {
            case FIRE_CAVE:
                player.setFireTicks(100);
                break;
            case ICE_TOMB:
                player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 20 * 10, 2));
                break;
            case SHADOW_VAULT:
                player.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 20 * 5, 0));
                break;
            default:
                player.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 20 * 8, 1));
                break;
        }

        // Remove trap
        trapLoc.getBlock().setType(Material.AIR);
        dungeon.getTraps().remove(trapLoc);
    }

    public void handleTreasureFound(Player player, Location chestLocation) {
        for (DungeonInstance dungeon : activeDungeons) {
            if (dungeon.getTreasureChests().contains(chestLocation) && !dungeon.isTreasureFound()) {
                dungeon.setTreasureFound(true);

                // Reward player with energy and experience
                plugin.getEnergyManager().addEnergy(player, 200);
                plugin.getEnergyManager().addEnergyExp(player, 100);

                // Chance to get a random rune
                if (random.nextDouble() < 0.3) { // 30% chance
                    plugin.getRuneManager().generateRandomRune(player);
                }

                player.sendMessage("§6§lСОКРОВИЩЕ НАЙДЕНО!");
                player.sendMessage("§a+200 энергии, +100 опыта!");

                // Announce to server
                plugin.getServer().broadcast(net.kyori.adventure.text.Component.text("§6[ПОДЗЕМЕЛЬЕ] §e" + player.getName() +
                    " §aнашел сокровище в " + dungeon.getType().getName() + "!"));

                break;
            }
        }
    }

    private DungeonType getRandomDungeonType() {
        DungeonType[] types = DungeonType.values();
        return types[random.nextInt(types.length)];
    }

    private void scheduleDungeonCleanup(DungeonInstance dungeon) {
        int cooldownMinutes = plugin.getConfig().getInt("dungeons.cooldown-minutes", 30);
        long cooldownTicks = cooldownMinutes * 1200L; // 20 ticks per second * 60 seconds

        new BukkitRunnable() {
            @Override
            public void run() {
                cleanupDungeon(dungeon);
            }
        }.runTaskLater(plugin, cooldownTicks);
    }

    private void cleanupDungeon(DungeonInstance dungeon) {
        if (!activeDungeons.contains(dungeon)) return;

        Location center = dungeon.getCenter();
        World world = center.getWorld();

        // Remove structure
        for (int x = -8; x <= 8; x++) {
            for (int y = -5; y <= 5; y++) {
                for (int z = -8; z <= 8; z++) {
                    Block block = world.getBlockAt(center.getBlockX() + x, center.getBlockY() + y, center.getBlockZ() + z);
                    block.setType(Material.AIR);
                }
            }
        }

        // Remove guardians
        for (LivingEntity guardian : dungeon.getGuardians()) {
            if (guardian.isValid()) {
                guardian.remove();
            }
        }

        // Cleanup effects
        world.spawnParticle(Particle.LARGE_SMOKE, center, 50, 4, 4, 4, 0.1);
        world.playSound(center, Sound.BLOCK_FIRE_EXTINGUISH, 1.0f, 0.5f);

        activeDungeons.remove(dungeon);
    }

    public int getActiveDungeonsCount() {
        return activeDungeons.size();
    }

    public List<DungeonInstance> getActiveDungeons() {
        return new ArrayList<>(activeDungeons);
    }

    public String getDungeonInfo() {
        if (activeDungeons.isEmpty()) {
            return "§cНет активных подземелий.";
        }

        StringBuilder info = new StringBuilder("§6=== Активные подземелья ===\n");
        for (int i = 0; i < activeDungeons.size(); i++) {
            DungeonInstance dungeon = activeDungeons.get(i);
            Location center = dungeon.getCenter();
            long existTime = (System.currentTimeMillis() - dungeon.getCreatedTime()) / 1000 / 60;

            info.append("§e").append(i + 1).append(". ").append(dungeon.getType().getName())
                .append(" §7(").append(center.getBlockX()).append(", ")
                .append(center.getBlockY()).append(", ").append(center.getBlockZ()).append(")")
                .append(" - ").append(existTime).append(" мин\n");
        }

        return info.toString();
    }
}
