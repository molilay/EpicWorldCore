package com.fx_moli.epicworldcore.managers;

import com.fx_moli.epicworldcore.EpicWorldCore;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

public class BossManager {
    private final EpicWorldCore plugin;
    private LivingEntity activeBoss;
    private final Map<UUID, Integer> playerDamage;
    private final Random random;
    private BossPhase currentPhase;
    private final Set<String> immuneSpells;
    private final Map<String, Integer> spellUsageCount;
    private BukkitTask phaseTask;
    private double maxBossHealth;

    public enum BossPhase {
        NORMAL("§aNormal", 1.0, 0),
        DEFENSIVE("§eDefensive", 0.5, 3),
        BERSERKER("§cBerserker", 1.5, 1),
        ADAPTIVE("§5Adaptive", 0.8, 5),
        FINAL("§4Final", 2.0, 2);

        private final String name;
        private final double damageMultiplier;
        private final int maxImmunities;

        BossPhase(String name, double damageMultiplier, int maxImmunities) {
            this.name = name;
            this.damageMultiplier = damageMultiplier;
            this.maxImmunities = maxImmunities;
        }

        public String getName() { return name; }
        public double getDamageMultiplier() { return damageMultiplier; }
        public int getMaxImmunities() { return maxImmunities; }
    }

    public BossManager(EpicWorldCore plugin) {
        this.plugin = plugin;
        this.playerDamage = new HashMap<>();
        this.random = new Random();
        this.currentPhase = BossPhase.NORMAL;
        this.immuneSpells = new HashSet<>();
        this.spellUsageCount = new HashMap<>();
    }

    public void summonBoss(Location loc, Player player) {
        if (activeBoss != null && activeBoss.isValid()) {
            player.sendMessage("§cБосс уже активен!");
            return;
        }

        // Check energy cost
        if (!plugin.getEnergyManager().useEnergy(player, 200)) {
            player.sendMessage("§cНедостаточно энергии для призыва босса! Требуется: 200");
            return;
        }

        // Reset boss data
        playerDamage.clear();
        immuneSpells.clear();
        spellUsageCount.clear();
        currentPhase = BossPhase.NORMAL;

        // Summon Adaptive Ender-Zombie boss
        LivingEntity boss = (LivingEntity) loc.getWorld().spawnEntity(loc, EntityType.ZOMBIE);
        boss.customName(net.kyori.adventure.text.Component.text("§4§l[БОСС] §5Адаптивный Эндер-Зомби §7[" + currentPhase.getName() + "§7]"));
        boss.setCustomNameVisible(true);

        double healthMult = plugin.getConfig().getDouble("bosses.health-multiplier", 3.0);
        maxBossHealth = 60 * healthMult; // Even stronger for adaptive system

        // Use Paper 1.21 attribute system
        if (boss.getAttribute(Attribute.GENERIC_MAX_HEALTH) != null) {
            boss.getAttribute(Attribute.GENERIC_MAX_HEALTH).setBaseValue(maxBossHealth);
            boss.setHealth(maxBossHealth);
        }

        // Add base boss effects
        boss.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, Integer.MAX_VALUE, 0));
        boss.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 1));
        boss.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, Integer.MAX_VALUE, 1));
        boss.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, Integer.MAX_VALUE, 0));

        this.activeBoss = boss;

        // Announce boss spawn
        plugin.getServer().broadcast(
            net.kyori.adventure.text.Component.text("§4§l[БОСС] §5Адаптивный Эндер-Зомби был призван! §7Он учится защищаться от ваших заклинаний!")
        );

        // Spawn effects
        loc.getWorld().spawnParticle(Particle.EXPLOSION, loc, 5, 2, 2, 2, 0);
        loc.getWorld().spawnParticle(Particle.PORTAL, loc, 30, 2, 2, 2, 0.5);
        loc.getWorld().playSound(loc, Sound.ENTITY_WITHER_SPAWN, 1.0f, 0.5f);

        // Start enhanced boss AI
        startAdaptiveBossAI();
    }

    public void onEntityDeath(org.bukkit.entity.Entity entity, Player killer) {
        if (entity == activeBoss) {
            // Cancel phase task
            if (phaseTask != null) {
                phaseTask.cancel();
                phaseTask = null;
            }

            activeBoss = null;

            // Boss death effects based on final phase
            Location loc = entity.getLocation();
            if (currentPhase == BossPhase.FINAL) {
                // Epic death sequence for final phase
                loc.getWorld().spawnParticle(Particle.EXPLOSION, loc, 20, 5, 5, 5, 0);
                loc.getWorld().spawnParticle(Particle.PORTAL, loc, 50, 3, 3, 3, 0.8);
                loc.getWorld().playSound(loc, Sound.ENTITY_WITHER_DEATH, 1.5f, 0.3f);
            } else {
                loc.getWorld().spawnParticle(Particle.EXPLOSION, loc, 10, 3, 3, 3, 0);
                loc.getWorld().playSound(loc, Sound.ENTITY_WITHER_DEATH, 1.0f, 0.5f);
            }

            // Announce boss death with adaptation stats
            plugin.getServer().broadcast(
                net.kyori.adventure.text.Component.text("§4§l[БОСС] §aАдаптивный Эндер-Зомби побежден в фазе " + currentPhase.getName() + "§a!")
            );

            if (!immuneSpells.isEmpty()) {
                plugin.getServer().broadcast(
                    net.kyori.adventure.text.Component.text("§7Босс адаптировался к заклинаниям: §c" + String.join(", ", immuneSpells))
                );
            }

            // Distribute enhanced rewards
            distributeEnhancedRewards(killer);

            // Clear damage tracking
            playerDamage.clear();
        }
    }

    public boolean isBossActive() {
        return activeBoss != null && activeBoss.isValid();
    }

    public void trackDamage(Player player, int damage) {
        if (activeBoss != null && activeBoss.isValid()) {
            playerDamage.put(player.getUniqueId(), playerDamage.getOrDefault(player.getUniqueId(), 0) + damage);
        }
    }

    public boolean canSpellAffectBoss(String spellName) {
        return activeBoss != null && !immuneSpells.contains(spellName.toLowerCase());
    }

    public void onSpellUsedOnBoss(String spellName, double damage, Player caster) {
        if (activeBoss == null) return;

        String spell = spellName.toLowerCase();

        // Track spell usage
        spellUsageCount.put(spell, spellUsageCount.getOrDefault(spell, 0) + 1);

        // Boss learns to defend against frequently used spells
        int usageCount = spellUsageCount.get(spell);
        if (usageCount >= 3 && !immuneSpells.contains(spell) && immuneSpells.size() < currentPhase.getMaxImmunities()) {
            immuneSpells.add(spell);

            // Announce adaptation
            plugin.getServer().broadcast(
                net.kyori.adventure.text.Component.text("§4§l[БОСС] §cБосс адаптировался к заклинанию: §e" + spellName + "§c!")
            );

            // Visual effects
            Location loc = activeBoss.getLocation();
            loc.getWorld().spawnParticle(Particle.BARRIER, loc.add(0, 1, 0), 20, 1, 1, 1, 0);
            loc.getWorld().playSound(loc, Sound.BLOCK_ANVIL_LAND, 1.0f, 1.5f);

            updateBossName();
        }

        // Apply reduced damage if boss is immune
        if (immuneSpells.contains(spell)) {
            // Reflect some damage back to caster
            if (random.nextDouble() < 0.3) { // 30% chance
                caster.damage(damage * 0.2);
                caster.sendMessage("§c§l[РЕФЛЕКС] §cБосс отразил часть урона обратно!");

                Location loc = caster.getLocation();
                loc.getWorld().spawnParticle(Particle.CRIT_MAGIC, loc, 10, 0.5, 0.5, 0.5, 0.1);
            }
        }

        // Check for phase transitions based on health
        checkPhaseTransition();
    }

    private void checkPhaseTransition() {
        if (activeBoss == null) return;

        double healthPercent = activeBoss.getHealth() / maxBossHealth;
        BossPhase newPhase = currentPhase;

        if (healthPercent <= 0.2 && currentPhase != BossPhase.FINAL) {
            newPhase = BossPhase.FINAL;
        } else if (healthPercent <= 0.4 && currentPhase.ordinal() < BossPhase.ADAPTIVE.ordinal()) {
            newPhase = BossPhase.ADAPTIVE;
        } else if (healthPercent <= 0.6 && currentPhase.ordinal() < BossPhase.BERSERKER.ordinal()) {
            newPhase = BossPhase.BERSERKER;
        } else if (healthPercent <= 0.8 && currentPhase == BossPhase.NORMAL) {
            newPhase = BossPhase.DEFENSIVE;
        }

        if (newPhase != currentPhase) {
            transitionToPhase(newPhase);
        }
    }

    private void transitionToPhase(BossPhase newPhase) {
        currentPhase = newPhase;

        if (activeBoss == null) return;

        Location loc = activeBoss.getLocation();

        // Phase transition effects
        switch (newPhase) {
            case DEFENSIVE:
                activeBoss.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, Integer.MAX_VALUE, 2));
                loc.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, loc, 30, 2, 2, 2, 0.1);
                plugin.getServer().broadcast(
                    net.kyori.adventure.text.Component.text("§4§l[БОСС] §eБосс принял защитную позицию!")
                );
                break;

            case BERSERKER:
                activeBoss.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 2));
                activeBoss.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, Integer.MAX_VALUE, 1));
                loc.getWorld().spawnParticle(Particle.FLAME, loc, 50, 2, 2, 2, 0.1);
                plugin.getServer().broadcast(
                    net.kyori.adventure.text.Component.text("§4§l[БОСС] §cБосс впал в ярость!")
                );
                break;

            case ADAPTIVE:
                loc.getWorld().spawnParticle(Particle.PORTAL, loc, 40, 2, 2, 2, 0.2);
                plugin.getServer().broadcast(
                    net.kyori.adventure.text.Component.text("§4§l[БОСС] §5Босс начал быстро адаптироваться!")
                );
                break;

            case FINAL:
                // Clear all immunities and enter final desperate phase
                immuneSpells.clear();
                activeBoss.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, Integer.MAX_VALUE, 2));
                activeBoss.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 3));
                activeBoss.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, Integer.MAX_VALUE, 1));

                loc.getWorld().spawnParticle(Particle.END_ROD, loc, 60, 3, 3, 3, 0.2);
                loc.getWorld().spawnParticle(Particle.FLAME, loc, 40, 2, 2, 2, 0.1);
                loc.getWorld().playSound(loc, Sound.ENTITY_ENDER_DRAGON_GROWL, 1.5f, 0.5f);

                plugin.getServer().broadcast(
                    net.kyori.adventure.text.Component.text("§4§l[БОСС] §4§lФИНАЛЬНАЯ ФАЗА! Босс забыл все защиты и сражается до конца!")
                );
                break;
        }

        updateBossName();

        // Play transition sound
        loc.getWorld().playSound(loc, Sound.ENTITY_WITHER_AMBIENT, 1.0f, 0.8f);
    }

    private void updateBossName() {
        if (activeBoss == null) return;

        String immunityInfo = immuneSpells.isEmpty() ? "" : " §8[" + immuneSpells.size() + " имм.]";
        activeBoss.customName(net.kyori.adventure.text.Component.text(
            "§4§l[БОСС] §5Адаптивный Эндер-Зомби §7[" + currentPhase.getName() + "§7]" + immunityInfo
        ));
    }

    private void startAdaptiveBossAI() {
        if (phaseTask != null) {
            phaseTask.cancel();
        }

        phaseTask = new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (activeBoss == null || !activeBoss.isValid()) {
                    cancel();
                    return;
                }

                ticks++;

                // Enhanced boss abilities every 10 seconds
                if (ticks % 200 == 0) {
                    performPhaseAbility();
                }

                // Particle effects every 2 seconds
                if (ticks % 40 == 0) {
                    spawnPhaseParticles();
                }

                // Random adaptation every 15 seconds in ADAPTIVE phase
                if (currentPhase == BossPhase.ADAPTIVE && ticks % 300 == 0) {
                    adaptRandomly();
                }
            }
        }.runTaskTimer(plugin, 20L, 1L);
    }

    private void performPhaseAbility() {
        Location loc = activeBoss.getLocation();

        switch (currentPhase) {
            case DEFENSIVE:
                // Healing pulse
                activeBoss.setHealth(Math.min(maxBossHealth, activeBoss.getHealth() + maxBossHealth * 0.05));
                loc.getWorld().spawnParticle(Particle.HEART, loc, 20, 2, 2, 2, 0);
                break;

            case BERSERKER:
                // Area damage
                for (Player player : loc.getWorld().getPlayers()) {
                    if (player.getLocation().distance(loc) <= 8) {
                        player.damage(6.0);
                        player.getWorld().spawnParticle(Particle.CRIT, player.getLocation(), 10, 0.5, 0.5, 0.5, 0.1);
                    }
                }
                loc.getWorld().playSound(loc, Sound.ENTITY_GENERIC_EXPLODE, 1.0f, 1.0f);
                break;

            case ADAPTIVE:
                // Random spell immunity
                if (random.nextDouble() < 0.7) {
                    adaptRandomly();
                }
                break;

            case FINAL:
                // Desperate multi-attack
                for (Player player : loc.getWorld().getPlayers()) {
                    if (player.getLocation().distance(loc) <= 12) {
                        player.damage(8.0);
                        player.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 100, 1));
                    }
                }
                loc.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, loc, 50, 5, 2, 5, 0.1);
                break;
        }
    }

    private void spawnPhaseParticles() {
        if (activeBoss == null) return;

        Location loc = activeBoss.getLocation();
        Particle particle;

        switch (currentPhase) {
            case NORMAL:
                particle = Particle.ENCHANT;
                break;
            case DEFENSIVE:
                particle = Particle.BARRIER;
                break;
            case BERSERKER:
                particle = Particle.FLAME;
                break;
            case ADAPTIVE:
                particle = Particle.PORTAL;
                break;
            case FINAL:
                particle = Particle.END_ROD;
                break;
            default:
                return;
        }

        loc.getWorld().spawnParticle(particle, loc.add(0, 1, 0), 5, 1, 1, 1, 0.05);
    }

    private void adaptRandomly() {
        if (immuneSpells.size() >= currentPhase.getMaxImmunities()) return;

        String[] commonSpells = {"fireball", "lightning", "meteor", "frostnova", "chainlightning", "voidstrike"};
        List<String> availableSpells = new ArrayList<>();

        for (String spell : commonSpells) {
            if (!immuneSpells.contains(spell)) {
                availableSpells.add(spell);
            }
        }

        if (!availableSpells.isEmpty()) {
            String newImmunity = availableSpells.get(random.nextInt(availableSpells.size()));
            immuneSpells.add(newImmunity);

            plugin.getServer().broadcast(
                net.kyori.adventure.text.Component.text("§4§l[АДАПТАЦИЯ] §cБосс спонтанно развил иммунитет к: §e" + getSpellDisplayName(newImmunity))
            );

            updateBossName();

            if (activeBoss != null) {
                Location loc = activeBoss.getLocation();
                loc.getWorld().spawnParticle(Particle.BARRIER, loc, 15, 1, 1, 1, 0);
                loc.getWorld().playSound(loc, Sound.BLOCK_ANVIL_LAND, 0.8f, 1.2f);
            }
        }
    }

    private String getSpellDisplayName(String spell) {
        switch (spell.toLowerCase()) {
            case "fireball": return "Огненный шар";
            case "lightning": return "Молния";
            case "meteor": return "Метеор";
            case "frostnova": return "Ледяная волна";
            case "chainlightning": return "Цепная молния";
            case "voidstrike": return "Удар Пустоты";
            case "timewarp": return "Искажение времени";
            case "teleport": return "Телепортация";
            default: return spell;
        }
    }

    private void distributeEnhancedRewards(Player killer) {
        if (playerDamage.isEmpty()) return;

        // Calculate total damage
        int totalDamage = playerDamage.values().stream().mapToInt(Integer::intValue).sum();

        // Reward all participants
        for (Map.Entry<UUID, Integer> entry : playerDamage.entrySet()) {
            Player player = plugin.getServer().getPlayer(entry.getKey());
            if (player == null || !player.isOnline()) continue;

            int damage = entry.getValue();
            double contribution = (double) damage / totalDamage;

            // Base rewards
            int energyReward = (int) (500 * contribution) + 100; // Minimum 100, up to 600
            int expReward = (int) (200 * contribution) + 50;     // Minimum 50, up to 250

            // Give rewards
            plugin.getEnergyManager().addEnergy(player, energyReward);
            plugin.getEnergyManager().addEnergyExp(player, expReward);

            // Item rewards based on contribution
            if (contribution >= 0.3) { // 30%+ contribution gets rare items
                ItemStack reward = getRandomRareItem();
                player.getInventory().addItem(reward);
                player.sendMessage("§6Вы получили редкий предмет за значительный вклад!");
            } else if (contribution >= 0.1) { // 10%+ gets common items
                ItemStack reward = getRandomCommonItem();
                player.getInventory().addItem(reward);
                player.sendMessage("§aВы получили награду за участие!");
            }

            // Special reward for killer
            if (player.equals(killer)) {
                energyReward += 200;
                expReward += 100;
                plugin.getEnergyManager().addEnergy(player, 200);
                plugin.getEnergyManager().addEnergyExp(player, 100);
                player.sendMessage("§6§lБонус за убийство босса: +200 энергии, +100 опыта!");
            }

            player.sendMessage("§e§l=== НАГРАДЫ ЗА БОССА ===");
            player.sendMessage("§6Энергия: §a+" + energyReward);
            player.sendMessage("§dОпыт: §a+" + expReward);
            player.sendMessage("§7Вклад в урон: §e" + String.format("%.1f%%", contribution * 100));
        }
    }

    private ItemStack getRandomRareItem() {
        Material[] rareItems = {
            Material.DIAMOND, Material.DIAMOND_SWORD, Material.DIAMOND_PICKAXE,
            Material.EMERALD, Material.NETHERITE_SCRAP, Material.ANCIENT_DEBRIS,
            Material.ENCHANTED_GOLDEN_APPLE, Material.NETHER_STAR
        };

        Material material = rareItems[random.nextInt(rareItems.length)];
        ItemStack item = new ItemStack(material, 1 + random.nextInt(2));

        return item;
    }

    private ItemStack getRandomCommonItem() {
        Material[] commonItems = {
            Material.IRON_INGOT, Material.GOLD_INGOT, Material.REDSTONE,
            Material.LAPIS_LAZULI, Material.COAL, Material.EXPERIENCE_BOTTLE
        };

        Material material = commonItems[random.nextInt(commonItems.length)];
        ItemStack item = new ItemStack(material, 3 + random.nextInt(5));

        return item;
    }

    private void startBossAI() {
        if (activeBoss == null) return;

        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (activeBoss == null || !activeBoss.isValid() || activeBoss.isDead()) {
                    cancel();
                    return;
                }

                ticks++;

                // Special abilities every 10 seconds
                if (ticks % 200 == 0) {
                    executeBossAbility();
                }

                // Particle effects every 2 seconds
                if (ticks % 40 == 0) {
                    Location loc = activeBoss.getLocation();
                    loc.getWorld().spawnParticle(Particle.PORTAL, loc.add(0, 1, 0), 10, 1, 1, 1, 0);
                }

                // Health announcement every 30 seconds
                if (ticks % 600 == 0) {
                    double currentHealth = activeBoss.getHealth();
                    double maxHealth = activeBoss.getAttribute(Attribute.GENERIC_MAX_HEALTH) != null ?
                        activeBoss.getAttribute(Attribute.GENERIC_MAX_HEALTH).getValue() : 40.0;
                    double healthPercent = (currentHealth / maxHealth) * 100;

                    plugin.getServer().broadcast(
                        net.kyori.adventure.text.Component.text("§4[БОСС] §cЗдоровье Эндер-Зомби: §e" +
                            String.format("%.1f%%", healthPercent))
                    );
                }
            }
        }.runTaskTimer(plugin, 20L, 1L);
    }

    private void executeBossAbility() {
        if (activeBoss == null || !activeBoss.isValid()) return;

        Location loc = activeBoss.getLocation();

        // Random ability
        int ability = random.nextInt(4); // Added one more ability for 1.21

        switch (ability) {
            case 0: // Lightning strikes around boss
                plugin.getServer().broadcast(
                    net.kyori.adventure.text.Component.text("§4[БОСС] §eЭндер-Зомби призывает молнии!")
                );
                for (int i = 0; i < 5; i++) {
                    Location strikeLoc = loc.clone().add(
                        random.nextGaussian() * 5,
                        0,
                        random.nextGaussian() * 5
                    );
                    loc.getWorld().strikeLightning(strikeLoc);
                }
                break;

            case 1: // Spawn minions
                plugin.getServer().broadcast(
                    net.kyori.adventure.text.Component.text("§4[БОСС] §eЭндер-Зомби призывает подкрепление!")
                );
                for (int i = 0; i < 3; i++) {
                    Location spawnLoc = loc.clone().add(
                        random.nextGaussian() * 3,
                        0,
                        random.nextGaussian() * 3
                    );
                    LivingEntity minion = (LivingEntity) loc.getWorld().spawnEntity(spawnLoc, EntityType.ZOMBIE);
                    minion.customName(net.kyori.adventure.text.Component.text("§8Миньон Босса"));
                    minion.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 0));
                }
                break;

            case 2: // Heal boss slightly
                plugin.getServer().broadcast(
                    net.kyori.adventure.text.Component.text("§4[БОСС] §eЭндер-Зомби восстанавливает силы!")
                );
                double currentHealth = activeBoss.getHealth();
                double maxHealth = activeBoss.getAttribute(Attribute.GENERIC_MAX_HEALTH) != null ?
                    activeBoss.getAttribute(Attribute.GENERIC_MAX_HEALTH).getValue() : 40.0;
                double healAmount = Math.min(maxHealth * 0.1, maxHealth - currentHealth);
                activeBoss.setHealth(currentHealth + healAmount);
                loc.getWorld().spawnParticle(Particle.HEART, loc.add(0, 2, 0), 20, 2, 2, 2, 0);
                break;

            case 3: // New ability: Teleport and create shockwave
                plugin.getServer().broadcast(
                    net.kyori.adventure.text.Component.text("§4[БОСС] §eЭндер-Зомби создает ударную волну!")
                );

                // Teleport boss to random nearby location
                Location newLoc = loc.clone().add(
                    random.nextGaussian() * 8,
                    0,
                    random.nextGaussian() * 8
                );
                activeBoss.teleport(newLoc);

                // Create shockwave effect
                for (int radius = 1; radius <= 8; radius++) {
                    final int r = radius;
                    new BukkitRunnable() {
                        @Override
                        public void run() {
                            for (int angle = 0; angle < 360; angle += 15) {
                                double radians = Math.toRadians(angle);
                                double x = Math.cos(radians) * r;
                                double z = Math.sin(radians) * r;
                                Location particleLoc = newLoc.clone().add(x, 0.5, z);
                                newLoc.getWorld().spawnParticle(Particle.CRIT, particleLoc, 3, 0.1, 0.1, 0.1, 0.1);
                            }
                        }
                    }.runTaskLater(plugin, radius * 2L);
                }

                // Damage nearby players
                activeBoss.getWorld().getNearbyEntities(newLoc, 8, 4, 8).forEach(entity -> {
                    if (entity instanceof Player) {
                        Player player = (Player) entity;
                        player.damage(6.0, activeBoss);
                        player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 1));
                    }
                });
                break;
        }
    }
}
