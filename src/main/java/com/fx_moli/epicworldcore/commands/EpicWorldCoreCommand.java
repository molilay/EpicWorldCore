package com.fx_moli.epicworldcore.commands;

import com.fx_moli.epicworldcore.EpicWorldCore;
import com.fx_moli.epicworldcore.managers.CombatMagicManager;
import com.fx_moli.epicworldcore.utils.Permissions;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.util.List;

public class EpicWorldCoreCommand implements CommandExecutor {
    private final EpicWorldCore plugin;

    public EpicWorldCoreCommand(EpicWorldCore plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("This command can only be used by players.");
            return true;
        }

        Player player = (Player) sender;

        if (label.equalsIgnoreCase("epicworldcore") || label.equalsIgnoreCase("ewc")) {
            return handleMainCommand(player, args);
        } else if (label.equalsIgnoreCase("energy")) {
            return handleEnergyCommand(player, args);
        } else if (label.equalsIgnoreCase("dungeon")) {
            return handleDungeonCommand(player, args);
        } else if (label.equalsIgnoreCase("boss")) {
            return handleBossCommand(player, args);
        } else if (label.equalsIgnoreCase("magic")) {
            return handleMagicCommand(player, args);
        } else if (label.equalsIgnoreCase("rune")) {
            return handleRuneCommand(player, args);
        } else if (label.equalsIgnoreCase("staff")) {
            return handleStaffCommand(player, args);
        } else if (label.equalsIgnoreCase("craft")) {
            return handleCraftCommand(player, args);
        } else if (cmd.equalsIgnoreCase("combat")) {
            return handleCombatCommand(player, args);
        } else if (cmd.equalsIgnoreCase("spec")) {
            return handleSpecCommand(player, args);
        } else if (cmd.equalsIgnoreCase("talent")) {
            return handleTalentCommand(player, args);
        } else if (cmd.equalsIgnoreCase("ritual")) {
            return handleRitualCommand(player, args);
        }

        return false;
    }

    private boolean handleMainCommand(Player player, String[] args) {
        if (args.length == 0) {
            player.sendMessage(ChatColor.GOLD + "EpicWorldCore v1.0.0 by FX_MOLI");
            player.sendMessage(ChatColor.YELLOW + "Use /ewc help for more info.");
            return true;
        }

        if (args[0].equalsIgnoreCase("help")) {
            sendHelp(player);
            return true;
        }

        if (args[0].equalsIgnoreCase("reload")) {
            if (player.hasPermission(Permissions.ADMIN)) {
                plugin.getConfigManager().reloadConfig();
                player.sendMessage(ChatColor.GREEN + "EpicWorldCore config reloaded!");
            } else {
                player.sendMessage(ChatColor.RED + "No permission.");
            }
            return true;
        }

        player.sendMessage(ChatColor.RED + "Unknown command. Use /ewc help");
        return true;
    }

    private boolean handleEnergyCommand(Player player, String[] args) {
        if (!player.hasPermission(Permissions.ENERGY_USE)) {
            player.sendMessage(ChatColor.RED + "You don't have permission to use energy commands.");
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("info")) {
            int energy = plugin.getEnergyManager().getPlayerEnergy(player);
            player.sendMessage(ChatColor.YELLOW + "Your current energy: " + energy + "/" + plugin.getConfigManager().getConfig().getInt("energy-system.max-energy"));
            return true;
        }

        if (args[0].equalsIgnoreCase("charge")) {
            plugin.getEnergyManager().chargeTool(player);
            player.sendMessage(ChatColor.GREEN + "Charged your tool!");
            return true;
        }

        player.sendMessage(ChatColor.RED + "Usage: /energy [info|charge]");
        return true;
    }

    private boolean handleDungeonCommand(Player player, String[] args) {
        if (!player.hasPermission(Permissions.DUNGEON_ENTER)) {
            player.sendMessage(ChatColor.RED + "You don't have permission to enter dungeons.");
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("enter")) {
            plugin.getDungeonManager().tryEnterDungeon(player);
            return true;
        }

        if (args[0].equalsIgnoreCase("list")) {
            String dungeonInfo = plugin.getDungeonManager().getDungeonInfo();
            player.sendMessage(dungeonInfo);
            return true;
        }

        if (args[0].equalsIgnoreCase("create")) {
            if (player.hasPermission(Permissions.ADMIN)) {
                plugin.getDungeonManager().generateDungeon(player.getLocation().getBlock(), player);
                return true;
            } else {
                player.sendMessage(ChatColor.RED + "У вас нет прав для создания подземелий.");
                return true;
            }
        }

        player.sendMessage(ChatColor.RED + "Usage: /dungeon [enter|list]");
        return true;
    }

    private boolean handleBossCommand(Player player, String[] args) {
        if (!player.hasPermission(Permissions.BOSS_SUMMON)) {
            player.sendMessage(ChatColor.RED + "You don't have permission to summon bosses.");
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("summon")) {
            plugin.getBossManager().summonBoss(player.getLocation(), player);
            player.sendMessage(ChatColor.GREEN + "Boss summoned!");
            return true;
        }

        if (args[0].equalsIgnoreCase("list")) {
            player.sendMessage(ChatColor.YELLOW + "Active bosses: " + (plugin.getBossManager().isBossActive() ? "1" : "0"));
            return true;
        }

        player.sendMessage(ChatColor.RED + "Usage: /boss [summon|list]");
        return true;
    }

    private boolean handleMagicCommand(Player player, String[] args) {
        if (!player.hasPermission(Permissions.MAGIC_USE)) {
            player.sendMessage(ChatColor.RED + "You don't have permission to use magic.");
            return true;
        }

        if (args.length == 0) {
            player.sendMessage(ChatColor.RED + "Usage: /magic [fireball|teleport|shield]");
            return true;
        }

        if (args[0].equalsIgnoreCase("fireball")) {
            plugin.getMagicManager().castFireball(player);
            return true;
        }

        if (args[0].equalsIgnoreCase("teleport")) {
            plugin.getMagicManager().castTeleport(player);
            return true;
        }

        if (args[0].equalsIgnoreCase("heal")) {
            plugin.getMagicManager().castHeal(player);
            return true;
        }

        if (args[0].equalsIgnoreCase("frostnova")) {
            plugin.getMagicManager().castFrostNova(player);
            return true;
        }

        if (args[0].equalsIgnoreCase("winddash")) {
            plugin.getMagicManager().castWindDash(player);
            return true;
        }

        if (args[0].equalsIgnoreCase("meteor")) {
            plugin.getMagicManager().castMeteor(player);
            return true;
        }

        if (args[0].equalsIgnoreCase("timewarp")) {
            plugin.getMagicManager().castTimeWarp(player);
            return true;
        }

        if (args[0].equalsIgnoreCase("voidstrike")) {
            plugin.getMagicManager().castVoidStrike(player);
            return true;
        }

        if (args[0].equalsIgnoreCase("cooldowns")) {
            String cooldownInfo = plugin.getMagicManager().getCooldownInfo(player);
            player.sendMessage(cooldownInfo);
            return true;
        }

        player.sendMessage(ChatColor.RED + "Использование: /magic [fireball|teleport|shield|lightning|heal|frostnova|winddash|meteor|timewarp|voidstrike|cooldowns]");
        return true;
    }

    private boolean handleRuneCommand(Player player, String[] args) {
        if (!player.hasPermission(Permissions.MAGIC_USE)) {
            player.sendMessage(ChatColor.RED + "У вас нет прав на использование рун.");
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("info")) {
            String runeInfo = plugin.getRuneManager().getPlayerRunesInfo(player);
            player.sendMessage(runeInfo);
            return true;
        }

        if (args[0].equalsIgnoreCase("random")) {
            if (player.hasPermission(Permissions.ADMIN)) {
                plugin.getRuneManager().generateRandomRune(player);
            } else {
                player.sendMessage(ChatColor.RED + "Нет прав для получения случайной руны.");
            }
            return true;
        }

        if (args[0].equalsIgnoreCase("give") && args.length >= 3) {
            if (player.hasPermission(Permissions.ADMIN)) {
                Player target = plugin.getServer().getPlayer(args[1]);
                if (target == null) {
                    player.sendMessage(ChatColor.RED + "Игрок не найден.");
                    return true;
                }

                try {
                    com.fx_moli.epicworldcore.managers.RuneManager.RuneType rune =
                        com.fx_moli.epicworldcore.managers.RuneManager.RuneType.valueOf(args[2].toUpperCase());
                    plugin.getRuneManager().giveRune(target, rune);
                    player.sendMessage(ChatColor.GREEN + "Руна выдана игроку " + target.getName());
                } catch (IllegalArgumentException e) {
                    player.sendMessage(ChatColor.RED + "Неизвестная руна. Доступные: FIRE, WATER, EARTH, AIR, DARKNESS, LIGHT, TIME, SPACE");
                }
            } else {
                player.sendMessage(ChatColor.RED + "Нет прав для выдачи рун.");
            }
            return true;
        }

        if (args[0].equalsIgnoreCase("clear")) {
            if (player.hasPermission(Permissions.ADMIN)) {
                plugin.getRuneManager().clearCooldowns(player);
                player.sendMessage(ChatColor.GREEN + "Кулдауны рун очищены!");
            } else {
                player.sendMessage(ChatColor.RED + "Нет прав для очистки кулдаунов.");
            }
            return true;
        }

        player.sendMessage(ChatColor.RED + "Использование: /rune [info|random|give <игрок> <руна>|clear]");
        return true;
    }

    private boolean handleStaffCommand(Player player, String[] args) {
        if (!player.hasPermission(Permissions.MAGIC_USE)) {
            player.sendMessage(ChatColor.RED + "У вас нет прав на использование посохов.");
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("info")) {
            if (plugin.getStaffManager() == null) {
                player.sendMessage("§cСистема посохов не активна!");
                return true;
            }
            ItemStack mainHand = player.getInventory().getItemInMainHand();
            if (plugin.getStaffManager().isStaff(mainHand)) {
                plugin.getStaffManager().showStaffInfo(player, mainHand);
            } else {
                player.sendMessage("§cВозьмите посох в руки для просмотра информации!");
            }
            return true;
        }

        if (args[0].equalsIgnoreCase("list")) {
            if (plugin.getStaffManager() == null) {
                player.sendMessage("§cСистема посохов не активна!");
                return true;
            }
            String staffList = plugin.getStaffManager().getStaffListInfo();
            player.sendMessage(staffList);
            return true;
        }

        if (args[0].equalsIgnoreCase("upgrade")) {
            if (plugin.getStaffManager() == null) {
                player.sendMessage("§cСистема посохов не активна!");
                return true;
            }
            ItemStack mainHand = player.getInventory().getItemInMainHand();
            if (plugin.getStaffManager().isStaff(mainHand)) {
                plugin.getStaffManager().upgradeStaff(player, mainHand);
            } else {
                player.sendMessage("§cВозьмите посох в руки для улучшения!");
            }
            return true;
        }

        if (args[0].equalsIgnoreCase("give") && args.length >= 3) {
            if (player.hasPermission(Permissions.ADMIN)) {
                if (plugin.getStaffManager() == null) {
                    player.sendMessage("§cСистема посохов не активна!");
                    return true;
                }
                Player target = plugin.getServer().getPlayer(args[1]);
                if (target == null) {
                    player.sendMessage(ChatColor.RED + "Игрок не найден.");
                    return true;
                }

                try {
                    com.fx_moli.epicworldcore.managers.StaffManager.StaffType staffType =
                        com.fx_moli.epicworldcore.managers.StaffManager.StaffType.valueOf(args[2].toUpperCase());
                    plugin.getStaffManager().giveStaff(target, staffType);
                    player.sendMessage(ChatColor.GREEN + "Посох выдан игроку " + target.getName());
                } catch (IllegalArgumentException e) {
                    player.sendMessage(ChatColor.RED + "Неизвестный посох. Доступные: APPRENTICE, WIZARD, ARCHMAGE, GRANDMASTER, CELESTIAL");
                }
            } else {
                player.sendMessage(ChatColor.RED + "Нет прав для выдачи посохов.");
            }
            return true;
        }

        player.sendMessage(ChatColor.RED + "Использование: /staff [info|list|upgrade|give <игрок> <посох>]");
        return true;
    }

    private boolean handleCraftCommand(Player player, String[] args) {
        if (!player.hasPermission(Permissions.MAGIC_USE)) {
            player.sendMessage(ChatColor.RED + "У вас нет прав на использование крафта.");
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("guide")) {
            if (plugin.getCraftingManager() == null) {
                player.sendMessage("§cСистема крафта не активна!");
                return true;
            }
            String guide = plugin.getCraftingManager().getCraftingGuide();
            player.sendMessage(guide);
            return true;
        }

        if (args[0].equalsIgnoreCase("recipes")) {
            if (plugin.getCraftingManager() == null) {
                player.sendMessage("§cСистема крафта не активна!");
                return true;
            }
            List<String> recipes = plugin.getCraftingManager().getAvailableRecipes(player);
            player.sendMessage("§6§l=== ДОСТУПНЫЕ РЕЦЕПТЫ ===");
            if (recipes.isEmpty()) {
                player.sendMessage("§cНет доступных рецептов для вашего уровня.");
            } else {
                for (String recipe : recipes) {
                    player.sendMessage(recipe);
                }
            }
            return true;
        }

        player.sendMessage(ChatColor.RED + "Использование: /craft [guide|recipes]");
        return true;
    }

    private boolean handleSpecCommand(Player player, String[] args) {
        if (!player.hasPermission(Permissions.MAGIC_USE)) {
            player.sendMessage(ChatColor.RED + "У вас нет прав на специализации.");
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("info")) {
            if (plugin.getSpecializationManager() == null) {
                player.sendMessage("§cСистема специализаций не активна!");
                return true;
            }
            String info = plugin.getSpecializationManager().getSpecializationInfo(player);
            player.sendMessage(info);
            return true;
        }

        if (args[0].equalsIgnoreCase("choose") && args.length >= 2) {
            if (plugin.getSpecializationManager() == null) {
                player.sendMessage("§cСистема специализаций не активна!");
                return true;
            }

            if (plugin.getSpecializationManager().hasSpecialization(player)) {
                player.sendMessage("§cУ вас уже есть специализация! Используйте /spec reset для сброса.");
                return true;
            }

            try {
                com.fx_moli.epicworldcore.managers.SpecializationManager.Specialization spec =
                    com.fx_moli.epicworldcore.managers.SpecializationManager.Specialization.valueOf(args[1].toUpperCase());
                plugin.getSpecializationManager().setSpecialization(player, spec);
                player.sendMessage(ChatColor.GREEN + "Специализация выбрана: " + spec.getName());
            } catch (IllegalArgumentException e) {
                player.sendMessage(ChatColor.RED + "Неизвестная специализация. Доступные: FIRE, ICE, TIME, DARKNESS");
            }
            return true;
        }

        if (args[0].equalsIgnoreCase("reset")) {
            if (plugin.getSpecializationManager() == null) {
                player.sendMessage("§cСистема специализаций не активна!");
                return true;
            }
            plugin.getSpecializationManager().resetSpecialization(player);
            return true;
        }

        if (args[0].equalsIgnoreCase("list")) {
            player.sendMessage("§6§l=== ДОСТУПНЫЕ СПЕЦИАЛИЗАЦИИ ===");
            player.sendMessage("§c🔥 FIRE §7- Огненная магия (урон и разрушение)");
            player.sendMessage("§b❄ ICE §7- Ледяная магия (контроль и защита)");
            player.sendMessage("§d⏰ TIME §7- Магия времени (скорость и телепорт)");
            player.sendMessage("§5🌑 DARKNESS §7- Темная магия (призыв и хаос)");
            return true;
        }

        player.sendMessage(ChatColor.RED + "Использование: /spec [info|choose <тип>|reset|list]");
        return true;
    }

    private boolean handleTalentCommand(Player player, String[] args) {
        if (!player.hasPermission(Permissions.MAGIC_USE)) {
            player.sendMessage(ChatColor.RED + "У вас нет прав на таланты.");
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("info")) {
            if (plugin.getSpecializationManager() == null) {
                player.sendMessage("§cСистема специализаций не активна!");
                return true;
            }
            String info = plugin.getSpecializationManager().getTalentsInfo(player);
            player.sendMessage(info);
            return true;
        }

        if (args[0].equalsIgnoreCase("upgrade") && args.length >= 2) {
            if (plugin.getSpecializationManager() == null) {
                player.sendMessage("§cСистема специализаций не активна!");
                return true;
            }

            try {
                com.fx_moli.epicworldcore.managers.SpecializationManager.Talent talent =
                    com.fx_moli.epicworldcore.managers.SpecializationManager.Talent.valueOf(args[1].toUpperCase());
                boolean success = plugin.getSpecializationManager().upgradeTalent(player, talent);
                if (success) {
                    player.sendMessage(ChatColor.GREEN + "Талант улучшен!");
                }
            } catch (IllegalArgumentException e) {
                player.sendMessage(ChatColor.RED + "Неизвестный талант. Используйте /talent info для просмотра доступных.");
            }
            return true;
        }

        player.sendMessage(ChatColor.RED + "Использование: /talent [info|upgrade <талант>]");
        return true;
    }

    private boolean handleRitualCommand(Player player, String[] args) {
        if (!player.hasPermission(Permissions.MAGIC_USE)) {
            player.sendMessage(ChatColor.RED + "У вас нет прав на ритуалы.");
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("info")) {
            if (plugin.getRitualManager() == null) {
                player.sendMessage("§cСистема ритуалов не активна!");
                return true;
            }
            String info = plugin.getRitualManager().getRitualInfo();
            player.sendMessage(info);
            return true;
        }

        if (args[0].equalsIgnoreCase("start") && args.length >= 2) {
            if (plugin.getRitualManager() == null) {
                player.sendMessage("§cСистема ритуалов не активна!");
                return true;
            }

            if (plugin.getRitualManager().hasActiveRitual(player)) {
                player.sendMessage("§cУ вас уже есть активный ритуал!");
                return true;
            }

            try {
                com.fx_moli.epicworldcore.managers.RitualManager.RitualType ritual =
                    com.fx_moli.epicworldcore.managers.RitualManager.RitualType.valueOf(args[1].toUpperCase().replace("-", "_"));

                boolean success = plugin.getRitualManager().startRitual(player, ritual, player.getLocation());
                if (success) {
                    player.sendMessage(ChatColor.GREEN + "Ритуал начат!");
                }
            } catch (IllegalArgumentException e) {
                player.sendMessage(ChatColor.RED + "Неизвестный ритуал. Доступные: STAFF_ENHANCEMENT, ELEMENTAL_BINDING, SOUL_INFUSION, ARCANE_RESONANCE");
            }
            return true;
        }

        if (args[0].equalsIgnoreCase("cancel")) {
            if (plugin.getRitualManager() == null) {
                player.sendMessage("§cСистема ритуалов не активна!");
                return true;
            }
            plugin.getRitualManager().cancelRitual(player);
            return true;
        }

        player.sendMessage(ChatColor.RED + "Использование: /ritual [info|start <тип>|cancel]");
        return true;
    }

    private boolean handleCombatCommand(Player player, String[] args) {
        if (!player.hasPermission(Permissions.MAGIC_USE)) {
            player.sendMessage(ChatColor.RED + "У вас нет прав на боевую магию.");
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("info")) {
            if (plugin.getCombatMagicManager() == null) {
                player.sendMessage("§cСистема боевой магии не активна!");
                return true;
            }
            String info = plugin.getCombatMagicManager().getCombatInfo(player);
            player.sendMessage(info);
            return true;
        }

        if (args[0].equalsIgnoreCase("mode") && args.length >= 2) {
            if (plugin.getCombatMagicManager() == null) {
                player.sendMessage("§cСистема боевой магии не активна!");
                return true;
            }
            try {
                CombatMagicManager.CombatMode mode =
                    CombatMagicManager.CombatMode.valueOf(args[1].toUpperCase());
                plugin.getCombatMagicManager().setCombatMode(player, mode);
            } catch (IllegalArgumentException e) {
                player.sendMessage(ChatColor.RED + "Неизвестный режим. Доступные: DESTRUCTION, PROTECTION, SUPPORT, CONTROL, CHAOS");
            }
            return true;
        }

        if (args[0].equalsIgnoreCase("spell") && args.length >= 2) {
            if (plugin.getCombatMagicManager() == null) {
                player.sendMessage("§cСистема боевой магии не активна!");
                return true;
            }

            String spellName = args[1].toLowerCase();
            switch (spellName) {
                case "missile":
                    Entity target = getTargetEntity(player, 20);
                    if (target != null) {
                        plugin.getCombatMagicManager().castMagicMissile(player, target);
                    } else {
                        player.sendMessage("§cНет цели в поле зрения!");
                    }
                    break;
                case "chainlightning":
                    plugin.getCombatMagicManager().castChainLightning(player);
                    break;
                case "battleshield":
                    plugin.getCombatMagicManager().castBattleShield(player);
                    break;
                case "shadowstep":
                    plugin.getCombatMagicManager().castShadowStep(player);
                    break;
                case "explosion":
                    plugin.getCombatMagicManager().castArcaneExplosion(player);
                    break;
                case "drain":
                    Entity drainTarget = getTargetEntity(player, 15);
                    if (drainTarget instanceof org.bukkit.entity.LivingEntity) {
                        plugin.getCombatMagicManager().castLifeDrain(player, (org.bukkit.entity.LivingEntity) drainTarget);
                    } else {
                        player.sendMessage("§cНет подходящей цели!");
                    }
                    break;
                default:
                    player.sendMessage("§cНеизвестное заклинание! Доступные: missile, chainlightning, battleshield, shadowstep, explosion, drain");
                    return true;
            }
            return true;
        }

        player.sendMessage(ChatColor.RED + "Использование: /combat [info|mode <режим>|spell <заклинание>]");
        return true;
    }

    private Entity getTargetEntity(Player player, int range) {
        return player.getTargetEntity(range);
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "=== EpicWorldCore Help ===");
        sender.sendMessage(ChatColor.YELLOW + "/ewc help - Показать эту справку");
        sender.sendMessage(ChatColor.YELLOW + "/ewc reload - Перезагрузить конфиг (Админ)");
        sender.sendMessage(ChatColor.YELLOW + "/energy info - Проверить энергию и уровень");
        sender.sendMessage(ChatColor.YELLOW + "/energy level - Показать уровень энергии");
        sender.sendMessage(ChatColor.YELLOW + "/energy charge - Зарядить инструмент");
        sender.sendMessage(ChatColor.YELLOW + "/dungeon enter - Войти в подземелье");
        sender.sendMessage(ChatColor.YELLOW + "/dungeon list - Список активных подземелий");
        sender.sendMessage(ChatColor.YELLOW + "/boss summon - Призвать босса (Админ)");
        sender.sendMessage(ChatColor.YELLOW + "/magic [spell] - Использовать заклинание");
        sender.sendMessage(ChatColor.YELLOW + "/rune info - Показать ваши руны");
        sender.sendMessage(ChatColor.YELLOW + "/rune random - Получить случайную руну (Админ)");
        sender.sendMessage(ChatColor.YELLOW + "/staff info - Информация о посохе в руке");
        sender.sendMessage(ChatColor.YELLOW + "/staff list - Список всех посохов");
        sender.sendMessage(ChatColor.YELLOW + "/staff upgrade - Улучшить посох");
        sender.sendMessage(ChatColor.YELLOW + "/craft guide - Гид по магическому крафту");
        sender.sendMessage(ChatColor.YELLOW + "/craft recipes - Доступные рецепты");
        sender.sendMessage(ChatColor.YELLOW + "/combat info - Информация о боевой магии");
        sender.sendMessage(ChatColor.YELLOW + "/combat mode <режим> - Сменить боевой режим");
        sender.sendMessage(ChatColor.YELLOW + "/combat spell <заклинание> - Боевое заклинание");
    }
}
