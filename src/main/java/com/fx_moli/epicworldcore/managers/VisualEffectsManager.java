package com.fx_moli.epicworldcore.managers;

import com.fx_moli.epicworldcore.EpicWorldCore;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class VisualEffectsManager {
    private final EpicWorldCore plugin;
    private final Map<UUID, CastChannel> activeCasts;
    private final Map<UUID, BukkitTask> castTasks;

    public VisualEffectsManager(EpicWorldCore plugin) {
        this.plugin = plugin;
        this.activeCasts = new HashMap<>();
        this.castTasks = new HashMap<>();
    }

    public enum CastType {
        INSTANT("§aМгновенное", 0, Particle.ENCHANT, Sound.BLOCK_NOTE_BLOCK_CHIME, "§a⚡"),
        SHORT("§eБыстрое", 2000, Particle.MAGIC, Sound.BLOCK_ENCHANTMENT_TABLE_USE, "§e✦"),
        MEDIUM("§6Среднее", 4000, Particle.SPELL, Sound.BLOCK_BEACON_POWER_SELECT, "§6◆"),
        LONG("§cДолгое", 6000, Particle.PORTAL, Sound.BLOCK_CONDUIT_ACTIVATE, "§c●"),
        RITUAL("§5Ритуальное", 10000, Particle.END_ROD, Sound.BLOCK_BEACON_ACTIVATE, "§5♦");

        private final String name;
        private final int duration; // в миллисекундах
        private final Particle particle;
        private final Sound sound;
        private final String symbol;

        CastType(String name, int duration, Particle particle, Sound sound, String symbol) {
            this.name = name;
            this.duration = duration;
            this.particle = particle;
            this.sound = sound;
            this.symbol = symbol;
        }

        public String getName() { return name; }
        public int getDuration() { return duration; }
        public Particle getParticle() { return particle; }
        public Sound getSound() { return sound; }
        public String getSymbol() { return symbol; }
    }

    public static class CastChannel {
        private final String spellName;
        private final CastType castType;
        private final Player caster;
        private final long startTime;
        private final Runnable onComplete;
        private final Runnable onInterrupt;
        private boolean completed;
        private boolean interrupted;

        public CastChannel(String spellName, CastType castType, Player caster,
                          Runnable onComplete, Runnable onInterrupt) {
            this.spellName = spellName;
            this.castType = castType;
            this.caster = caster;
            this.startTime = System.currentTimeMillis();
            this.onComplete = onComplete;
            this.onInterrupt = onInterrupt;
            this.completed = false;
            this.interrupted = false;
        }

        // Геттеры
        public String getSpellName() { return spellName; }
        public CastType getCastType() { return castType; }
        public Player getCaster() { return caster; }
        public long getStartTime() { return startTime; }
        public boolean isCompleted() { return completed; }
        public boolean isInterrupted() { return interrupted; }

        public void complete() {
            if (!completed && !interrupted) {
                completed = true;
                if (onComplete != null) {
                    onComplete.run();
                }
            }
        }

        public void interrupt() {
            if (!completed && !interrupted) {
                interrupted = true;
                if (onInterrupt != null) {
                    onInterrupt.run();
                }
            }
        }

        public double getProgress() {
            if (castType.getDuration() == 0) return 1.0;
            long elapsed = System.currentTimeMillis() - startTime;
            return Math.min(1.0, (double) elapsed / castType.getDuration());
        }

        public boolean isComplete() {
            return System.currentTimeMillis() - startTime >= castType.getDuration();
        }
    }

    public boolean startCast(Player player, String spellName, CastType castType,
                           Runnable onComplete, Runnable onInterrupt) {
        UUID playerId = player.getUniqueId();

        // Проверяем, не кастует ли игрок уже что-то
        if (activeCasts.containsKey(playerId)) {
            player.sendMessage("§cВы уже произносите заклинание!");
            return false;
        }

        // Проверяем, двигается ли игрок (для долгих кастов)
        if (castType.getDuration() > 2000 && isPlayerMoving(player)) {
            player.sendMessage("§cДля произнесения этого заклинания нужно стоять неподвижно!");
            return false;
        }

        // Создаем канал каста
        CastChannel cast = new CastChannel(spellName, castType, player, onComplete, onInterrupt);
        activeCasts.put(playerId, cast);

        if (castType == CastType.INSTANT) {
            // Мгновенное заклинание
            showInstantCastEffect(player, spellName);
            cast.complete();
            activeCasts.remove(playerId);
            return true;
        }

        // Начинаем визуализацию каста
        startCastVisualization(cast);

        player.sendMessage("§6§l[КАСТ] §eНачато произнесение: §a" + spellName);
        return true;
    }

    private void startCastVisualization(CastChannel cast) {
        UUID playerId = cast.getCaster().getUniqueId();

        BukkitTask task = new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                Player player = cast.getCaster();
                if (!player.isOnline()) {
                    cancel();
                    cleanup(playerId);
                    return;
                }

                // Проверяем движение игрока для долгих кастов
                if (cast.getCastType().getDuration() > 2000 && ticks > 10 && isPlayerMoving(player)) {
                    interruptCast(player, "§cЗаклинание прервано движением!");
                    cancel();
                    return;
                }

                // Проверяем урон (если игрок получил урон недавно)
                if (ticks > 20 && playerTookRecentDamage(player)) {
                    interruptCast(player, "§cЗаклинание прервано получением урона!");
                    cancel();
                    return;
                }

                double progress = cast.getProgress();

                // Обновляем визуализацию
                updateCastVisualization(cast, progress, ticks);

                // Проверяем завершение
                if (cast.isComplete()) {
                    completeCast(cast);
                    cancel();
                    cleanup(playerId);
                    return;
                }

                ticks++;
            }
        }.runTaskTimer(plugin, 1L, 1L);

        castTasks.put(playerId, task);
    }

    private void updateCastVisualization(CastChannel cast, double progress, int ticks) {
        Player player = cast.getCaster();
        Location loc = player.getLocation();
        CastType type = cast.getCastType();

        // Прогресс-бар в action bar
        showCastProgressBar(player, cast.getSpellName(), progress, type);

        // Частицы каждые 5 тиков
        if (ticks % 5 == 0) {
            spawnCastParticles(loc, type, progress);
        }

        // Звуковые эффекты каждые 20 тиков
        if (ticks % 20 == 0) {
            player.getWorld().playSound(loc, type.getSound(), 0.3f, 1.0f + (float)(progress * 0.5));
        }

        // Специальные эффекты на определенных этапах
        if (Math.abs(progress - 0.25) < 0.05 && ticks % 10 == 0) {
            loc.getWorld().spawnParticle(type.getParticle(), loc.add(0, 1.5, 0), 10, 0.3, 0.3, 0.3, 0.1);
        }

        if (Math.abs(progress - 0.5) < 0.05 && ticks % 8 == 0) {
            loc.getWorld().spawnParticle(type.getParticle(), loc.add(0, 1.8, 0), 15, 0.4, 0.4, 0.4, 0.1);
        }

        if (Math.abs(progress - 0.75) < 0.05 && ticks % 6 == 0) {
            loc.getWorld().spawnParticle(type.getParticle(), loc.add(0, 2.1, 0), 20, 0.5, 0.5, 0.5, 0.1);
        }

        // Интенсивные эффекты в конце каста (90%+)
        if (progress >= 0.9) {
            createCastFinaleEffects(player, type, progress);
        }
    }

    private void showCastProgressBar(Player player, String spellName, double progress, CastType type) {
        int barLength = 20;
        int filledBars = (int) (progress * barLength);

        StringBuilder bar = new StringBuilder("§8[");
        for (int i = 0; i < barLength; i++) {
            if (i < filledBars) {
                bar.append("§a■");
            } else {
                bar.append("§7■");
            }
        }
        bar.append("§8]");

        String progressText = String.format(" §e%s %s §7(%.0f%%)",
            type.getSymbol(), spellName, progress * 100);

        player.sendActionBar(Component.text(bar.toString() + progressText));
    }

    private void spawnCastParticles(Location loc, CastType type, double progress) {
        // Основной круг частиц вокруг игрока
        for (int i = 0; i < 360; i += 30) {
            double radians = Math.toRadians(i);
            double radius = 1.5 + (progress * 0.5);
            double x = Math.cos(radians) * radius;
            double z = Math.sin(radians) * radius;
            double y = 1 + Math.sin(progress * Math.PI * 4) * 0.3;

            Location particleLoc = loc.clone().add(x, y, z);
            loc.getWorld().spawnParticle(type.getParticle(), particleLoc, 1, 0, 0, 0, 0.01);
        }

        // Спиральные частицы
        double spiral = progress * Math.PI * 8;
        double spiralRadius = 0.8 * (1 - progress);
        double spiralX = Math.cos(spiral) * spiralRadius;
        double spiralZ = Math.sin(spiral) * spiralRadius;
        double spiralY = 1.5 + progress * 2;

        Location spiralLoc = loc.clone().add(spiralX, spiralY, spiralZ);
        loc.getWorld().spawnParticle(type.getParticle(), spiralLoc, 2, 0.1, 0.1, 0.1, 0);

        // Частицы над головой игрока (интенсивность зависит от прогресса)
        int particleCount = (int) (progress * 15) + 3;
        loc.getWorld().spawnParticle(type.getParticle(), loc.add(0, 2.2, 0),
            particleCount, 0.3, 0.3, 0.3, 0.05);
    }

    private void createCastFinaleEffects(Player player, CastType type, double progress) {
        Location loc = player.getLocation();

        // Интенсивная спираль частиц
        for (int i = 0; i < 8; i++) {
            double angle = (progress * 720 + i * 45) % 360;
            double radians = Math.toRadians(angle);
            double radius = 2.0 - progress * 0.5;
            double x = Math.cos(radians) * radius;
            double z = Math.sin(radians) * radius;
            double y = 0.5 + progress * 2.5;

            Location effectLoc = loc.clone().add(x, y, z);
            loc.getWorld().spawnParticle(type.getParticle(), effectLoc, 1, 0, 0, 0, 0.02);
        }

        // Пульсирующий эффект каждые 10 тиков на финальной стадии
        if (System.currentTimeMillis() % 500 < 50) {
            loc.getWorld().spawnParticle(Particle.FLASH, loc.add(0, 1.5, 0), 1, 0, 0, 0, 0);
        }
    }

    private void completeCast(CastChannel cast) {
        Player player = cast.getCaster();
        Location loc = player.getLocation();
        CastType type = cast.getCastType();

        // Завершающие эффекты
        showCastCompletionEffect(player, cast.getSpellName(), type);

        // Выполняем заклинание
        cast.complete();

        player.sendMessage("§a§l[КАСТ] §aЗаклинание §e" + cast.getSpellName() + " §aпроизнесено!");
    }

    private void showCastCompletionEffect(Player player, String spellName, CastType type) {
        Location loc = player.getLocation();

        // Взрыв частиц
        loc.getWorld().spawnParticle(type.getParticle(), loc.add(0, 1.5, 0), 50, 1, 1, 1, 0.2);
        loc.getWorld().spawnParticle(Particle.FLASH, loc, 3, 0.5, 0.5, 0.5, 0);

        // Звуковые эффекты
        loc.getWorld().playSound(loc, type.getSound(), 1.0f, 1.5f);
        loc.getWorld().playSound(loc, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 2.0f);

        // Title эффект для сложных заклинаний
        if (type.getDuration() > 4000) {
            Title title = Title.title(
                Component.text("§6✦ " + spellName + " ✦"),
                Component.text("§eЗаклинание завершено"),
                Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(1500), Duration.ofMillis(300))
            );
            player.showTitle(title);
        }

        // Кольца частиц для эпических заклинаний
        if (type == CastType.RITUAL) {
            createEpicCompletionRings(loc, type);
        }
    }

    private void showInstantCastEffect(Player player, String spellName) {
        Location loc = player.getLocation();

        // Быстрые частицы
        loc.getWorld().spawnParticle(Particle.FLASH, loc.add(0, 1.5, 0), 3, 0.3, 0.3, 0.3, 0);
        loc.getWorld().spawnParticle(Particle.ENCHANT, loc, 15, 0.5, 0.5, 0.5, 0.1);

        // Звук
        loc.getWorld().playSound(loc, Sound.BLOCK_NOTE_BLOCK_CHIME, 1.0f, 2.0f);

        player.sendActionBar(Component.text("§a⚡ " + spellName + " §7(Мгновенно)"));
    }

    private void createEpicCompletionRings(Location center, CastType type) {
        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (ticks >= 30) {
                    cancel();
                    return;
                }

                // Создаем расширяющиеся кольца
                for (int ring = 0; ring < 3; ring++) {
                    double radius = (ticks + ring * 10) * 0.2;
                    if (radius > 6) continue;

                    for (int i = 0; i < 360; i += 20) {
                        double radians = Math.toRadians(i);
                        double x = Math.cos(radians) * radius;
                        double z = Math.sin(radians) * radius;
                        double y = 0.5 + Math.sin(ticks * 0.3 + ring) * 0.3;

                        Location ringLoc = center.clone().add(x, y, z);
                        center.getWorld().spawnParticle(type.getParticle(), ringLoc, 1, 0, 0, 0, 0);
                    }
                }

                ticks++;
            }
        }.runTaskTimer(plugin, 0L, 2L);
    }

    public boolean interruptCast(Player player, String reason) {
        UUID playerId = player.getUniqueId();
        CastChannel cast = activeCasts.get(playerId);

        if (cast == null) {
            return false;
        }

        // Прерываем каст
        cast.interrupt();

        // Показываем эффекты прерывания
        showCastInterruptionEffect(player, cast.getSpellName());

        // Очищаем
        cleanup(playerId);

        player.sendMessage("§c§l[КАСТ] " + reason);
        player.sendActionBar(Component.text("§c✗ Произнесение прервано"));

        return true;
    }

    private void showCastInterruptionEffect(Player player, String spellName) {
        Location loc = player.getLocation();

        // Эффекты прерывания
        loc.getWorld().spawnParticle(Particle.SMOKE, loc.add(0, 1.5, 0), 20, 0.5, 0.5, 0.5, 0.1);
        loc.getWorld().spawnParticle(Particle.CRIT, loc, 10, 0.3, 0.3, 0.3, 0.05);

        // Звук прерывания
        loc.getWorld().playSound(loc, Sound.BLOCK_FIRE_EXTINGUISH, 0.8f, 1.5f);
    }

    private boolean isPlayerMoving(Player player) {
        // Простая проверка движения по velocity
        Vector velocity = player.getVelocity();
        return velocity.lengthSquared() > 0.01; // Небольшой порог для лагов
    }

    private boolean playerTookRecentDamage(Player player) {
        // В реальной реализации здесь должна быть проверка последнего урона
        // Можно использовать кэш или event listener
        return false; // Заглушка
    }

    public boolean isCasting(Player player) {
        return activeCasts.containsKey(player.getUniqueId());
    }

    public CastChannel getCurrentCast(Player player) {
        return activeCasts.get(player.getUniqueId());
    }

    public void cancelAllCasts(Player player) {
        interruptCast(player, "§cВсе заклинания прерваны!");
    }

    private void cleanup(UUID playerId) {
        activeCasts.remove(playerId);
        BukkitTask task = castTasks.remove(playerId);
        if (task != null) {
            task.cancel();
        }
    }

    public void onPlayerQuit(Player player) {
        cleanup(player.getUniqueId());
    }

    public void onPlayerDamage(Player player) {
        // Прерываем каст при получении урона
        if (isCasting(player)) {
            interruptCast(player, "§cЗаклинание прервано получением урона!");
        }
    }

    // Интеграция с различными типами заклинаний
    public static CastType getCastTypeForSpell(String spellName) {
        switch (spellName.toLowerCase()) {
            case "fireball":
            case "teleport":
            case "heal":
                return CastType.INSTANT;

            case "lightning":
            case "frostnova":
            case "winddash":
                return CastType.SHORT;

            case "chainlightning":
            case "earthwall":
            case "summonwolf":
            case "shield":
                return CastType.MEDIUM;

            case "meteor":
            case "timewarp":
            case "gravitywell":
                return CastType.LONG;

            case "voidstrike":
            case "phoenix":
                return CastType.RITUAL;

            default:
                return CastType.SHORT;
        }
    }

    // Создание кастомных каст-эффектов для специальных заклинаний
    public void createSpellSpecificEffects(Player player, String spellName, double progress) {
        Location loc = player.getLocation();

        switch (spellName.toLowerCase()) {
            case "meteor":
                // Эффект падающих звезд
                for (int i = 0; i < 5; i++) {
                    Location starLoc = loc.clone().add(
                        (Math.random() - 0.5) * 10,
                        10 + Math.random() * 5,
                        (Math.random() - 0.5) * 10
                    );
                    loc.getWorld().spawnParticle(Particle.FALLING_LAVA, starLoc, 1, 0, -1, 0, 0.1);
                }
                break;

            case "voidstrike":
                // Темные порталы
                for (int i = 0; i < 8; i++) {
                    double angle = i * 45;
                    double radians = Math.toRadians(angle);
                    double x = Math.cos(radians) * 3;
                    double z = Math.sin(radians) * 3;

                    Location portalLoc = loc.clone().add(x, 1, z);
                    loc.getWorld().spawnParticle(Particle.PORTAL, portalLoc, 5, 0.2, 0.2, 0.2, 0.1);
                }
                break;

            case "phoenix":
                // Огненные крылья
                createFireWings(loc, progress);
                break;
        }
    }

    private void createFireWings(Location center, double progress) {
        double wingSpan = 2.5 * progress;

        // Левое крыло
        for (double t = 0; t <= 1; t += 0.1) {
            double x = -wingSpan * Math.cos(t * Math.PI * 0.5);
            double y = 1.5 + wingSpan * Math.sin(t * Math.PI * 0.5) * 0.8;
            double z = wingSpan * Math.sin(t * Math.PI * 0.3) * 0.3;

            Location wingLoc = center.clone().add(x, y, z);
            center.getWorld().spawnParticle(Particle.FLAME, wingLoc, 1, 0.1, 0.1, 0.1, 0.01);
        }

        // Правое крыло
        for (double t = 0; t <= 1; t += 0.1) {
            double x = wingSpan * Math.cos(t * Math.PI * 0.5);
            double y = 1.5 + wingSpan * Math.sin(t * Math.PI * 0.5) * 0.8;
            double z = wingSpan * Math.sin(t * Math.PI * 0.3) * 0.3;

            Location wingLoc = center.clone().add(x, y, z);
            center.getWorld().spawnParticle(Particle.FLAME, wingLoc, 1, 0.1, 0.1, 0.1, 0.01);
        }
    }
}
