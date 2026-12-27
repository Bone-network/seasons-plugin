package tr.alperendemir.seasons.temperature;

import org.junit.jupiter.api.Test;
import tr.alperendemir.seasons.temperature.TemperatureModel.Conditions;
import tr.alperendemir.seasons.temperature.TemperatureModel.Precipitation;
import tr.alperendemir.seasons.temperature.TemperatureModel.Settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TemperatureModelTest {
    private static final TemperatureModel M = new TemperatureModel(Settings.DEFAULT);
    private static final double SUMMER = 8, WINTER = -12;
    private static final long NOON = 6000, MIDNIGHT = 18000;
    private static final double PLAINS = 0.8, DESERT = 2.0, SNOWY = 0.0;

    private static double air(double climate, double season, long time, int sky, Precipitation p, boolean water) {
        return M.air(new Conditions(climate, season, time, sky, p, false, water, 0, false, false, 0, 64));
    }

    @Test
    void biomeCurve() {
        assertEquals(18, M.biome(PLAINS), 1e-9);
        assertEquals(35, M.biome(DESERT), 1e-9);
        assertEquals(5, M.biome(0.25), 1e-9);
        assertEquals(-5, M.biome(SNOWY), 1e-9);
        assertEquals(-15, M.biome(-2), 1e-9, "flat past the coldest point");
        assertEquals(35, M.biome(3), 1e-9, "flat past the hottest point");
    }

    @Test
    void summerPlains() {
        double sunny = air(PLAINS, SUMMER, NOON, 15, Precipitation.NONE, false);
        double rain = air(PLAINS, SUMMER, NOON, 15, Precipitation.RAIN, false);
        double indoors = air(PLAINS, SUMMER, NOON, 0, Precipitation.NONE, false);
        assertEquals(32, sunny, 1e-9);           // 18 + 8 + 4 + 2 sun
        assertEquals(24, rain, 1e-9);            // 18 + 8 + 4 - 6 rain, no sun
        assertTrue(indoors < 24 && indoors > 18, "indoors " + indoors);
        assertTrue(air(PLAINS, SUMMER, NOON, 15, Precipitation.NONE, true) <= sunny - 8, "water cools");
    }

    @Test
    void desertSummerNoonIsHotButBelowBurning() {
        double t = air(DESERT, SUMMER, NOON, 15, Precipitation.NONE, false); // 35 + 8 + 4 + 2
        assertEquals(49, t, 1e-9);
        assertTrue(t > 40 && t < 50, "slowness from 40, burning from 50");
    }

    @Test
    void winterNightInSnowFreezes() {
        double t = air(SNOWY, WINTER, MIDNIGHT, 15, Precipitation.SNOW, false); // -5 - 12 - 4 - 4
        assertEquals(-25, t, 1e-9);
        assertTrue(t < -20, "freezing damage from -20");
    }

    @Test
    void dayCurveIsSmooth() {
        assertEquals(4, M.dayCurve(NOON), 1e-9);
        assertEquals(-4, M.dayCurve(MIDNIGHT), 1e-9);
        assertEquals(0, M.dayCurve(12000), 1e-9);
        assertTrue(Math.abs(M.dayCurve(12000) - M.dayCurve(12100)) < 0.2, "no jump at dusk");
    }

    @Test
    void bodyMovesGradually() {
        assertEquals(43, M.approach(44, 24), 1e-9);
        assertEquals(24, M.approach(24.5, 24), 1e-9);
        assertEquals(30, M.approach(Double.NaN, 30), 1e-9, "a new player starts at the air temperature");
    }
}
