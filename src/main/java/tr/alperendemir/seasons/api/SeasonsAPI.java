package tr.alperendemir.seasons.api;

import tr.alperendemir.seasons.Seasons;
import tr.alperendemir.seasons.season.SeasonManager;
import tr.alperendemir.seasons.season.SeasonManager.Season;

import java.time.Duration;

/**
 * Entry point for other plugins. The season is global (one for the whole server). Listen to
 * {@link SeasonChangeEvent} to hear changes. Call from the main thread, after Seasons is enabled
 * (add it to depend in your plugin.yml).
 */
public final class SeasonsAPI {
    private SeasonsAPI() {
    }

    private static SeasonManager manager() {
        Seasons plugin = Seasons.getInstance();
        if (plugin == null || plugin.getSeasonManager() == null) {
            throw new IllegalStateException("Seasons is not enabled");
        }
        return plugin.getSeasonManager();
    }

    public static Season getCurrentSeason() {
        return manager().getCurrentSeason();
    }

    public static Season getNextSeason() {
        return manager().getNextSeason();
    }

    /** Time until the next season change; zero if it is due. */
    public static Duration getTimeLeft() {
        return manager().getTimeLeft();
    }

    /** Epoch millis when the current season ends. */
    public static long getSeasonEndsAt() {
        return manager().getSeasonEndsAt();
    }

    /** Switches season now; the new season lasts a full season-duration. Fires {@link SeasonChangeEvent}. */
    public static void setSeason(Season season) {
        manager().setSeason(season);
    }
}
