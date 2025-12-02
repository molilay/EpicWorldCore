package com.fx_moli.epicworldcore.managers;

import com.fx_moli.epicworldcore.EpicWorldCore;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class RuneManager {
    private final EpicWorldCore plugin;
    private final Map<UUID, Set<RuneType>> playerRunes;
    private final Map<UUID, Map<RuneType, Long>> runeCooldowns;
    private final Random random;

    public RuneManager(EpicWorldCore plugin) {
        this.plugin = plugin;
        this.playerRunes = new HashMap<>();
        this.runeCooldowns = new HashMap<>();
        this.random = new Random();
    }

    public enum RuneType {
        FIRE("Руна Огня", Material.MAGMA_CREAM, 30, "§cДает огненную защиту и урон"),
        WATER("Руна Воды", Material.HEART_OF_THE_SEA, 45, "§bВосстанавливает здоровье и дает подводное дыхание"),
        EARTH("Руна Земли", Material.EMERALD, 60, "§aУвеличивает защиту и силу"),
        AIR("Руна Воздуха", Material.PHANTOM_MEMBRANE, 25, "§fДает скорость и левитацию"),
        DARKNESS("Руна Тьмы", Material.WITHER_ROSE, 90, "§8Ослепляет врагов и дает невидимость"),
        LIGHT("Руна Света", Material.BEACON, 75, "§eОслепляет нежить и лечит союзников"),
        TIME("Руна Времени", Material.CLOCK, 120, "§dЗамедляет время для врагов"),
        SPACE("Руна Пространства", Material.ENDER_EYE, 100, "§5Телепортирует и создает порталы");

        private final String name;
        private final Material material;
        private final int cooldownSeconds;
        private final String description;

        RuneType(String name, Material material, int cooldownSeconds, String description) {
            this.name = name;
            this.material = material;
            this.cooldownSeconds = cooldownSeconds;
            this.description = description;
        }

        public String getName() { return name; }
        public Material getMaterial() { return material; }
        public int getCooldownSeconds() { return cooldownSeconds; }
        public String getDescription() { return description; }
    }

    public void handleRuneActivation(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        if (item == null) return;

        RuneType runeType = getRuneType(item);
        if (runeType == null) return;

        if (!hasRune(player, runeType)) {
            player.sendMessage("§cУ вас нет этой руны!");
            return;
        }

        if (isOnCooldown(player, runeType)) {
            long timeLeft = getCooldownTimeLeft(player, runeType);
            player.sendMessage("§cРуна перезаряжается! Осталось: " + timeLeft + "с");
            return;
        }

        int energyCost = getRuneEnergyCost(runeType);
        if (!plugin.getEnergyManager().useEnergy(player, energyCost)) {
            player.sendMessage("§cНедостаточно энергии! Требуется: " + energyCost);
            return;
        }

        activateRune(player, runeType);
        applyCooldown(player, runeType);
        event.setCancelled(true);
    }

    private void activateRune(Player player, RuneType rune) {
        switch (rune) {
            case FIRE:
                activateFireRune(player);
                break;
            case WATER:
                activateWaterRune(player);
                break;
            case EARTH:
                activateEarthRune(player);
                break;
            case AIR:
                activateAirRune(player);
                break;
            case DARKNESS:
                activateDarknessRune(player);
                break;
            case LIGHT:
                activateLightRune(player);
                break;
            case TIME:
                activateTimeRune(player);
                break;
            case SPACE:
                activateSpaceRune(player);
                break;
        }
    }

    private void activateFireRune(Player player) {
        player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 20 * 60, 0));
        player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 20 * 30, 1));

        // Create fire circle
        createFireCircle(player);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 1.0f, 1.0f);
        player.sendMessage("§cРуна Огня активирована! Огненная мощь течет в ваших венах!");
    }

    private void activateWaterRune(Player player) {
        double healAmount = player.getMaxHealth() * 0.5;
        player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + healAmount));
        player.addPotionEffect(new PotionEffect(PotionEffectType.WATER_BREATHING, 20 * 120, 0));
        player.addPotionEffect(new PotionEffect(PotionEffectType.DOLPHINS_GRACE, 20 * 60, 1));

        player.getWorld().spawnParticle(Particle.SPLASH, player.getLocation().add(0, 1, 0), 30, 1, 1, 1, 0.5);
        player.getWorld().playSound(player.getLocation(), Sound.AMBIENT_UNDERWATER_ENTER, 1.0f, 1.2f);
        player.sendMessage("§bРуна Воды активирована! Океанская сила исцеляет вас!");
    }

    private void activateEarthRune(Player player) {
        player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 20 * 90, 2));
        player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 20 * 45, 0));
        player.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, 20 * 60, 1));

        player.getWorld().spawnParticle(Particle.BLOCK, player.getLocation().add(0, 1, 0), 50, 1, 1, 1, 0, Material.STONE.createBlockData());
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_STONE_BREAK, 1.0f, 0.5f);
        player.sendMessage("§aРуна Земли активирована! Сила камня защищает вас!");
    }

    private void activateAirRune(Player player) {
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 20 * 60, 2));
        player.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 20 * 60, 2));
        player.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION, 20 * 3, 1));

        player.getWorld().spawnParticle(Particle.CLOUD, player.getLocation().add(0, 1, 0), 20, 1, 1, 1, 0.3);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_BAT_TAKEOFF, 1.0f, 1.5f);
        player.sendMessage("§fРуна Воздуха активирована! Ветер поднимает вас ввысь!");
    }

    private void activateDarknessRune(Player player) {
        player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 20 * 45, 0));
        player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 20 * 120, 0));

        // Blind nearby enemies
        player.getWorld().getNearbyEntities(player.getLocation(), 10, 5, 10).forEach(entity -> {
            if (entity instanceof org.bukkit.entity.LivingEntity && entity != player) {
                ((org.bukkit.entity.LivingEntity) entity).addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 20 * 15, 0));
            }
        });

        player.getWorld().spawnParticle(Particle.LARGE_SMOKE, player.getLocation().add(0, 1, 0), 30, 2, 2, 2, 0.1);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_WITHER_AMBIENT, 1.0f, 0.8f);
        player.sendMessage("§8Руна Тьмы активирована! Тени скрывают вас от врагов!");
    }

    private void activateLightRune(Player player) {
        // Heal nearby players
        player.getWorld().getNearbyEntities(player.getLocation(), 15, 8, 15).forEach(entity -> {
            if (entity instanceof Player && entity != player) {
                Player ally = (Player) entity;
                double healAmount = ally.getMaxHealth() * 0.3;
                ally.setHealth(Math.min(ally.getMaxHealth(), ally.getHealth() + healAmount));
                ally.sendMessage("§eВы исцелены светом руны!");
            }
            // Damage undead
            if (entity instanceof org.bukkit.entity.LivingEntity) {
                org.bukkit.entity.LivingEntity living = (org.bukkit.entity.LivingEntity) entity;
                if (living.getType().toString().contains("ZOMBIE") || living.getType().toString().contains("SKELETON")
                    || living.getType().toString().contains("WITHER")) {
                    living.damage(12.0, player);
                }
            }
        });

        player.getWorld().spawnParticle(Particle.END_ROD, player.getLocation().add(0, 2, 0), 40, 3, 3, 3, 0.1);
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1.0f, 1.3f);
        player.sendMessage("§eРуна Света активирована! Священный свет исцеляет союзников!");
    }

    private void activateTimeRune(Player player) {
        // Slow nearby enemies
        player.getWorld().getNearbyEntities(player.getLocation(), 12, 6, 12).forEach(entity -> {
            if (entity instanceof org.bukkit.entity.LivingEntity && entity != player) {
                ((org.bukkit.entity.LivingEntity) entity).addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 20 * 20, 3));
                ((org.bukkit.entity.LivingEntity) entity).addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, 20 * 20, 2));
            }
        });

        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 20 * 30, 2));
        player.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, 20 * 30, 3));

        player.getWorld().spawnParticle(Particle.PORTAL, player.getLocation().add(0, 1, 0), 50, 2, 2, 2, 1);
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_PORTAL_AMBIENT, 1.0f, 1.8f);
        player.sendMessage("§dРуна Времени активирована! Время замедляется для ваших врагов!");
    }

    private void activateSpaceRune(Player player) {
        // Create temporary portal
        org.bukkit.Location portalLoc = player.getTargetBlock(null, 30).getLocation().add(0, 1, 0);

        // Teleport player
        player.teleport(portalLoc);

        // Create portal effects
        player.getWorld().spawnParticle(Particle.PORTAL, player.getLocation(), 100, 3, 3, 3, 2);
        player.getWorld().spawnParticle(Particle.PORTAL, portalLoc, 100, 3, 3, 3, 2);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 0.8f);
        player.getWorld().playSound(portalLoc, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 0.8f);

        player.sendMessage("§5Руна Пространства активирована! Пространство искажается под вашей волей!");
    }

    private void createFireCircle(Player player) {
        new BukkitRunnable() {
            int ticks = 0;
            @Override
            public void run() {
                if (ticks >= 100 || !player.isOnline()) { // 5 seconds
                    cancel();
                    return;
                }

                org.bukkit.Location loc = player.getLocation();
                for (int i = 0; i < 360; i += 20) {
                    double radians = Math.toRadians(i + ticks * 5);
                    double x = Math.cos(radians) * 3;
                    double z = Math.sin(radians) * 3;

                    org.bukkit.Location fireLoc = loc.clone().add(x, 0.5, z);
                    player.getWorld().spawnParticle(Particle.FLAME, fireLoc, 3, 0.1, 0.1, 0.1, 0.02);
                }

                // Damage enemies in circle
                if (ticks % 20 == 0) {
                    player.getWorld().getNearbyEntities(loc, 4, 3, 4).forEach(entity -> {
                        if (entity instanceof org.bukkit.entity.LivingEntity && entity != player) {
                            ((org.bukkit.entity.LivingEntity) entity).damage(4.0, player);
                            entity.setFireTicks(60);
                        }
                    });
                }

                ticks++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    public void giveRune(Player player, RuneType rune) {
        playerRunes.computeIfAbsent(player.getUniqueId(), k -> new HashSet<>()).add(rune);

        ItemStack runeItem = createRuneItem(rune);
        player.getInventory().addItem(runeItem);

        player.sendMessage("§6Вы получили " + rune.getName() + "!");
        player.sendMessage("§7" + rune.getDescription());
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.5f);
    }

    private ItemStack createRuneItem(RuneType rune) {
        ItemStack item = new ItemStack(rune.getMaterial());
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(rune.getName());
            List<String> lore = Arrays.asList(
                rune.getDescription(),
                "§7Кулдаун: §c" + rune.getCooldownSeconds() + "с",
                "§7Энергия: §b" + getRuneEnergyCost(rune),
                "§8Щелкните правой кнопкой для активации"
            );
            meta.setLore(lore);
            item.setItemMeta(meta);
        }

        return item;
    }

    public boolean hasRune(Player player, RuneType rune) {
        Set<RuneType> runes = playerRunes.get(player.getUniqueId());
        return runes != null && runes.contains(rune);
    }

    private RuneType getRuneType(ItemStack item) {
        if (item.getItemMeta() == null || item.getItemMeta().getDisplayName() == null) return null;

        String name = item.getItemMeta().getDisplayName();
        for (RuneType rune : RuneType.values()) {
            if (rune.getName().equals(name)) {
                return rune;
            }
        }
        return null;
    }

    private boolean isOnCooldown(Player player, RuneType rune) {
        Map<RuneType, Long> cooldowns = runeCooldowns.get(player.getUniqueId());
        if (cooldowns == null) return false;

        Long lastUse = cooldowns.get(rune);
        if (lastUse == null) return false;

        return System.currentTimeMillis() - lastUse < rune.getCooldownSeconds() * 1000L;
    }

    private long getCooldownTimeLeft(Player player, RuneType rune) {
        Map<RuneType, Long> cooldowns = runeCooldowns.get(player.getUniqueId());
        if (cooldowns == null) return 0;

        Long lastUse = cooldowns.get(rune);
        if (lastUse == null) return 0;

        long timeLeft = (rune.getCooldownSeconds() * 1000L) - (System.currentTimeMillis() - lastUse);
        return Math.max(0, timeLeft / 1000);
    }

    private void applyCooldown(Player player, RuneType rune) {
        runeCooldowns.computeIfAbsent(player.getUniqueId(), k -> new HashMap<>()).put(rune, System.currentTimeMillis());
    }

    private int getRuneEnergyCost(RuneType rune) {
        switch (rune) {
            case FIRE: return 80;
            case WATER: return 70;
            case EARTH: return 90;
            case AIR: return 60;
            case DARKNESS: return 120;
            case LIGHT: return 100;
            case TIME: return 150;
            case SPACE: return 130;
            default: return 50;
        }
    }

    public void generateRandomRune(Player player) {
        RuneType[] runes = RuneType.values();
        RuneType randomRune = runes[random.nextInt(runes.length)];

        // Check if player already has this rune
        if (hasRune(player, randomRune)) {
            plugin.getEnergyManager().addEnergyExp(player, 50);
            player.sendMessage("§6Вы уже знаете эту руну! Получен опыт энергии: +50");
        } else {
            giveRune(player, randomRune);
        }
    }

    public String getPlayerRunesInfo(Player player) {
        Set<RuneType> runes = playerRunes.get(player.getUniqueId());

        if (runes == null || runes.isEmpty()) {
            return "§cУ вас нет изученных рун.";
        }

        StringBuilder info = new StringBuilder("§6=== Ваши руны ===\n");
        for (RuneType rune : runes) {
            info.append("§e").append(rune.getName()).append(" §7- ").append(rune.getDescription()).append("\n");
        }

        return info.toString();
    }

    public void clearCooldowns(Player player) {
        runeCooldowns.remove(player.getUniqueId());
    }
}
