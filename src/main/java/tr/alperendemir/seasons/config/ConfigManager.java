package tr.alperendemir.seasons.config;

import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import tr.alperendemir.seasons.Seasons;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashSet;
import java.util.Set;

public class ConfigManager {

    private final Seasons plugin;
    private FileConfiguration config;
    private FileConfiguration seasonsConfig;
    private Set<String> disabledWorlds;

    public ConfigManager() {
        plugin = Seasons.getInstance();
        saveDefaultConfig();
        config = plugin.getConfig();
        loadSeasonsConfig();
        loadDisabledWorlds();
    }

    public void saveDefaultConfig() {
        File configFile = new File(plugin.getDataFolder(), "config.yml");
        if (!configFile.exists()) {
            plugin.saveResource("config.yml", false);
        }

        // Use the plugin's own config instance so the bundled defaults below also
        // apply to existing config.yml files that are missing newer keys.
        config = plugin.getConfig();

        InputStream defaultConfigStream = plugin.getResource("config.yml");
        if (defaultConfigStream != null) {
            YamlConfiguration defaultConfig = YamlConfiguration.loadConfiguration(new InputStreamReader(defaultConfigStream));
            config.setDefaults(defaultConfig);
        }
    }

    private void loadSeasonsConfig() {
        File seasonsConfigFile = new File(plugin.getDataFolder(), "seasons.yml");
        if (!seasonsConfigFile.exists()) {
            plugin.saveResource("seasons.yml", false);
        }
        seasonsConfig = YamlConfiguration.loadConfiguration(seasonsConfigFile);
    }

    public void saveSeasonsConfig() {
        File seasonsConfigFile = new File(plugin.getDataFolder(), "seasons.yml");
        try {
            seasonsConfig.save(seasonsConfigFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save seasons.yml!");
            e.printStackTrace();
        }
    }

    /** Length of one season in ticks (20 ticks = 1 second); default 216000 = 3 hours. */
    public long getSeasonDurationTicks() {
        return Math.max(20L, config.getLong("season-duration-ticks", 216_000L));
    }

    public String getCurrentSeasonName() {
        return seasonsConfig.getString("current-season", "SPRING"); // Get from seasons.yml
    }

    public FileConfiguration getSeasonsConfig() {
        return seasonsConfig;
    }

    // --- Other config options ---

    public boolean isTemperatureInFahrenheit() {
        return config.getBoolean("temperature-in-fahrenheit", false);
    }

    public double getColdEffectThreshold() {
        return config.getDouble("cold-effect-threshold", -10.0);
    }

    public double getHeatEffectThreshold() {
        return config.getDouble("heat-effect-threshold", 40.0);
    }

    public boolean areVisualEffectsEnabled() {
        return config.getBoolean("visual-effects.enabled", true);
    }

    public int getTemperatureUpdateInterval() {
        return config.getInt("temperature-update-interval", 2);
    }

    public boolean isDisplayTemperatureEnabled() {
        return config.getBoolean("display-temperature", true);
    }

    // --- Disabled Worlds ---

    private void loadDisabledWorlds() {
        // World names are matched exactly against loaded worlds. Entries that do
        // not match an existing world are never looked up, so they are silently
        // ignored without printing any warning.
        disabledWorlds = new HashSet<>(config.getStringList("disabled-worlds"));
    }

    public boolean isWorldDisabled(String worldName) {
        return worldName != null && disabledWorlds.contains(worldName);
    }

    public boolean isWorldDisabled(World world) {
        return world != null && isWorldDisabled(world.getName());
    }

    /**
     * Seasons (effects, crop growth, mob spawns) only happen in overworld-type worlds that are
     * not disabled. The Nether and the End have no seasons; they keep a fixed temperature.
     */
    public boolean isNotSeasonal(World world) {
        return world == null || isWorldDisabled(world) || world.getEnvironment() != World.Environment.NORMAL;
    }

    /** Re-reads config.yml (for /season reload). */
    public void reload() {
        plugin.reloadConfig();
        saveDefaultConfig();
        loadDisabledWorlds();
    }

    // --- Temperature Effects ---
    public boolean isColdSlownessEnabled() {
        return config.getBoolean("temperature-effects.cold.slowness.enabled", true);
    }

    public double getColdSlownessAmplifierPerDegree() {
        return config.getDouble("temperature-effects.cold.slowness.amplifier-per-degree", 0.2);
    }

    public int getColdSlownessMaxAmplifier() {
        return config.getInt("temperature-effects.cold.slowness.max-amplifier", 5);
    }

    public boolean isColdHungerEnabled() {
        return config.getBoolean("temperature-effects.cold.hunger.enabled", true);
    }

    public double getColdHungerAmplifierPerDegree() {
        return config.getDouble("temperature-effects.cold.hunger.amplifier-per-degree", 0.2);
    }

    public int getColdHungerMaxAmplifier() {
        return config.getInt("temperature-effects.cold.hunger.max-amplifier", 5);
    }

    public boolean isFreezingDamageEnabled() {
        return config.getBoolean("temperature-effects.cold.freezing-damage.enabled", true);
    }

    public double getFreezingDamageThresholdOffset() {
        return config.getDouble("temperature-effects.cold.freezing-damage.threshold-offset", -10.0);
    }

    public double getFreezingDamagePerDegree() {
        return config.getDouble("temperature-effects.cold.freezing-damage.damage-per-degree", 0.2);
    }

    public boolean isHeatSlownessEnabled() {
        return config.getBoolean("temperature-effects.heat.slowness.enabled", true);
    }

    public double getHeatSlownessAmplifierPerDegree() {
        return config.getDouble("temperature-effects.heat.slowness.amplifier-per-degree", 0.2);
    }

    public int getHeatSlownessMaxAmplifier() {
        return config.getInt("temperature-effects.heat.slowness.max-amplifier", 5);
    }

    public boolean isHeatHungerEnabled() {
        return config.getBoolean("temperature-effects.heat.hunger.enabled", true);
    }

    public double getHeatHungerAmplifierPerDegree() {
        return config.getDouble("temperature-effects.heat.hunger.amplifier-per-degree", 0.2);
    }

    public int getHeatHungerMaxAmplifier() {
        return config.getInt("temperature-effects.heat.hunger.max-amplifier", 5);
    }

    public boolean isHeatBurningEnabled() {
        return config.getBoolean("temperature-effects.heat.burning.enabled", true);
    }

    public int getHeatBurningTicksPerDegree() {
        return config.getInt("temperature-effects.heat.burning.ticks-per-degree", 4);
    }

    /** Degrees above heat-effect-threshold where burning starts. */
    public double getHeatBurningThresholdOffset() {
        return config.getDouble("temperature-effects.heat.burning.threshold-offset", 10.0);
    }

    /** The first cold tier (frost on the screen, Slowness I) starts at this temperature. */
    public boolean isChillEnabled() {
        return config.getBoolean("temperature-effects.cold.chill.enabled", true);
    }

    public double getChillThreshold() {
        return config.getDouble("temperature-effects.cold.chill.threshold", 0.0);
    }

    public boolean isChillSlownessEnabled() {
        return config.getBoolean("temperature-effects.cold.chill.slowness", true);
    }

    public boolean isFrostOverlayEnabled() {
        return config.getBoolean("temperature-effects.cold.chill.frost-overlay", true);
    }

    /** Most freezing damage per update (2.0 = one heart). */
    public double getFreezingDamageMax() {
        return config.getDouble("temperature-effects.cold.freezing-damage.max-damage", 2.0);
    }

    /** How fast exposed crops grow in winter: 0 = not at all, 0.5 = half speed, 1 = normal. */
    public double getWinterCropGrowth() {
        return Math.max(0, Math.min(1, config.getDouble("season-settings.winter.outdoor-crop-growth", 0.5)));
    }

    public int getHeatBurningMaxTicks() {
        return config.getInt("temperature-effects.heat.burning.max-ticks", 100);
    }

    public String getWinterWaterFreezingOption() {
        return config.getString("season-settings.winter.water-freezing", "disabled");
    }

    public boolean isSummerBerryBushSpawningEnabled() {
        return config.getBoolean("season-settings.summer.berry-bush-spawning", true);
    }
}