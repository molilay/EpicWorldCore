package com.fx_moli.epicworldcore.managers;

import com.fx_moli.epicworldcore.EpicWorldCore;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.FallingBlock;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Collection;

public class MagicManager {
    private final EpicWorldCore plugin;
    private final Map<UUID, Map<String, Long>> cooldowns;

    public MagicManager(EpicWorldCore plugin) {
        this.plugin = plugin;
        this.cooldowns = new HashMap<>();
    }


    public void handlePlayerInteract(PlayerInteractEvent event) {

        Player player = event.getPlayer();

        ItemStack item = event.getItem();




        // Only react to right-click actions

        Action action = event.getAction();

        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {

            return;

        }



        if (item == null || item.getType() == Material.AIR) return;



        // Treat normal block placement (no magic) unless player explicitly holds a staff or is sneaking

        if (action == Action.RIGHT_CLICK_BLOCK && item.getType().isBlock() && !player.isSneaking()) {

            return;

        }



        // Determine if player is holding a magic staff in main hand
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        boolean holdingStaff = plugin.getStaffManager() != null && plugin.getStaffManager().isStaff(mainHand);

        // New spell casting system with energy costs

        String spellName = getSpellFromItem(item.getType());



        if (spellName != null) {
            // If not holding a staff, do not intercept vanilla behavior (no messages)
            if (!holdingStaff) {
                return;
            }

            // Only check for staff when trying to cast a spell
            if (!canUseSpell(player, spellName)) {
                return;
            }
            if (!isOnCooldown(player, spellName)) {
                int energyCost = calculateSpellEnergyCost(player, spellName);
                if (plugin.getEnergyManager().useEnergy(player, energyCost)) {
                    castSpell(player, spellName);
                    applyCooldown(player, spellName, getSpellCooldown(spellName));
                    player.sendMessage("§a✨ " + getSpellDisplayName(spellName) + " §7(-" + energyCost + " энергии)");
                } else {
                    player.sendMessage("§cНедостаточно энергии! Требуется: " + energyCost);
                }
            } else {
                player.sendMessage("§c" + getSpellDisplayName(spellName) + " перезаряжается!");
            }
        }
    }

    public void handlePlayerSwap(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        ItemStack offHand = event.getOffHandItem();

        if (offHand != null && offHand.getType() == Material.SHIELD && plugin.getConfig().getBoolean("magic.enable-shield", true)) {
            if (!isOnCooldown(player, "shield")) {
                castShield(player);
                applyCooldown(player, "shield", 10);
            } else {
                player.sendMessage("§cЩит перезаряжается!");
            }
        }

        if (offHand != null && offHand.getType() == Material.GOLDEN_APPLE && plugin.getConfig().getBoolean("magic.enable-heal", true)) {
            if (!isOnCooldown(player, "heal")) {
                castHeal(player);
                applyCooldown(player, "heal", 15);
            } else {
                player.sendMessage("§cИсцеление перезаряжается!");
            }
        }
    }

    public void castFireball(Player player) {
        org.bukkit.entity.Fireball fireball = player.launchProjectile(org.bukkit.entity.Fireball.class);
        fireball.setYield(2.0f);
        fireball.setIsIncendiary(false);
        fireball.setVelocity(player.getLocation().getDirection().multiply(1.5));

        // Visual and sound effects
        player.getWorld().spawnParticle(Particle.FLAME, player.getLocation().add(0, 1.5, 0), 20, 0.5, 0.5, 0.5, 0.02);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_GHAST_SHOOT, 1.0f, 1.0f);
        player.sendMessage("§6Огненный шар запущен!");
    }

    public void castTeleport(Player player) {
        Location currentLoc = player.getLocation();
        Vector direction = currentLoc.getDirection().multiply(8);
        Location targetLoc = currentLoc.clone().add(direction);

        // Find safe teleport location
        targetLoc = findSafeTeleportLocation(targetLoc);

        if (targetLoc != null) {
            // Effects at old location
            player.getWorld().spawnParticle(Particle.PORTAL, currentLoc, 30, 0.5, 1, 0.5, 0.5);
            player.getWorld().playSound(currentLoc, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f);

            // Teleport
            player.teleport(targetLoc);

            // Effects at new location
            player.getWorld().spawnParticle(Particle.PORTAL, targetLoc, 30, 0.5, 1, 0.5, 0.5);
            player.getWorld().playSound(targetLoc, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.2f);
            player.sendMessage("§dТелепортация выполнена!");
        } else {
            player.sendMessage("§cНевозможно телепортироваться в это место!");
        }
    }

    public void castShield(Player player) {
        // Give absorption and resistance
        player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 20 * 30, 1)); // 30 seconds
        player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 20 * 15, 0)); // 15 seconds

        // Visual effects
        player.getWorld().spawnParticle(Particle.ENCHANT, player.getLocation().add(0, 1, 0), 50, 1, 2, 1, 0.3);
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 1.5f);
        player.sendMessage("§bМагический щит активирован!");

        // Create protective barrier around player
        createProtectiveBarrier(player);
    }

    public void castLightning(Player player) {
        Location targetLoc = player.getTargetBlock(null, 50).getLocation();

        // Strike lightning
        player.getWorld().strikeLightning(targetLoc);

        // Damage nearby entities
        for (Entity entity : player.getWorld().getNearbyEntities(targetLoc, 3, 3, 3)) {
            if (entity instanceof LivingEntity && entity != player) {
                LivingEntity living = (LivingEntity) entity;
                living.damage(8.0, player);
            }
        }

        player.sendMessage("§eМолния поражает цель!");
    }

    public void castHeal(Player player) {
        // Heal player
        double maxHealth = player.getMaxHealth();
        double currentHealth = player.getHealth();
        double healAmount = Math.min(8.0, maxHealth - currentHealth);

        if (healAmount > 0) {
            player.setHealth(currentHealth + healAmount);
            player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 20 * 10, 1));

            // Visual effects
            player.getWorld().spawnParticle(Particle.HEART, player.getLocation().add(0, 2, 0), 10, 0.5, 0.5, 0.5, 0);
            player.getWorld().playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.8f);
            player.sendMessage("§aВы исцелены!");
        } else {
            player.sendMessage("§cВы уже полностью здоровы!");
        }
    }

    // New spell: Frost Nova - freezes nearby enemies
    public void castFrostNova(Player player) {
        if (!isOnCooldown(player, "frostnova")) {
            if (!plugin.getEnergyManager().useEnergy(player, 60)) {
                player.sendMessage("§cНедостаточно энергии для заморозки!");
                return;
            }

            Location loc = player.getLocation();

            // Freeze nearby enemies
            for (Entity entity : player.getWorld().getNearbyEntities(loc, 8, 4, 8)) {
                if (entity instanceof LivingEntity && entity != player) {
                    LivingEntity living = (LivingEntity) entity;
                    living.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 20 * 8, 2));
                    living.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 20 * 5, 1));
                    living.damage(3.0, player);
                }
            }

            // Visual effects
            for (int i = 0; i < 360; i += 15) {
                double radians = Math.toRadians(i);
                double x = Math.cos(radians) * 6;
                double z = Math.sin(radians) * 6;
                Location particleLoc = loc.clone().add(x, 1, z);
                player.getWorld().spawnParticle(Particle.ITEM_SNOWBALL, particleLoc, 5, 0.2, 0.2, 0.2, 0);
            }

            player.getWorld().playSound(loc, Sound.BLOCK_GLASS_BREAK, 1.0f, 0.5f);
            player.sendMessage("§bЛедяная волна заморозила врагов!");
            applyCooldown(player, "frostnova", 12);
        } else {
            player.sendMessage("§cЗаморозка перезаряжается!");
        }
    }

    // New spell: Wind Dash - fast movement with particles
    public void castWindDash(Player player) {
        if (!isOnCooldown(player, "winddash")) {
            if (!plugin.getEnergyManager().useEnergy(player, 30)) {
                player.sendMessage("§cНедостаточно энергии для рывка!");
                return;
            }

            Vector direction = player.getLocation().getDirection().multiply(3);
            player.setVelocity(direction);

            // Create wind trail
            new BukkitRunnable() {
                int ticks = 0;
                @Override
                public void run() {
                    if (ticks >= 20 || !player.isOnline()) {
                        cancel();
                        return;
                    }

                    player.getWorld().spawnParticle(Particle.CLOUD,
                        player.getLocation().add(0, 1, 0), 3, 0.3, 0.3, 0.3, 0);
                    ticks++;
                }
            }.runTaskTimer(plugin, 0L, 1L);

            player.getWorld().playSound(player.getLocation(), Sound.ENTITY_BAT_TAKEOFF, 1.0f, 1.5f);
            player.sendMessage("§fВетряной рывок!");
            applyCooldown(player, "winddash", 6);
        } else {
            player.sendMessage("§cВетряной рывок перезаряжается!");
        }
    }

    private boolean isOnCooldown(Player player, String spell) {
        UUID playerId = player.getUniqueId();
        Map<String, Long> playerCooldowns = cooldowns.get(playerId);

        if (playerCooldowns == null) return false;

        Long lastUse = playerCooldowns.get(spell);
        if (lastUse == null) return false;

        long cooldownTime = getCooldownTime(spell) * 1000L; // Convert to milliseconds
        return System.currentTimeMillis() - lastUse < cooldownTime;
    }

    private void applyCooldown(Player player, String spell, int seconds) {
        UUID playerId = player.getUniqueId();
        cooldowns.computeIfAbsent(playerId, k -> new HashMap<>()).put(spell, System.currentTimeMillis());
    }


    private long getCooldownTime(String spell) {

        // Prefer modern config path "magic.spells.<spell>.cooldown", fallback to hardcoded defaults
        String path = "magic.spells." + spell.toLowerCase() + ".cooldown";
        if (plugin.getConfig().isInt(path)) {
            return plugin.getConfig().getInt(path);
        }
        return getSpellCooldown(spell);
    }


    private int getEnergyCost(Material item) {
        switch (item) {
            case SNOWBALL: return 20; // Fireball
            case ENDER_PEARL: return 50; // Teleport
            case BLAZE_ROD: return 75; // Lightning
            case SHIELD: return 30; // Shield
            case GOLDEN_APPLE: return 40; // Heal
            case ICE: return 60; // Frost Nova
            case FEATHER: return 30; // Wind Dash
            default: return 0;
        }
    }

    private Location findSafeTeleportLocation(Location target) {
        // Check if target location is safe
        for (int y = -2; y <= 2; y++) {
            Location checkLoc = target.clone().add(0, y, 0);
            if (isSafeLocation(checkLoc)) {
                return checkLoc;
            }
        }
        return null;
    }

    private boolean isSafeLocation(Location loc) {
        Material blockType = loc.getBlock().getType();
        Material blockAbove = loc.clone().add(0, 1, 0).getBlock().getType();
        Material blockBelow = loc.clone().add(0, -1, 0).getBlock().getType();

        return !blockType.isSolid() && !blockAbove.isSolid() && blockBelow.isSolid();
    }

    private void createProtectiveBarrier(Player player) {
        new BukkitRunnable() {
            int duration = 0;

            @Override
            public void run() {
                if (duration >= 30 || !player.isOnline()) { // 30 seconds
                    cancel();
                    return;
                }

                Location loc = player.getLocation();
                // Create particle circle around player
                for (int i = 0; i < 360; i += 10) {
                    double radians = Math.toRadians(i);
                    double x = Math.cos(radians) * 2;
                    double z = Math.sin(radians) * 2;

                    Location particleLoc = loc.clone().add(x, 1, z);
                    player.getWorld().spawnParticle(Particle.ENCHANT, particleLoc, 1, 0, 0, 0, 0);
                }

                duration++;
            }
        }.runTaskTimer(plugin, 0L, 20L); // Every second
    }

    // NEW POWERFUL SPELLS

    public void castMeteor(Player player) {
        Location targetLoc = player.getTargetBlock(null, 100).getLocation();
        Location spawnLoc = targetLoc.clone().add(0, 50, 0);

        player.sendMessage("§6☄️ Метеор призван с небес!");

        // Create meteor effect
        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (ticks >= 40) { // 2 seconds fall time
                    // Meteor impact
                    targetLoc.getWorld().spawnParticle(Particle.EXPLOSION, targetLoc, 20, 5, 5, 5, 0);
                    targetLoc.getWorld().playSound(targetLoc, Sound.ENTITY_GENERIC_EXPLODE, 2.0f, 0.5f);

                    // Damage nearby entities
                    for (Entity entity : targetLoc.getWorld().getNearbyEntities(targetLoc, 8, 8, 8)) {
                        if (entity instanceof LivingEntity && entity != player) {
                            LivingEntity living = (LivingEntity) entity;
                            living.damage(15.0, player);
                            living.setFireTicks(100);
                        }
                    }

                    // Create fire blocks
                    for (int x = -3; x <= 3; x++) {
                        for (int z = -3; z <= 3; z++) {
                            if (Math.random() < 0.3) {
                                Location fireLoc = targetLoc.clone().add(x, 1, z);
                                if (fireLoc.getBlock().getType() == Material.AIR) {
                                    fireLoc.getBlock().setType(Material.FIRE);
                                }
                            }
                        }
                    }

                    cancel();
                    return;
                }

                // Falling meteor particles
                double progress = (double) ticks / 40.0;
                Location currentLoc = spawnLoc.clone().add(0, -progress * 50, 0);

                targetLoc.getWorld().spawnParticle(Particle.FLAME, currentLoc, 10, 1, 1, 1, 0.1);
                targetLoc.getWorld().spawnParticle(Particle.LARGE_SMOKE, currentLoc, 5, 0.5, 0.5, 0.5, 0.05);
                targetLoc.getWorld().playSound(currentLoc, Sound.ENTITY_BLAZE_SHOOT, 0.5f, 0.8f);

                ticks++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    public void castTimeWarp(Player player) {
        player.sendMessage("§d⏰ Время искажается вокруг вас!");

        // Self buffs
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 20 * 30, 3));
        player.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, 20 * 30, 2));
        player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 20 * 20, 2));

        // Slow nearby enemies significantly
        for (Entity entity : player.getWorld().getNearbyEntities(player.getLocation(), 15, 8, 15)) {
            if (entity instanceof LivingEntity && entity != player) {
                LivingEntity living = (LivingEntity) entity;
                living.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 20 * 45, 4));
                living.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, 20 * 45, 3));
                living.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 20 * 30, 2));
            }
        }

        // Visual effects
        new BukkitRunnable() {
            int duration = 0;

            @Override
            public void run() {
                if (duration >= 60 || !player.isOnline()) { // 3 seconds
                    cancel();
                    return;
                }

                Location loc = player.getLocation();
                for (int i = 0; i < 360; i += 20) {
                    double radians = Math.toRadians(i + duration * 10);
                    double x = Math.cos(radians) * (5 + Math.sin(duration * 0.2) * 2);
                    double z = Math.sin(radians) * (5 + Math.sin(duration * 0.2) * 2);
                    double y = Math.sin(duration * 0.3) * 2;

                    Location particleLoc = loc.clone().add(x, y + 2, z);
                    player.getWorld().spawnParticle(Particle.PORTAL, particleLoc, 2, 0.1, 0.1, 0.1, 0.5);
                }

                if (duration % 10 == 0) {
                    player.getWorld().playSound(player.getLocation(), Sound.BLOCK_PORTAL_AMBIENT, 0.8f, 1.5f);
                }

                duration++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    public void castVoidStrike(Player player) {
        player.sendMessage("§5🌌 Сила Пустоты поражает врагов!");

        Location center = player.getLocation();

        // Create void rifts around player
        for (int i = 0; i < 8; i++) {
            double angle = (2 * Math.PI * i) / 8;
            double x = Math.cos(angle) * 10;
            double z = Math.sin(angle) * 10;

            Location riftLoc = center.clone().add(x, 0, z);

            // Find ground level
            for (int y = 5; y >= -5; y--) {
                Location checkLoc = riftLoc.clone().add(0, y, 0);
                if (checkLoc.getBlock().getType().isSolid()) {
                    riftLoc = checkLoc.clone().add(0, 1, 0);
                    break;
                }
            }

            final Location finalRiftLoc = riftLoc;
            final int riftIndex = i;

            new BukkitRunnable() {
                int lifetime = 0;

                @Override
                public void run() {
                    if (lifetime >= 100) { // 5 seconds
                        cancel();
                        return;
                    }

                    // Void rift effects
                    finalRiftLoc.getWorld().spawnParticle(Particle.PORTAL, finalRiftLoc.add(0, 1, 0), 15, 1, 2, 1, 1);
                    finalRiftLoc.getWorld().spawnParticle(Particle.END_ROD, finalRiftLoc, 5, 0.5, 1, 0.5, 0.1);

                    // Damage and pull entities towards rift
                    for (Entity entity : finalRiftLoc.getWorld().getNearbyEntities(finalRiftLoc, 4, 4, 4)) {
                        if (entity instanceof LivingEntity && entity != player) {
                            LivingEntity living = (LivingEntity) entity;
                            living.damage(8.0, player);

                            // Pull towards rift
                            Vector direction = finalRiftLoc.toVector().subtract(entity.getLocation().toVector()).normalize();
                            entity.setVelocity(direction.multiply(0.5));

                            // Void effects
                            living.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 20 * 3, 1));
                            living.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 20 * 2, 0));
                        }
                    }

                    if (lifetime % 10 == riftIndex * 2) {
                        finalRiftLoc.getWorld().playSound(finalRiftLoc, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 0.5f);
                    }

                    lifetime++;
                }
            }.runTaskTimer(plugin, riftIndex * 10L, 2L);
        }

        // Central void explosion after delay
        new BukkitRunnable() {
            @Override
            public void run() {
                center.getWorld().spawnParticle(Particle.EXPLOSION, center, 30, 8, 3, 8, 0);
                center.getWorld().playSound(center, Sound.ENTITY_WITHER_DEATH, 1.5f, 0.8f);

                for (Entity entity : center.getWorld().getNearbyEntities(center, 12, 6, 12)) {
                    if (entity instanceof LivingEntity && entity != player) {
                        LivingEntity living = (LivingEntity) entity;
                        living.damage(20.0, player);
                        living.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 20 * 10, 2));
                    }
                }
            }
        }.runTaskLater(plugin, 60L);
    }


    // New advanced spells implementations

    // Chain Lightning: strikes initial target, then jumps to nearby targets with reduced damage
    public void castChainLightning(Player player) {
        Location start = player.getTargetBlock(null, 40).getLocation();
        LivingEntity first = null;
        double firstDist = Double.MAX_VALUE;

        // Find first target near the aimed location
        for (Entity e : start.getWorld().getNearbyEntities(start, 3, 3, 3)) {
            if (e instanceof LivingEntity && e != player) {
                double d = e.getLocation().distanceSquared(start);
                if (d < firstDist) {
                    firstDist = d;
                    first = (LivingEntity) e;
                }
            }
        }

        if (first == null) {
            player.sendMessage("§cНет цели для цепной молнии!");
            return;
        }

        // Visual strike on first target
        start.getWorld().strikeLightningEffect(first.getLocation());
        first.damage(10.0, player);
        start.getWorld().playSound(first.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0f, 1.2f);

        // Chain jumps
        LivingEntity current = first;
        double damage = 8.0;
        int jumps = 4;
        for (int i = 0; i < jumps; i++) {
            LivingEntity next = null;
            double best = Double.MAX_VALUE;

            for (Entity e : current.getWorld().getNearbyEntities(current.getLocation(), 8, 4, 8)) {
                if (e instanceof LivingEntity && e != player && e != current) {
                    LivingEntity le = (LivingEntity) e;
                    double d = le.getLocation().distanceSquared(current.getLocation());
                    if (d < best) {
                        best = d;
                        next = le;
                    }
                }
            }

            if (next == null) break;

            // Visual arc using particles
            Location a = current.getLocation().add(0, 1, 0);
            Location b = next.getLocation().add(0, 1, 0);
            Vector step = b.clone().subtract(a).toVector().multiply(1.0 / 10.0);
            Location iter = a.clone();
            for (int s = 0; s < 10; s++) {
                iter.add(step);
                current.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, iter, 3, 0.05, 0.05, 0.05, 0.01);
            }

            next.getWorld().strikeLightningEffect(next.getLocation());
            next.damage(damage, player);
            next.getWorld().playSound(next.getLocation(), Sound.ENTITY_ZOMBIE_VILLAGER_CONVERTED, 0.7f, 1.8f);

            current = next;
            damage = Math.max(2.0, damage - 2.0);
        }

        player.sendMessage("§e⚡ Цепная молния поражает врагов!");
    }

    // Earth Wall: creates temporary cobblestone wall in front of the player (only in air blocks)
    public void castEarthWall(Player player) {
        Location base = player.getLocation();
        Vector dir = base.getDirection().normalize();
        // Center of wall 3 blocks ahead
        Location center = base.clone().add(dir.clone().multiply(3)).add(0, 0, 0);

        // Build a 5x3 wall (width x height), only where air
        java.util.List<Location> placed = new java.util.ArrayList<>();
        for (int y = 0; y < 3; y++) {
            for (int x = -2; x <= 2; x++) {
                // perpendicular vector on XZ plane
                Vector right = new Vector(-dir.getZ(), 0, dir.getX()); // rotate 90 deg
                Location blockLoc = center.clone().add(right.clone().multiply(x)).add(0, y, 0);
                if (blockLoc.getBlock().getType() == Material.AIR) {
                    blockLoc.getBlock().setType(Material.COBBLESTONE);
                    placed.add(blockLoc.clone());
                }
            }
        }

        // Visuals
        base.getWorld().playSound(center, Sound.BLOCK_STONE_PLACE, 1.0f, 0.8f);
        base.getWorld().spawnParticle(Particle.BLOCK, center, 20, 2, 1, 2, 0.1, Material.COBBLESTONE.createBlockData());
        player.sendMessage("§7🧱 Земляная стена воздвигнута!");

        // Revert after 10 seconds
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Location l : placed) {
                    if (l.getBlock().getType() == Material.COBBLESTONE) {
                        l.getBlock().setType(Material.AIR);
                        l.getWorld().spawnParticle(Particle.CRIT, l.clone().add(0.5, 0.5, 0.5), 5, 0.2, 0.2, 0.2, 0.01);
                    }
                }
                center.getWorld().playSound(center, Sound.BLOCK_STONE_BREAK, 1.0f, 1.2f);
            }
        }.runTaskLater(plugin, 20L * 10);
    }

    // Summon Wolf: summons 2 loyal wolves to assist the player
    public void castSummonWolf(Player player) {
        for (int i = 0; i < 2; i++) {
            Location spawn = player.getLocation().clone().add((Math.random() - 0.5) * 2.0, 0, (Math.random() - 0.5) * 2.0);
            org.bukkit.entity.Wolf wolf = player.getWorld().spawn(spawn, org.bukkit.entity.Wolf.class);
            wolf.setOwner(player);
            wolf.setAdult();
            wolf.setHealth(20.0);
            wolf.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 20 * 60, 1));
            wolf.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 20 * 60, 0));
            wolf.getWorld().spawnParticle(Particle.HEART, wolf.getLocation().add(0, 1, 0), 5, 0.3, 0.3, 0.3, 0.01);
        }
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_WOLF_HOWL, 1.0f, 1.0f);
        player.sendMessage("§f🐺 Призваны волчьи союзники!");
    }

    // Gravity Well: pulls enemies into a point with slow effect for a duration
    public void castGravityWell(Player player) {
        Location center = player.getTargetBlock(null, 20).getLocation();
        player.sendMessage("§8⚫ Гравитационная воронка активирована!");

        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (ticks >= 20 * 6) { // 6 seconds
                    cancel();
                    return;
                }

                center.getWorld().spawnParticle(Particle.PORTAL, center.clone().add(0, 1, 0), 10, 1, 1, 1, 0.2);
                center.getWorld().playSound(center, Sound.BLOCK_END_PORTAL_FRAME_FILL, 0.4f, 0.5f + (ticks % 10) * 0.05f);

                for (Entity e : center.getWorld().getNearbyEntities(center, 6, 6, 6)) {
                    if (e instanceof LivingEntity && e != player) {
                        LivingEntity le = (LivingEntity) e;
                        Vector pull = center.toVector().subtract(le.getLocation().toVector()).normalize().multiply(0.25);
                        le.setVelocity(le.getVelocity().add(pull));
                        le.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 10, 2));
                    }
                }

                ticks++;
            }
        }.runTaskTimer(plugin, 0L, 2L);
    }

    // Phoenix: empowers the caster with strong survivability and fire mastery
    public void castPhoenix(Player player) {
        player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 20 * 45, 0));
        player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 20 * 15, 2));
        player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 20 * 20, 1));
        player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 20 * 30, 2));
        player.setFireTicks(0);

        Location loc = player.getLocation();
        loc.getWorld().spawnParticle(Particle.FLAME, loc.add(0, 1, 0), 80, 1.2, 1.2, 1.2, 0.02);
        loc.getWorld().playSound(loc, Sound.ITEM_TOTEM_USE, 1.0f, 1.2f);
        player.sendMessage("§6🔥 Феникс восстает из пепла, даруя вам силу!");
    }

    // Helper methods for new spell system



    private String getSpellFromItem(Material material) {

        switch (material) {

            case SNOWBALL: return "fireball";

            case ENDER_PEARL: return "teleport";

            case BLAZE_ROD: return "lightning";

            case ICE: return "frostnova";

            case FEATHER: return "winddash";

            case NETHER_STAR: return "meteor";

            case CLOCK: return "timewarp";

            case CHORUS_FRUIT: return "voidstrike";

            // New spell triggers (items chosen to avoid conflict with common building blocks)
            case PRISMARINE_SHARD: return "chainlightning";
            case CLAY_BALL: return "earthwall";
            case BONE: return "summonwolf";
            case AMETHYST_SHARD: return "gravitywell";
            case GHAST_TEAR: return "phoenix";
            default: return null;
        }

    }



    private void castSpell(Player player, String spell) {

        switch (spell.toLowerCase()) {

            case "fireball": castFireball(player); break;

            case "teleport": castTeleport(player); break;

            case "lightning": castLightning(player); break;

            case "heal": castHeal(player); break;

            case "shield": castShield(player); break;

            case "frostnova": castFrostNova(player); break;

            case "winddash": castWindDash(player); break;

            case "meteor": castMeteor(player); break;

            case "timewarp": castTimeWarp(player); break;

            case "voidstrike": castVoidStrike(player); break;

            // New spells
            case "chainlightning": castChainLightning(player); break;
            case "earthwall": castEarthWall(player); break;
            case "summonwolf": castSummonWolf(player); break;
            case "gravitywell": castGravityWell(player); break;
            case "phoenix": castPhoenix(player); break;
        }

    }



    private String getSpellDisplayName(String spell) {

        switch (spell.toLowerCase()) {

            case "fireball": return "Огненный шар";

            case "teleport": return "Телепортация";

            case "lightning": return "Молния";

            case "heal": return "Исцеление";

            case "shield": return "Магический щит";

            case "frostnova": return "Ледяная волна";

            case "winddash": return "Ветряной рывок";

            case "meteor": return "Метеор";

            case "timewarp": return "Искажение времени";

            case "voidstrike": return "Удар Пустоты";

            // New spell names
            case "chainlightning": return "Цепная молния";
            case "earthwall": return "Земляная стена";
            case "summonwolf": return "Призыв волка";
            case "gravitywell": return "Гравитационная воронка";
            case "phoenix": return "Феникс";
            default: return spell;
        }

    }



    private int getSpellCooldown(String spell) {

        String path = "magic.spells." + spell.toLowerCase() + ".cooldown";
        if (plugin.getConfig().isInt(path)) {

            return plugin.getConfig().getInt(path);
        }
        switch (spell.toLowerCase()) {
            case "fireball": return 3;

            case "teleport": return 5;

            case "lightning": return 8;

            case "heal": return 15;

            case "shield": return 10;

            case "frostnova": return 12;

            case "winddash": return 6;

            case "meteor": return 30;

            case "timewarp": return 45;

            case "voidstrike": return 60;

            // Defaults for new spells
            case "chainlightning": return 12;
            case "earthwall": return 20;
            case "summonwolf": return 30;
            case "gravitywell": return 18;
            case "phoenix": return 45;
            default: return 5;
        }

    }


    private int calculateSpellEnergyCost(Player player, String spell) {
        int baseCost = getBaseCost(spell);

        // Use StaffManager if available
        if (plugin.getStaffManager() != null) {
            return plugin.getStaffManager().calculateEnergyCost(player, spell, baseCost);
        }

        return baseCost;
    }


    private int getBaseCost(String spell) {

        String path = "magic.spells." + spell.toLowerCase() + ".energy-cost";
        if (plugin.getConfig().isInt(path)) {

            return plugin.getConfig().getInt(path);
        }
        switch (spell.toLowerCase()) {
            case "fireball": return 20;

            case "teleport": return 50;

            case "lightning": return 75;

            case "heal": return 40;

            case "shield": return 30;

            case "frostnova": return 60;

            case "winddash": return 30;

            case "meteor": return 100;

            case "timewarp": return 120;

            case "voidstrike": return 150;

            // Defaults for new spells
            case "chainlightning": return 80;
            case "earthwall": return 45;
            case "summonwolf": return 70;
            case "gravitywell": return 65;
            case "phoenix": return 110;
            default: return 25;
        }

    }


    private boolean canUseSpell(Player player, String spell) {
        // Check if StaffManager exists and validate
        if (plugin.getStaffManager() != null) {
            return plugin.getStaffManager().canUseSpell(player, spell);
        }

        // Fallback: anyone can use basic spells without staff
        return true;
    }

    private boolean canUseSpellSilent(Player player, String spell) {
        // Check if StaffManager exists and validate silently
        if (plugin.getStaffManager() != null) {
            return plugin.getStaffManager().canUseSpellSilent(player, spell);
        }

        // Fallback: anyone can use basic spells without staff
        return true;
    }

    public void clearCooldowns(Player player) {
        cooldowns.remove(player.getUniqueId());
    }

    public String getCooldownInfo(Player player) {
        UUID playerId = player.getUniqueId();
        Map<String, Long> playerCooldowns = cooldowns.get(playerId);

        if (playerCooldowns == null || playerCooldowns.isEmpty()) {
            return "§aВсе заклинания готовы к использованию!";
        }

        StringBuilder info = new StringBuilder("§6=== Перезарядка заклинаний ===\n");
        long currentTime = System.currentTimeMillis();

        for (Map.Entry<String, Long> entry : playerCooldowns.entrySet()) {
            String spell = entry.getKey();
            long lastUse = entry.getValue();
            long cooldownTime = getCooldownTime(spell) * 1000L;
            long timeLeft = cooldownTime - (currentTime - lastUse);

            if (timeLeft > 0) {
                info.append("§e").append(getSpellDisplayName(spell)).append(": §c").append(timeLeft / 1000).append("с\n");
            }
        }

        return info.toString();
    }
}
