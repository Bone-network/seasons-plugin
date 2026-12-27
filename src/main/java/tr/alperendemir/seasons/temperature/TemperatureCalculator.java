package tr.alperendemir.seasons.temperature;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Lightable;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import tr.alperendemir.seasons.Seasons;
import tr.alperendemir.seasons.temperature.TemperatureModel.Conditions;
import tr.alperendemir.seasons.temperature.TemperatureModel.Precipitation;
import tr.alperendemir.seasons.temperature.TemperatureModel.Settings;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Reads the world around a player into {@link Conditions} and asks {@link TemperatureModel} for the
 * air temperature. Settings come from config.yml {@code temperature}; missing keys use the
 * defaults. Also tracks warm food (eating it warms you for a few seconds).
 */
public class TemperatureCalculator implements Listener {
    private static final Set<Material> WARM_FOOD = Set.of(Material.COOKED_BEEF, Material.COOKED_CHICKEN,
            Material.COOKED_COD, Material.COOKED_MUTTON, Material.COOKED_PORKCHOP, Material.COOKED_RABBIT,
            Material.COOKED_SALMON, Material.PUMPKIN_PIE, Material.BAKED_POTATO, Material.MUSHROOM_STEW,
            Material.RABBIT_STEW, Material.BEETROOT_SOUP, Material.SUSPICIOUS_STEW);
    private static final long WARM_FOOD_MILLIS = 10_000;

    private final Seasons plugin;
    private final Map<UUID, Long> ateAt = new HashMap<>();
    private TemperatureModel model;
    private Map<String, Double> seasonOffsets;
    private Map<String, Double> armorWarmth;
    private double netherTemperature = 38, endTemperature = 15;
    private double campfireWarmth = 15, soulCampfireWarmth = 10;
    private int campfireRadius = 4;

    public TemperatureCalculator(Seasons plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        ConfigurationSection t = plugin.getConfig().getConfigurationSection("temperature");
        Settings d = Settings.DEFAULT;
        if (t != null) {
            netherTemperature = t.getDouble("nether", 38);
            endTemperature = t.getDouble("end", 15);
            campfireWarmth = t.getDouble("campfire.warmth", 15);
            soulCampfireWarmth = t.getDouble("campfire.soul-warmth", 10);
            campfireRadius = Math.max(0, Math.min(8, t.getInt("campfire.radius", 4)));
        }
        if (t == null) {
            model = new TemperatureModel(d);
            seasonOffsets = Settings.DEFAULT_SEASONS;
            armorWarmth = Map.of("leather", 2.0, "chainmail", 1.25, "iron", 1.25, "golden", 1.25,
                    "diamond", 1.25, "netherite", 0.75);
            return;
        }
        model = new TemperatureModel(new Settings(
                curve(t.getList("biome-curve"), d.biomeCurve()),
                t.getDouble("day-night-swing", d.dayNightSwing()),
                t.getDouble("sun", d.sun()),
                t.getDouble("rain", d.rain()),
                t.getDouble("snow", d.snow()),
                t.getDouble("thunder", d.thunder()),
                t.getDouble("indoor-temperature", d.indoorTemperature()),
                Math.max(0, Math.min(1, t.getDouble("indoor-blend", d.indoorBlend()))),
                t.getDouble("water", d.water()),
                t.getDouble("sprinting", d.sprinting()),
                t.getDouble("warm-food", d.warmFood()),
                t.getInt("block-light-from", d.lightFrom()),
                t.getDouble("per-block-light", d.perLight()),
                t.getInt("height-from", d.heightFrom()),
                t.getDouble("per-block-up", d.perBlockUp()),
                t.getDouble("change-per-update", d.changePerUpdate())));
        seasonOffsets = numbers(t.getConfigurationSection("season"), Settings.DEFAULT_SEASONS);
        armorWarmth = numbers(t.getConfigurationSection("armor"), Map.of("leather", 2.0, "chainmail", 1.25,
                "iron", 1.25, "golden", 1.25, "diamond", 1.25, "netherite", 0.75));
    }

    public TemperatureModel model() {
        return model;
    }

    /** The air temperature around the player, in °C. */
    public double air(Player player) {
        Location loc = player.getLocation();
        World world = loc.getWorld();
        int x = loc.getBlockX(), y = loc.getBlockY(), z = loc.getBlockZ();
        Block block = loc.getBlock();
        double climate = world.getTemperature(x, y, z);
        String season = plugin.getSeasonManager().getCurrentSeason().name().toLowerCase(Locale.ROOT);

        Long ate = ateAt.get(player.getUniqueId());
        return model.air(new Conditions(
                climate,
                seasonOffsets.getOrDefault(season, 0.0),
                world.getTime(),
                block.getLightFromSky(),
                precipitation(world, x, y, z, climate),
                world.isThundering(),
                player.isInWater(),
                armor(player),
                player.isSprinting(),
                ate != null && System.currentTimeMillis() - ate < WARM_FOOD_MILLIS,
                block.getLightFromBlocks(),
                y,
                switch (world.getEnvironment()) {
                    case NETHER -> netherTemperature;
                    case THE_END -> endTemperature;
                    default -> Double.NaN;
                },
                campfires(loc)));
    }

    /**
     * Rain or snow only if it is storming, nothing is overhead and the biome gets any (deserts,
     * savannas and badlands have no humidity and never do). Cold biomes get snow.
     */
    /** Warmth from the warmest lit campfire within campfire.radius (they don't add up). */
    private double campfires(Location at) {
        if (campfireRadius <= 0) return 0;
        World world = at.getWorld();
        int cx = at.getBlockX(), cy = at.getBlockY(), cz = at.getBlockZ();
        double best = 0;
        for (int dx = -campfireRadius; dx <= campfireRadius; dx++) {
            for (int dy = -campfireRadius; dy <= campfireRadius; dy++) {
                for (int dz = -campfireRadius; dz <= campfireRadius; dz++) {
                    Block block = world.getBlockAt(cx + dx, cy + dy, cz + dz);
                    Material type = block.getType();
                    if (type != Material.CAMPFIRE && type != Material.SOUL_CAMPFIRE) continue;
                    if (block.getBlockData() instanceof Lightable lit && !lit.isLit()) continue;
                    double max = type == Material.CAMPFIRE ? campfireWarmth : soulCampfireWarmth;
                    best = Math.max(best, TemperatureModel.campfire(max, campfireRadius,
                            Math.sqrt(dx * dx + dy * dy + dz * dz)));
                }
            }
        }
        return best;
    }

    private static Precipitation precipitation(World world, int x, int y, int z, double climate) {
        if (!world.hasStorm()) return Precipitation.NONE;
        if (world.getHighestBlockYAt(x, z) > y) return Precipitation.NONE;
        if (world.getHumidity(x, y, z) <= 0) return Precipitation.NONE;
        return climate < 0.15 ? Precipitation.SNOW : Precipitation.RAIN;
    }

    private double armor(Player player) {
        double warmth = 0;
        for (ItemStack piece : player.getInventory().getArmorContents()) {
            if (piece == null) continue;
            String name = piece.getType().name().toLowerCase(Locale.ROOT);
            int cut = name.indexOf('_');
            if (cut > 0) warmth += armorWarmth.getOrDefault(name.substring(0, cut), 0.0);
        }
        return warmth;
    }

    private static List<double[]> curve(List<?> raw, List<double[]> fallback) {
        if (raw == null) return fallback;
        List<double[]> points = new ArrayList<>();
        for (Object entry : raw) {
            if (entry instanceof List<?> pair && pair.size() == 2
                    && pair.get(0) instanceof Number a && pair.get(1) instanceof Number b) {
                points.add(new double[]{a.doubleValue(), b.doubleValue()});
            }
        }
        points.sort((p, q) -> Double.compare(p[0], q[0]));
        return points.isEmpty() ? fallback : List.copyOf(points);
    }

    private static Map<String, Double> numbers(ConfigurationSection section, Map<String, Double> fallback) {
        if (section == null) return fallback;
        Map<String, Double> values = new HashMap<>(fallback);
        for (String key : section.getKeys(false)) values.put(key.toLowerCase(Locale.ROOT), section.getDouble(key));
        return Map.copyOf(values);
    }

    @EventHandler
    public void onEat(PlayerItemConsumeEvent event) {
        if (WARM_FOOD.contains(event.getItem().getType())) {
            ateAt.put(event.getPlayer().getUniqueId(), System.currentTimeMillis());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        ateAt.remove(event.getPlayer().getUniqueId());
    }
}
