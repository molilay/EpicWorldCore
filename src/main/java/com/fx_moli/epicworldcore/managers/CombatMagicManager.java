package com.fx_moli.epicworldcore.managers;

import com.fx_moli.epicworldcore.EpicWorldCore;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.*;

public class CombatMagicManager {
    private final EpicWorldCore plugin;
    private final Map<UUID, Long> combatCooldowns;
    private final Map<UUID, CombatMode> playerCombatModes;
    private final Map<UUID, List<MagicEffect>> activeEffects;
    private final Random random;

    public CombatMagicManager(EpicWorldCore plugin) {
        this.plugin = plugin;
        this.combatCooldowns = new HashMap<>();
        this.playerCombatModes = new HashMap<>();
        this.activeEffects = new HashMap<>();
        this.random = new Random();
    }

    public enum CombatMode {
        DESTRUCTION("Разрушение", "§cФокус на урон", Particle.FLAME),
        PROTECTION("Защита", "§bФокус на защиту", Particle.ENCHANT),
        SUPPORT("Поддержка", "§aФокус на лечение", Particle.HEART),
        CONTROL("Контроль", "§5Контроль поля боя", Particle.PORTAL),
        CHAOS("Хаос", "§8Непредсказуемая магия", Particle.LARGE_SMOKE);

        private final String name;
        private final String description;
        private final Particle particle;

        CombatMode(String name, String description, Particle particle) {
            this.name = name;
            this.description = description;
            this.particle = particle;
        }

        public String getName() { return name; }
        public String getDescription() { return description; }
        public Particle getParticle() { return particle; }
    }

    public static class MagicEffect {
        private final String name;
        private final int duration;
        private final int power;
        private final Runnable effect;

        public MagicEffect(String name, int duration, int power, Runnable effect) {
            this.name = name;
            this.duration = duration;
            this.power = power;
            this.effect = effect;
        }

        public String getName() { return name; }
        public int getDuration() { return duration; }
        public int getPower() { return power; }
        public Runnable getEffect() { return effect; }
    }

    // БОЕВЫЕ ЗАКЛИНАНИЯ

    public void castMagicMissile(Player player, Entity target) {
        if (!canCastSpell(player, "magic_missile", 25, 2)) return;

        player.sendMessage("§d✨ Магическая стрела!");

        new BukkitRunnable() {
            Location currentLoc = player.getEyeLocation();
            Vector direction = target.getLocation().subtract(currentLoc).toVector().normalize();
            int ticks = 0;

            @Override
            public void run() {
                if (ticks >= 40 || currentLoc.distance(target.getLocation()) < 2) {
                    // Impact
                    if (target instanceof LivingEntity) {
                        LivingEntity living = (LivingEntity) target;
                        double damage = getCombatDamage(player, 6.0);
                        living.damage(damage, player);

                        target.getWorld().spawnParticle(Particle.ENCHANTED_HIT, target.getLocation(), 20, 1, 1, 1, 0.1);
                        target.getWorld().playSound(target.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 2.0f);
                    }
                    cancel();
                    return;
                }

                currentLoc.add(direction.clone().multiply(0.8));
                currentLoc.getWorld().spawnParticle(Particle.ENCHANT, currentLoc, 3, 0.1, 0.1, 0.1, 0.1);

                ticks++;
            }
        }.runTaskTimer(plugin, 0L, 1L);

        consumeEnergy(player, 25);
        applyCombatCooldown(player, "magic_missile", 3);
    }

    public void castChainLightning(Player player) {
        if (!canCastSpell(player, "chain_lightning", 80, 8)) return;

        player.sendMessage("§e⚡ Цепная молния!");

        List<LivingEntity> targets = getNearbyEnemies(player, 12);
        if (targets.isEmpty()) {
            player.sendMessage("§cНет целей поблизости!");
            return;
        }

        // Chain lightning effect
        LivingEntity currentTarget = targets.get(0);
        chainLightningJump(player, currentTarget, targets, 0, 5);

        consumeEnergy(player, 80);
        applyCombatCooldown(player, "chain_lightning", 15);
    }

    private void chainLightningJump(Player caster, LivingEntity target, List<LivingEntity> allTargets, int jumps, int maxJumps) {
        if (jumps >= maxJumps || target == null) return;

        // Damage current target
        double damage = getCombatDamage(caster, 8.0 - (jumps * 1.0));
        target.damage(damage, caster);

        // Visual effects
        target.getWorld().spawnParticle(Particle.CRIT, target.getLocation(), 15, 1, 2, 1, 0.1);
        target.getWorld().playSound(target.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.8f, 1.5f);

        // Find next target
        LivingEntity nextTarget = null;
        double minDistance = Double.MAX_VALUE;

        for (LivingEntity entity : allTargets) {
            if (entity != target && entity.getLocation().distance(target.getLocation()) < 8) {
                double distance = entity.getLocation().distance(target.getLocation());
                if (distance < minDistance) {
                    minDistance = distance;
                    nextTarget = entity;
                }
            }
        }

        // Schedule next jump
        final LivingEntity finalNext = nextTarget;
        new BukkitRunnable() {
            @Override
            public void run() {
                chainLightningJump(caster, finalNext, allTargets, jumps + 1, maxJumps);
            }
        }.runTaskLater(plugin, 5L);
    }

    public void castBattleShield(Player player) {
        if (!canCastSpell(player, "battle_shield", 60, 10)) return;

        player.sendMessage("§b🛡️ Боевой щит!");

        // Stronger shield for combat
        player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 20 * 45, 3));
        player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 20 * 30, 2));
        player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 20 * 60, 0));

        // Reflective shield - damages attackers
        addActiveEffect(player, new MagicEffect("reflective_shield", 30, 2, () -> {
            // This will be handled in damage events
        }));

        // Visual shield effect
        createShieldBarrier(player, 30);

        consumeEnergy(player, 60);
        applyCombatCooldown(player, "battle_shield", 20);
    }

    public void castShadowStep(Player player) {
        if (!canCastSpell(player, "shadow_step", 40, 5)) return;

        player.sendMessage("§8👤 Теневой шаг!");

        // Invisibility and speed
        player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 20 * 8, 0));
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 20 * 8, 2));
        player.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 20 * 8, 1));

        // Shadow trail
        createShadowTrail(player, 8);

        // Next attack deals extra damage
        addActiveEffect(player, new MagicEffect("shadow_strike", 10, 3, () -> {
            // Handled in damage events
        }));

        consumeEnergy(player, 40);
        applyCombatCooldown(player, "shadow_step", 12);
    }

    public void castArcaneExplosion(Player player) {
        if (!canCastSpell(player, "arcane_explosion", 100, 15)) return;

        player.sendMessage("§5💥 Взрыв Тайной магии!");

        Location center = player.getLocation();

        // Warning phase
        for (int radius = 2; radius <= 8; radius += 2) {
            final int r = radius;
            new BukkitRunnable() {
                @Override
                public void run() {
                    for (int angle = 0; angle < 360; angle += 15) {
                        double radians = Math.toRadians(angle);
                        double x = Math.cos(radians) * r;
                        double z = Math.sin(radians) * r;

                        Location particleLoc = center.clone().add(x, 0.5, z);
                        center.getWorld().spawnParticle(Particle.ENCHANT, particleLoc, 5, 0.2, 0.2, 0.2, 0.1);
                    }
                }
            }.runTaskLater(plugin, radius * 5L);
        }

        // Main explosion
        new BukkitRunnable() {
            @Override
            public void run() {
                center.getWorld().spawnParticle(Particle.EXPLOSION, center, 20, 6, 2, 6, 0);
                center.getWorld().playSound(center, Sound.ENTITY_GENERIC_EXPLODE, 2.0f, 0.8f);

                // Damage all enemies in range
                for (Entity entity : center.getWorld().getNearbyEntities(center, 8, 4, 8)) {
                    if (entity instanceof LivingEntity && entity != player) {
                        LivingEntity living = (LivingEntity) entity;
                        double distance = entity.getLocation().distance(center);
                        double damage = getCombatDamage(player, 15.0 * (1.0 - distance / 8.0));

                        living.damage(damage, player);
                        living.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 20 * 5, 2));
                    }
                }
            }
        }.runTaskLater(plugin, 40L);

        consumeEnergy(player, 100);
        applyCombatCooldown(player, "arcane_explosion", 25);
    }

    public void castLifeDrain(Player player, LivingEntity target) {
        if (!canCastSpell(player, "life_drain", 50, 8)) return;

        player.sendMessage("§4🩸 Похищение жизни!");

        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (ticks >= 60 || !target.isValid() || target.getLocation().distance(player.getLocation()) > 15) {
                    cancel();
                    return;
                }

                // Drain life
                double drainAmount = 2.0;
                target.damage(drainAmount, player);

                // Heal player
                double currentHealth = player.getHealth();
                double maxHealth = player.getMaxHealth();
                player.setHealth(Math.min(maxHealth, currentHealth + drainAmount * 0.7));

                // Visual connection
                drawLifeDrainBeam(player.getLocation(), target.getLocation());

                ticks += 5;
            }
        }.runTaskTimer(plugin, 0L, 5L);

        consumeEnergy(player, 50);
        applyCombatCooldown(player, "life_drain", 18);
    }

    // БОЕВЫЕ РЕЖИМЫ

    public void setCombatMode(Player player, CombatMode mode) {
        playerCombatModes.put(player.getUniqueId(), mode);
        player.sendMessage("§6⚔️ Режим боя: " + mode.getName());
        player.sendMessage("§7" + mode.getDescription());

        // Apply mode effects
        switch (mode) {
            case DESTRUCTION:
                player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 20 * 300, 0));
                break;
            case PROTECTION:
                player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 20 * 300, 0));
                break;
            case SUPPORT:
                player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 20 * 300, 0));
                break;
            case CONTROL:
                player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 20 * 300, 0));
                break;
            case CHAOS:
                // Random effect every 30 seconds
                startChaosMode(player);
                break;
        }

        // Visual effect
        player.getWorld().spawnParticle(mode.getParticle(), player.getLocation().add(0, 2, 0), 30, 1, 1, 1, 0.1);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.5f);
    }

    private void startChaosMode(Player player) {
        new BukkitRunnable() {
            @Override
            public void run() {
                if (!player.isOnline() || getCombatMode(player) != CombatMode.CHAOS) {
                    cancel();
                    return;
                }

                // Random chaos effect
                PotionEffectType[] effects = {
                    PotionEffectType.SPEED, PotionEffectType.STRENGTH, PotionEffectType.JUMP_BOOST,
                    PotionEffectType.RESISTANCE, PotionEffectType.FIRE_RESISTANCE, PotionEffectType.WATER_BREATHING
                };

                PotionEffectType effect = effects[random.nextInt(effects.length)];
                player.addPotionEffect(new PotionEffect(effect, 20 * 30, random.nextInt(2)));

                player.sendMessage("§8🌀 Хаос дарует: " + effect.getName());
                player.getWorld().spawnParticle(Particle.LARGE_SMOKE, player.getLocation(), 10, 1, 1, 1, 0.1);
            }
        }.runTaskTimer(plugin, 600L, 600L); // Every 30 seconds
    }

    // UTILITY METHODS

    private boolean canCastSpell(Player player, String spell, int energyCost, int cooldown) {
        // Check energy
        if (plugin.getEnergyManager().getPlayerEnergy(player) < energyCost) {
            player.sendMessage("§cНедостаточно энергии! Требуется: " + energyCost);
            return false;
        }

        // Check cooldown
        if (isOnCooldown(player, spell)) {
            player.sendMessage("§c" + spell + " перезаряжается!");
            return false;
        }

        // Check staff
        if (plugin.getStaffManager() != null && !plugin.getStaffManager().canUseSpell(player, spell)) {
            return false;
        }

        return true;
    }

    private void consumeEnergy(Player player, int amount) {
        // Apply staff discounts if available
        int finalCost = amount;
        if (plugin.getStaffManager() != null) {
            finalCost = plugin.getStaffManager().calculateEnergyCost(player, "combat", amount);
        }

        plugin.getEnergyManager().useEnergy(player, finalCost);
    }

    private double getCombatDamage(Player player, double baseDamage) {
        CombatMode mode = getCombatMode(player);
        double multiplier = 1.0;

        if (mode == CombatMode.DESTRUCTION) {
            multiplier = 1.5;
        } else if (mode == CombatMode.CHAOS) {
            multiplier = 0.5 + random.nextDouble(); // 0.5 - 1.5x random
        }

        return baseDamage * multiplier;
    }

    private List<LivingEntity> getNearbyEnemies(Player player, double radius) {
        List<LivingEntity> enemies = new ArrayList<>();

        for (Entity entity : player.getWorld().getNearbyEntities(player.getLocation(), radius, radius, radius)) {
            if (entity instanceof LivingEntity && entity != player) {
                enemies.add((LivingEntity) entity);
            }
        }

        return enemies;
    }

    private void createShieldBarrier(Player player, int duration) {
        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (ticks >= duration * 20 || !player.isOnline()) {
                    cancel();
                    return;
                }

                Location loc = player.getLocation();
                for (int i = 0; i < 360; i += 30) {
                    double radians = Math.toRadians(i + ticks * 5);
                    double x = Math.cos(radians) * 2.5;
                    double z = Math.sin(radians) * 2.5;

                    Location particleLoc = loc.clone().add(x, 1, z);
                    player.getWorld().spawnParticle(Particle.ENCHANT, particleLoc, 2, 0.1, 0.1, 0.1, 0);
                }

                ticks++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private void createShadowTrail(Player player, int duration) {
        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (ticks >= duration * 20 || !player.isOnline()) {
                    cancel();
                    return;
                }

                Location loc = player.getLocation();
                player.getWorld().spawnParticle(Particle.LARGE_SMOKE, loc, 5, 0.5, 0.1, 0.5, 0.02);

                ticks++;
            }
        }.runTaskTimer(plugin, 0L, 2L);
    }

    private void drawLifeDrainBeam(Location from, Location to) {
        Vector direction = to.toVector().subtract(from.toVector()).normalize();
        double distance = from.distance(to);

        for (double d = 0; d < distance; d += 0.5) {
            Location point = from.clone().add(direction.clone().multiply(d));
            from.getWorld().spawnParticle(Particle.DUST, point, 1, 0, 0, 0, 0, new Particle.DustOptions(Color.RED, 1.0f));
        }
    }

    private boolean isOnCooldown(Player player, String spell) {
        String key = player.getUniqueId() + ":" + spell;
        Long lastUse = combatCooldowns.get(player.getUniqueId());
        return lastUse != null && System.currentTimeMillis() - lastUse < 1000;
    }

    private void applyCombatCooldown(Player player, String spell, int seconds) {
        combatCooldowns.put(player.getUniqueId(), System.currentTimeMillis());
    }

    private void addActiveEffect(Player player, MagicEffect effect) {
        activeEffects.computeIfAbsent(player.getUniqueId(), k -> new ArrayList<>()).add(effect);
    }

    public CombatMode getCombatMode(Player player) {
        return playerCombatModes.getOrDefault(player.getUniqueId(), CombatMode.DESTRUCTION);
    }

    public List<MagicEffect> getActiveEffects(Player player) {
        return activeEffects.getOrDefault(player.getUniqueId(), new ArrayList<>());
    }

    public void clearCombatData(Player player) {
        playerCombatModes.remove(player.getUniqueId());
        combatCooldowns.remove(player.getUniqueId());
        activeEffects.remove(player.getUniqueId());
    }

    public String getCombatInfo(Player player) {
        CombatMode mode = getCombatMode(player);
        List<MagicEffect> effects = getActiveEffects(player);

        StringBuilder info = new StringBuilder("§6§l=== БОЕВАЯ МАГИЯ ===\n");
        info.append("§eРежим: ").append(mode.getName()).append("\n");
        info.append("§7").append(mode.getDescription()).append("\n\n");

        info.append("§eАктивные эффекты: ").append(effects.size()).append("\n");
        for (MagicEffect effect : effects) {
            info.append("§7• ").append(effect.getName()).append(" (").append(effect.getDuration()).append("с)\n");
        }

        info.append("\n§6Доступные заклинания:\n");
        info.append("§7• Магическая стрела (25 энергии)\n");
        info.append("§7• Цепная молния (80 энергии)\n");
        info.append("§7• Боевой щит (60 энергии)\n");
        info.append("§7• Теневой шаг (40 энергии)\n");
        info.append("§7• Взрыв магии (100 энергии)\n");
        info.append("§7• Похищение жизни (50 энергии)\n");

        return info.toString();
    }
}
