package tr.alperendemir.seasons.effects;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import tr.alperendemir.seasons.Seasons;
import tr.alperendemir.seasons.config.ConfigManager;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TemperatureEffects {

    private final ConfigManager configManager;
    /** Frost overlay strength (freeze ticks) per cold player, kept up between temperature updates. */
    private final Map<UUID, Integer> frost = new HashMap<>();

    public TemperatureEffects() {
        this.configManager = Seasons.getInstance().getConfigManager();
        // Vanilla thaws freeze ticks every tick, so top them up often or the overlay pulses.
        Bukkit.getScheduler().runTaskTimer(Seasons.getInstance(), this::keepFrost, 4L, 4L);
    }

    private void keepFrost() {
        frost.entrySet().removeIf(entry -> {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player == null) return true;
            if (player.getFreezeTicks() < entry.getValue()) player.setFreezeTicks(entry.getValue());
            return false;
        });
    }

    /**
     * Below chill.threshold (0°C): frost on the screen, stronger the colder it is (full just before
     * freezing damage starts; never the vanilla maximum, which would add vanilla freeze damage),
     * and Slowness I until the cold tier takes over.
     */
    private void applyChill(Player player, double temperature, double coldThreshold) {
        double chill = configManager.getChillThreshold();
        if (!configManager.isChillEnabled() || temperature > chill) {
            frost.remove(player.getUniqueId());
            return;
        }
        if (configManager.isFrostOverlayEnabled()) {
            double damageAt = coldThreshold + configManager.getFreezingDamageThresholdOffset();
            double fraction = chill > damageAt ? (chill - temperature) / (chill - damageAt) : 1;
            fraction = Math.max(0.15, Math.min(1, fraction));
            frost.put(player.getUniqueId(), (int) (fraction * (player.getMaxFreezeTicks() - 1)));
        }
        if (configManager.isChillSlownessEnabled() && temperature > coldThreshold) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 0));
        }
    }

    /** @param temperature the body temperature; @param airTemperature the air around the player */
    public void applyEffects(Player player, double temperature, double airTemperature) {
        double coldThreshold = configManager.getColdEffectThreshold();
        double heatThreshold = configManager.getHeatEffectThreshold();

        applyChill(player, temperature, coldThreshold);
        if (temperature <= coldThreshold) {
            applyColdEffects(player, temperature, coldThreshold);
        } else if (temperature >= heatThreshold) {
            applyHeatEffects(player, temperature, heatThreshold);
        }

        if (configManager.areVisualEffectsEnabled()) {
            applyVisualEffects(player, temperature, airTemperature);
        }
    }

    private void applyColdEffects(Player player, double temperature, double coldThreshold) {
        // Slowness effect
        if (configManager.isColdSlownessEnabled()) {
            int amplifier = calculateAmplifier(temperature, coldThreshold, configManager.getColdSlownessAmplifierPerDegree(), configManager.getColdSlownessMaxAmplifier());
            player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, amplifier));
        }

        // Hunger effect
        if (configManager.isColdHungerEnabled()) {
            int amplifier = calculateAmplifier(temperature, coldThreshold, configManager.getColdHungerAmplifierPerDegree(), configManager.getColdHungerMaxAmplifier());
            player.addPotionEffect(new PotionEffect(PotionEffectType.HUNGER, 100, amplifier));
        }

        // Freezing damage
        if (configManager.isFreezingDamageEnabled()) {
            double damageThreshold = coldThreshold + configManager.getFreezingDamageThresholdOffset();
            if (temperature < damageThreshold) {
                double damage = Math.min(configManager.getFreezingDamageMax(),
                        Math.abs(temperature - damageThreshold) * configManager.getFreezingDamagePerDegree());
                player.damage(damage);
            }
        }
    }

    private void applyHeatEffects(Player player, double temperature, double heatThreshold) {
        // Slowness effect
        if (configManager.isHeatSlownessEnabled()) {
            int amplifier = calculateAmplifier(temperature, heatThreshold, configManager.getHeatSlownessAmplifierPerDegree(), configManager.getHeatSlownessMaxAmplifier());
            player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, amplifier));
        }

        // Hunger effect
        if (configManager.isHeatHungerEnabled()) {
            int amplifier = calculateAmplifier(temperature, heatThreshold, configManager.getHeatHungerAmplifierPerDegree(), configManager.getHeatHungerMaxAmplifier());
            player.addPotionEffect(new PotionEffect(PotionEffectType.HUNGER, 100, amplifier));
        }

        // Burning effect
        // Burning, only well past the heat threshold (heat-threshold + threshold-offset)
        double burnThreshold = heatThreshold + configManager.getHeatBurningThresholdOffset();
        if (configManager.isHeatBurningEnabled() && temperature >= burnThreshold) {
            int ticks = calculateEffectDuration(temperature, burnThreshold, configManager.getHeatBurningTicksPerDegree(), configManager.getHeatBurningMaxTicks());
            player.setFireTicks(ticks);
        }
    }

    private int calculateAmplifier(double temperature, double threshold, double amplifierPerDegree, int maxAmplifier) {
        int amplifier = (int) Math.round(Math.abs(temperature - threshold) * amplifierPerDegree);
        return Math.min(amplifier, maxAmplifier);
    }

    private int calculateEffectDuration(double temperature, double threshold, double ticksPerDegree, int maxTicks) {
        int ticks = (int) Math.round(Math.abs(temperature - threshold) * ticksPerDegree);
        return Math.min(ticks, maxTicks);
    }

    private void applyVisualEffects(Player player, double temperature, double airTemperature) {

        if (temperature >= 40) {
            // TODO: Implement sweating visual effect (e.g., particle effects)
            //player.sendMessage("You are sweating!");
        }

        if (airTemperature < 5) { // Message if below 5 degrees
            //player.sendMessage("Your breath is visible in the cold air!");

            if (airTemperature < 0) { // Particle effect only if below 0 degrees
                spawnSnowflakeParticles(player);
            }
        }
    }

    private void spawnSnowflakeParticles(Player player) {
        Location loc = player.getEyeLocation();
        int particles = 100; // Number of particles
        double radius = 0.5; // Radius around the player's head

        for (int i = 0; i < particles; i++) {
            double angle = 2 * Math.PI * i / particles;
            double xOffset = radius * Math.cos(angle);
            double zOffset = radius * Math.sin(angle);

            Vector offset = new Vector(xOffset, 0, zOffset); // Add randomness to the vertical direction
            Location particleLoc = loc.clone().add(offset);

            player.spawnParticle(Particle.SNOWFLAKE, particleLoc, 1, 0, 0, 0, 0);
        }
    }
}