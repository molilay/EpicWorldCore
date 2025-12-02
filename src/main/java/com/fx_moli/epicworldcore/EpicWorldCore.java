package com.fx_moli.epicworldcore;

import com.fx_moli.epicworldcore.config.ConfigManager;
import com.fx_moli.epicworldcore.listeners.*;
import com.fx_moli.epicworldcore.commands.EpicWorldCoreCommand;
import com.fx_moli.epicworldcore.managers.*;
import com.fx_moli.epicworldcore.tasks.*;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public class EpicWorldCore extends JavaPlugin {

    private static EpicWorldCore instance;
    private ConfigManager configManager;
    private EnergyManager energyManager;
    private DungeonManager dungeonManager;
    private BossManager bossManager;
    private MagicManager magicManager;
    private ScoreboardManager scoreboardManager;
    private RuneManager runeManager;
    private StaffManager staffManager;
    private CraftingManager craftingManager;
    private CombatMagicManager combatMagicManager;
    private SpecializationManager specializationManager;
    private RitualManager ritualManager;
    private VisualEffectsManager visualEffectsManager;

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();

        configManager = new ConfigManager(this);
        energyManager = new EnergyManager(this);
        dungeonManager = new DungeonManager(this);
        bossManager = new BossManager(this);
        magicManager = new MagicManager(this);
        scoreboardManager = new ScoreboardManager(this);
        runeManager = new RuneManager(this);
        staffManager = new StaffManager(this);
        craftingManager = new CraftingManager(this);
        combatMagicManager = new CombatMagicManager(this);
        specializationManager = new SpecializationManager(this);
        ritualManager = new RitualManager(this);
        visualEffectsManager = new VisualEffectsManager(this);

        Bukkit.getPluginManager().registerEvents(new BlockListener(this), this);
        Bukkit.getPluginManager().registerEvents(new EntityListener(this), this);
        Bukkit.getPluginManager().registerEvents(new PlayerListener(this), this);
        Bukkit.getPluginManager().registerEvents(new WorldReactionListener(this), this);
        Bukkit.getPluginManager().registerEvents(craftingManager, this);

        getCommand("epicworldcore").setExecutor(new EpicWorldCoreCommand(this));
        getCommand("energy").setExecutor(new EpicWorldCoreCommand(this));
        getCommand("dungeon").setExecutor(new EpicWorldCoreCommand(this));
        getCommand("boss").setExecutor(new EpicWorldCoreCommand(this));
        getCommand("magic").setExecutor(new EpicWorldCoreCommand(this));
        getCommand("rune").setExecutor(new EpicWorldCoreCommand(this));
        getCommand("staff").setExecutor(new EpicWorldCoreCommand(this));
        getCommand("craft").setExecutor(new EpicWorldCoreCommand(this));
        getCommand("combat").setExecutor(new EpicWorldCoreCommand(this));
        getCommand("spec").setExecutor(new EpicWorldCoreCommand(this));
        getCommand("talent").setExecutor(new EpicWorldCoreCommand(this));
        getCommand("ritual").setExecutor(new EpicWorldCoreCommand(this));

        new DynamicWorldTask(this).runTaskTimer(this, 20L, 20L * 60);
        new AIEntityTask(this).runTaskTimer(this, 10L, 10L);
        new ScoreboardUpdateTask(this).runTaskTimer(this, 20L, 20L);
        new StaffParticleTask(this).runTaskTimer(this, 20L, 2L);

        getLogger().info("EpicWorldCore enabled by FX_MOLI!");
    }

    @Override
    public void onDisable() {
        getLogger().info("EpicWorldCore disabled by FX_MOLI!");
    }

    public static EpicWorldCore getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public EnergyManager getEnergyManager() {
        return energyManager;
    }

    public DungeonManager getDungeonManager() {
        return dungeonManager;
    }

    public BossManager getBossManager() {
        return bossManager;
    }

    public MagicManager getMagicManager() {
        return magicManager;
    }

    public ScoreboardManager getScoreboardManager() {
        return scoreboardManager;
    }

    public RuneManager getRuneManager() {
        return runeManager;
    }

    public StaffManager getStaffManager() {
        return staffManager;
    }

    public CraftingManager getCraftingManager() {
        return craftingManager;
    }

    public CombatMagicManager getCombatMagicManager() {
        return combatMagicManager;
    }

    public SpecializationManager getSpecializationManager() {
        return specializationManager;
    }

    public RitualManager getRitualManager() {
        return ritualManager;
    }

    public VisualEffectsManager getVisualEffectsManager() {
        return visualEffectsManager;
    }
}
