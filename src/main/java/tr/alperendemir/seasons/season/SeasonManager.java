package tr.alperendemir.seasons.season;

import org.bukkit.Bukkit;
import org.bukkit.event.HandlerList;
import tr.alperendemir.seasons.Seasons;
import tr.alperendemir.seasons.api.SeasonChangeEvent;
import tr.alperendemir.seasons.config.ConfigManager;
import tr.alperendemir.seasons.effects.AutumnEffects;
import tr.alperendemir.seasons.effects.SpringEffects;
import tr.alperendemir.seasons.effects.SummerEffects;
import tr.alperendemir.seasons.effects.WinterEffects;

import java.time.Duration;
import java.util.Locale;

public class SeasonManager {

    private final Seasons plugin;
    private Season currentSeason;
    private SpringEffects springEffects;
    private WinterEffects winterEffects;
    private SummerEffects summerEffects;
    private AutumnEffects autumnEffects;
    private int seasonDuration; // Duration in minutes
    private long seasonStartRealTime; // System time when the season started

    public SeasonManager(Seasons plugin) {
        this.plugin = plugin;
        plugin.getLogger().info("SeasonManager constructor called."); // Debug log

        // Load configuration but do not start timers yet
        loadConfiguration();
    }

    /**
     * Starts the season timer and activates effects for the current season.
     * This method should be called after the plugin is fully enabled.
     */
    public void start() {
        plugin.getLogger().info("Starting SeasonManager timers and effects.");
        startSeasonTimer();
        activateCurrentSeasonEffects();
    }

    private void loadConfiguration() {
        ConfigManager configManager = plugin.getConfigManager();

        plugin.getLogger().info("SeasonManager loading configuration."); // Debug log

        // Load season duration from config.yml using ConfigManager's method
        seasonDuration = configManager.getSeasonDuration();
        plugin.getLogger().info("Season duration loaded: " + seasonDuration); // Debug log

        // Load the current season from seasons.yml using ConfigManager
        String seasonName = configManager.getCurrentSeasonName();
        plugin.getLogger().info("Current season loaded from config: " + seasonName); // Debug log

        currentSeason = parseSeason(seasonName);

        // The start time is saved in seasons.yml, so a restart continues the season instead of
        // starting it over. Older files have none: the season starts now.
        long saved = plugin.getConfigManager().getSeasonsConfig().getLong("season-started-at", 0L);
        if (saved > 0 && saved <= System.currentTimeMillis()) {
            seasonStartRealTime = saved;
        } else {
            seasonStartRealTime = System.currentTimeMillis();
            saveCurrentSeasonData();
        }
    }

    /** The season in seasons.yml; SPRING (with a warning) if it is missing or misspelled. */
    private Season parseSeason(String name) {
        if (name != null) {
            try {
                return Season.valueOf(name.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                // falls through to the warning
            }
        }
        plugin.getLogger().warning("current-season '" + name + "' in seasons.yml is not SPRING, SUMMER, AUTUMN or WINTER. Defaulting to SPRING.");
        return Season.SPRING;
    }

    /** Switches to {@code newSeason} now (commands, other plugins); it lasts a full season from now. */
    public void setSeason(Season newSeason) {
        changeTo(newSeason, System.currentTimeMillis());
    }

    private void changeTo(Season newSeason, long startedAt) {
        if (currentSeason == newSeason) {
            return; // Season is already the same
        }
        Season previous = currentSeason;

        // Clean up previous season's effects
        unregisterSeasonEffects(currentSeason);

        currentSeason = newSeason;
        seasonStartRealTime = startedAt;
        saveCurrentSeasonData();

        // Activate effects for the new season
        activateCurrentSeasonEffects();

        Bukkit.getPluginManager().callEvent(new SeasonChangeEvent(previous, newSeason));
    }

    private void unregisterSeasonEffects(Season season) {
        switch (season) {
            case SPRING:
                if (springEffects != null) {
                    HandlerList.unregisterAll(springEffects);
                    springEffects = null;
                }
                break;
            case WINTER:
                if (winterEffects != null) {
                    HandlerList.unregisterAll(winterEffects);
                    winterEffects = null;
                }
                break;
            case SUMMER:
                if (summerEffects != null) {
                    HandlerList.unregisterAll(summerEffects);
                    summerEffects = null;
                }
                break;
            case AUTUMN:
                if (autumnEffects != null) {
                    HandlerList.unregisterAll(autumnEffects);
                    autumnEffects = null;
                }
                break;
        }
    }

    public void activateCurrentSeasonEffects() {
        plugin.getLogger().info("Activating effects for season: " + currentSeason);
        switch (currentSeason) {
            case SPRING:
                springEffects = new SpringEffects(plugin);
                break;
            case WINTER:
                winterEffects = new WinterEffects(plugin);
                winterEffects.startWinterEffects();
                break;
            case SUMMER:
                summerEffects = new SummerEffects(plugin);
                summerEffects.startSummerEffects();
                break;
            case AUTUMN:
                autumnEffects = new AutumnEffects(plugin);
                autumnEffects.startAutumnEffects();
                break;
        }
    }

    public Season getCurrentSeason() {
        return currentSeason;
    }

    /** The season after the current one. */
    public Season getNextSeason() {
        return Season.values()[(currentSeason.ordinal() + 1) % Season.values().length];
    }

    /** Epoch millis when the current season started. */
    public long getSeasonStartedAt() {
        return seasonStartRealTime;
    }

    /** Epoch millis when the current season ends (season-duration after it started). */
    public long getSeasonEndsAt() {
        return seasonStartRealTime + Math.max(1, seasonDuration) * 60_000L;
    }

    /** Time until the next season change; zero if it is due. */
    public Duration getTimeLeft() {
        return Duration.ofMillis(Math.max(0, getSeasonEndsAt() - System.currentTimeMillis()));
    }

    private void startSeasonTimer() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (isSeasonChangeDue()) {
                changeSeason();
            }
        }, 0L, 60 * 20L); // Check every minute (60 seconds * 20 ticks/second)
    }

    private boolean isSeasonChangeDue() {
        long currentTime = System.currentTimeMillis();
        long elapsedTime = (currentTime - seasonStartRealTime) / (1000 * 60); // Convert to minutes

        return elapsedTime >= seasonDuration;
    }

    /**
     * The timer's change. Seasons stay on their schedule: the new season starts when the old one
     * was due to end, not when the check ran. After long downtime it skips the seasons that
     * passed, so the server lands on the season it would be in had it kept running.
     */
    private void changeSeason() {
        long length = Math.max(1, seasonDuration) * 60_000L;
        long passed = Math.max(1, (System.currentTimeMillis() - seasonStartRealTime) / length);
        int nextSeasonOrdinal = (int) ((currentSeason.ordinal() + passed) % Season.values().length);
        Season next = Season.values()[nextSeasonOrdinal];
        long startedAt = seasonStartRealTime + passed * length;
        if (next == currentSeason) {
            // A whole number of years passed: same season, but its clock moves on.
            seasonStartRealTime = startedAt;
            saveCurrentSeasonData();
        } else {
            changeTo(next, startedAt);
        }
    }

    private void saveCurrentSeasonData() {
        // Save to seasons.yml
        plugin.getConfigManager().getSeasonsConfig().set("current-season", currentSeason.name());
        plugin.getConfigManager().getSeasonsConfig().set("season-started-at", seasonStartRealTime);
        plugin.getConfigManager().saveSeasonsConfig();
    }

    public enum Season {
        SPRING,
        SUMMER,
        AUTUMN,
        WINTER
    }
}