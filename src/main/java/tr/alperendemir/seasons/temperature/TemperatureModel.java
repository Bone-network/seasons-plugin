package tr.alperendemir.seasons.temperature;

import java.util.List;
import java.util.Map;

/**
 * The temperature rules, as plain math with no Bukkit in it so they can be unit tested.
 * <p>
 * {@link #air} is the temperature around a player: the biome's climate (Minecraft's own biome
 * temperature, mapped to °C by {@link Settings#biomeCurve}), plus the season, a smooth day/night
 * curve, sunshine when standing in direct sun with no rain, and rain, snow or a thunderstorm only
 * when it actually falls on the player. Out of the open sky (indoors, caves) the result is pulled
 * toward {@link Settings#indoorTemperature}. Water, armor, sprinting, warm food, nearby light and
 * height come on top, and a lit campfire nearby warms you. In the Nether and the End there are no
 * seasons, weather or days: the air starts from that dimension's fixed temperature. {@link #approach} then moves the body temperature toward that value a little
 * each update, so it never jumps.
 */
public final class TemperatureModel {

    /** What falls from the sky at the player's spot. */
    public enum Precipitation { NONE, RAIN, SNOW }

    /**
     * Everything the rules need to know about one player at one moment.
     *
     * @param biomeClimate   Minecraft's biome temperature at the player (plains 0.8, desert 2.0, snowy 0.0)
     * @param seasonOffset   °C for the current season
     * @param dayTime        world time, 0-24000 (6000 = noon, 18000 = midnight)
     * @param skyLight       sky light at the player, 0-15 (15 = open sky, 14 = under leaves, 0 = cave)
     * @param precipitation  what is falling on the player (NONE when sheltered)
     * @param thundering     a thunderstorm is going on
     * @param inWater        the player is in water
     * @param armorWarmth    °C from armor
     * @param sprinting      the player is sprinting
     * @param recentlyAte    the player ate warm food a moment ago
     * @param blockLight     light from blocks (torches, fire, lava), 0-15
     * @param y              block height
     * @param fixedBase      the dimension's fixed temperature (Nether, End), or NaN in the overworld
     * @param campfireWarmth °C from lit campfires nearby
     */
    public record Conditions(double biomeClimate, double seasonOffset, long dayTime, int skyLight,
                             Precipitation precipitation, boolean thundering, boolean inWater,
                             double armorWarmth, boolean sprinting, boolean recentlyAte,
                             int blockLight, int y, double fixedBase, double campfireWarmth) {
    }

    /** All the numbers, from config.yml {@code temperature}. */
    public record Settings(
            List<double[]> biomeCurve,
            double dayNightSwing,
            double sun,
            double rain,
            double snow,
            double thunder,
            double indoorTemperature,
            double indoorBlend,
            double water,
            double sprinting,
            double warmFood,
            int lightFrom,
            double perLight,
            int heightFrom,
            double perBlockUp,
            double changePerUpdate
    ) {
        public static final Settings DEFAULT = new Settings(
                List.of(new double[]{-0.7, -15}, new double[]{0.0, -5}, new double[]{0.25, 5},
                        new double[]{0.8, 18}, new double[]{2.0, 35}),
                4, 2, -6, -4, -2, 16, 0.6, -8, 2, 2, 10, 0.5, 100, 0.1, 1.0);

        public static final Map<String, Double> DEFAULT_SEASONS =
                Map.of("spring", 0.0, "summer", 8.0, "autumn", -3.0, "winter", -12.0);
    }

    private final Settings settings;

    public TemperatureModel(Settings settings) {
        this.settings = settings;
    }

    public Settings settings() {
        return settings;
    }

    /** The air temperature around the player, in °C. */
    public double air(Conditions c) {
        if (!Double.isNaN(c.fixedBase())) {
            return personal(c.fixedBase(), c, false);
        }
        double outdoor = biome(c.biomeClimate()) + c.seasonOffset() + dayCurve(c.dayTime());
        boolean day = c.dayTime() % 24000 < 12500;
        if (c.skyLight() >= 15 && day && c.precipitation() == Precipitation.NONE) {
            outdoor += settings.sun();
        }
        switch (c.precipitation()) {
            case RAIN -> outdoor += settings.rain() + (c.thundering() ? settings.thunder() : 0);
            case SNOW -> outdoor += settings.snow() + (c.thundering() ? settings.thunder() : 0);
            case NONE -> { }
        }
        // Out of the open sky the weather and sun matter less: pull toward the indoor temperature.
        double shelter = settings.indoorBlend() * (1 - Math.max(0, Math.min(15, c.skyLight())) / 15.0);
        return personal(outdoor + (settings.indoorTemperature() - outdoor) * shelter, c, true);
    }

    /** What the player does and has around them: water, armor, food, light, campfires, height. */
    private double personal(double t, Conditions c, boolean height) {
        if (c.inWater()) t += settings.water();
        t += c.armorWarmth();
        if (c.sprinting()) t += settings.sprinting();
        if (c.recentlyAte()) t += settings.warmFood();
        if (c.blockLight() > settings.lightFrom()) t += (c.blockLight() - settings.lightFrom()) * settings.perLight();
        t += c.campfireWarmth();
        if (height && c.y() > settings.heightFrom()) t -= (c.y() - settings.heightFrom()) * settings.perBlockUp();
        return t;
    }

    /** Biome climate to °C: straight lines between the curve's points, flat past either end. */
    public double biome(double climate) {
        List<double[]> curve = settings.biomeCurve();
        if (curve.isEmpty()) return 20;
        if (climate <= curve.getFirst()[0]) return curve.getFirst()[1];
        for (int i = 1; i < curve.size(); i++) {
            double[] a = curve.get(i - 1);
            double[] b = curve.get(i);
            if (climate <= b[0]) {
                return a[1] + (b[1] - a[1]) * (climate - a[0]) / (b[0] - a[0]);
            }
        }
        return curve.getLast()[1];
    }

    /** +swing at noon, -swing at midnight, 0 at sunrise and sunset, smooth in between. */
    public double dayCurve(long dayTime) {
        double phase = ((dayTime % 24000) - 6000) / 24000.0 * 2 * Math.PI;
        return settings.dayNightSwing() * Math.cos(phase);
    }

    /**
     * Warmth from one campfire {@code distance} blocks away: {@code max} right next to it, fading
     * in a straight line to 0 at {@code radius + 1}.
     */
    public static double campfire(double max, double radius, double distance) {
        if (distance > radius) return 0;
        return max * (1 - distance / (radius + 1));
    }

    /** Moves the body temperature toward the air temperature by at most changePerUpdate. */
    public double approach(double body, double air) {
        if (Double.isNaN(body)) return air;
        double step = Math.max(0.01, settings.changePerUpdate());
        double diff = air - body;
        return Math.abs(diff) <= step ? air : body + Math.signum(diff) * step;
    }
}
