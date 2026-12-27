package tr.alperendemir.seasons.command;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import tr.alperendemir.seasons.Seasons;
import tr.alperendemir.seasons.api.SeasonInfoEvent;
import tr.alperendemir.seasons.season.SeasonManager;
import tr.alperendemir.seasons.season.SeasonManager.Season;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * /season: the current season, time left, what the season does, the sender's temperature and the
 * next season; then {@link SeasonInfoEvent} lets other plugins add lines (featured crops). /season help lists the subcommands;
 * /season set &lt;season&gt; switches season (bonenetwork.seasons.admin). Text is under
 * messages in config.yml ('&amp;' color codes; {season}, {next}, {time} placeholders).
 */
public class SeasonsCommand implements TabExecutor {
    public static final String ADMIN = "bonenetwork.seasons.admin";

    private final Seasons plugin;

    public SeasonsCommand(Seasons plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String @NotNull [] args) {
        String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "" -> info(sender);
            case "help" -> help(sender);
            case "set" -> set(sender, args);
            case "reload" -> reload(sender);
            default -> sender.sendMessage(color(text("unknown-subcommand").replace("{input}", args[0])));
        }
        return true;
    }

    private void info(CommandSender sender) {
        SeasonManager seasons = plugin.getSeasonManager();
        Season season = seasons.getCurrentSeason();
        send(sender, "info", season, seasons.getNextSeason(), seasons.getTimeLeft());
        String effects = text("effects." + season.name().toLowerCase(Locale.ROOT));
        if (!effects.startsWith("effects.")) sender.sendMessage(color(effects));
        if (sender instanceof Player player) {
            String temperature = temperature(player);
            if (temperature != null) sender.sendMessage(color(text("temperature").replace("{temperature}", temperature)));
        }
        send(sender, "next", season, seasons.getNextSeason(), seasons.getTimeLeft());
        Bukkit.getPluginManager().callEvent(new SeasonInfoEvent(sender));
    }

    /** The player's temperature in the configured unit, or null if it isn't known yet. */
    private String temperature(Player player) {
        double celsius = plugin.getTemperatureAPI().getPlayerTemperature(player);
        if (Double.isNaN(celsius)) return null;
        boolean fahrenheit = plugin.getConfigManager().isTemperatureInFahrenheit();
        double value = fahrenheit ? celsius * 9 / 5 + 32 : celsius;
        return String.format(Locale.ROOT, "%.1f°%s", value, fahrenheit ? "F" : "C");
    }

    private void help(CommandSender sender) {
        for (String line : lines("help")) sender.sendMessage(color(line));
        if (sender.hasPermission(ADMIN)) {
            for (String line : lines("help-admin")) sender.sendMessage(color(line));
        }
    }

    private void set(CommandSender sender, String[] args) {
        if (!sender.hasPermission(ADMIN)) {
            sender.sendMessage(color(text("no-permission")));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(color(text("set-usage")));
            return;
        }
        Season season = parse(args[1]);
        if (season == null) {
            sender.sendMessage(color(text("invalid-season").replace("{input}", args[1])));
            return;
        }
        SeasonManager seasons = plugin.getSeasonManager();
        seasons.setSeason(season);
        send(sender, "set", seasons.getCurrentSeason(), seasons.getNextSeason(), seasons.getTimeLeft());
    }

    private void reload(CommandSender sender) {
        if (!sender.hasPermission(ADMIN)) {
            sender.sendMessage(color(text("no-permission")));
            return;
        }
        plugin.getConfigManager().reload();
        plugin.getSeasonManager().loadLength();
        plugin.getPlayerManager().getTemperatureCalculator().reload();
        sender.sendMessage(color(text("reloaded")));
    }

    private static Season parse(String name) {
        String value = name.trim().toUpperCase(Locale.ROOT);
        if (value.equals("FALL")) return Season.AUTUMN;
        try {
            return Season.valueOf(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private void send(CommandSender sender, String key, Season season, Season next, Duration left) {
        sender.sendMessage(color(text(key)
                .replace("{season}", name(season))
                .replace("{next}", name(next))
                .replace("{time}", format(left))));
    }

    private String name(Season season) {
        return text("season-names." + season.name().toLowerCase(Locale.ROOT));
    }

    private static String format(Duration duration) {
        long days = duration.toDays();
        long hours = duration.toHoursPart();
        long minutes = duration.toMinutesPart();
        if (days > 0) return days + "d " + hours + "h";
        if (hours > 0) return hours + "h " + minutes + "m";
        if (minutes > 0) return minutes + "m";
        return Math.max(0, duration.toSecondsPart()) + "s";
    }

    // Full paths, so keys missing from an older config.yml fall back to the bundled defaults.
    private String text(String key) {
        String value = plugin.getConfig().getString("messages." + key);
        return value != null && !value.isBlank() ? value : key;
    }

    private List<String> lines(String key) {
        return plugin.getConfig().getStringList("messages." + key);
    }

    private static String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String @NotNull [] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            options.add("help");
            if (sender.hasPermission(ADMIN)) {
                options.add("set");
                options.add("reload");
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("set") && sender.hasPermission(ADMIN)) {
            Arrays.stream(Season.values()).forEach(s -> options.add(s.name().toLowerCase(Locale.ROOT)));
        }
        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        return options.stream().filter(o -> o.startsWith(prefix)).toList();
    }
}
