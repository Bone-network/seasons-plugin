package tr.alperendemir.seasons.api;

import org.bukkit.command.CommandSender;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Fired on the main thread when someone runs /season, right after the season lines were sent.
 * Other plugins listen to add their own season-related lines (e.g. featured crops) by sending
 * them to {@link #getSender()}, so /season stays the one place for season info.
 */
public class SeasonInfoEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();

    private final CommandSender sender;

    public SeasonInfoEvent(CommandSender sender) {
        this.sender = sender;
    }

    /** Who ran /season: a player or the console. */
    public CommandSender getSender() {
        return sender;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
