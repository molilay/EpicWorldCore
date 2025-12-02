package com.fx_moli.epicworldcore.config;

import com.fx_moli.epicworldcore.EpicWorldCore;
import org.bukkit.configuration.file.FileConfiguration;

public class ConfigManager {
    private final EpicWorldCore plugin;
    private FileConfiguration config;

    public ConfigManager(EpicWorldCore plugin) {
        this.plugin = plugin;
        this.config = plugin.getConfig();
        reloadConfig();
    }

    public void reloadConfig() {
        plugin.reloadConfig();
        config = plugin.getConfig();
    }

    public boolean isFeatureEnabled(String feature) {
        return config.getBoolean("general.enable-" + feature, true);
    }

    public int getRegionRadius() {
        return config.getInt("dynamic-world.region-radius", 100);
    }

    public double getBossHealthMultiplier() {
        return config.getDouble("bosses.health-multiplier", 2.0);
    }

    public double getBossDamageMultiplier() {
        return config.getDouble("bosses.damage-multiplier", 1.5);
    }

    public boolean isDebugMode() {
        return config.getBoolean("general.debug", false);
    }

    public FileConfiguration getConfig() {
        return config;
    }
}