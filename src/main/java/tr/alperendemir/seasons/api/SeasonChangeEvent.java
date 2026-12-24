package tr.alperendemir.seasons.api;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import tr.alperendemir.seasons.season.SeasonManager.Season;

/**
 * Fired on the main thread right after the season changes: by the timer, a command or another
 * plugin calling {@link SeasonsAPI#setSeason}. The new season's effects are already active.
 */
public class SeasonChangeEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();

    private final Season previous;
    private final Season current;

    public SeasonChangeEvent(Season previous, Season current) {
        this.previous = previous;
        this.current = current;
    }

    public Season getPrevious() {
        return previous;
    }

    public Season getCurrent() {
        return current;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
