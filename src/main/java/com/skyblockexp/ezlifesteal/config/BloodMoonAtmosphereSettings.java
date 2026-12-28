package com.skyblockexp.ezlifesteal.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;

/**
 * How the world changes during a Blood Moon.
 */
public record BloodMoonAtmosphereSettings(boolean forceNight, int nightTime, boolean storm, String particle,
        int particleCount, double particleRadius, SoundCue ambientSound, int ambientIntervalSeconds,
        List<Effect> effects, double mobDamageMultiplier) {

    /** A potion effect kept on players; {@code level} starts at one. */
    public record Effect(String type, int level) {
    }

    public static BloodMoonAtmosphereSettings defaults() {
        return new BloodMoonAtmosphereSettings(true, 18000, false, "CRIMSON_SPORE", 40, 6.0D,
                new SoundCue("entity.warden.heartbeat", 0.8F, 1.0F), 4, List.of(), 1.5D);
    }

    static BloodMoonAtmosphereSettings from(ConfigurationSection config) {
        final BloodMoonAtmosphereSettings fallback = defaults();
        return new BloodMoonAtmosphereSettings(
                config.getBoolean("force-night.enabled", true),
                Math.floorMod(config.getInt("force-night.time", fallback.nightTime()), 24000),
                config.getBoolean("storm", false),
                config.getString("particles.type", fallback.particle()),
                Math.max(0, Math.min(500, config.getInt("particles.count", fallback.particleCount()))),
                ConfigValues.atLeast(config.getDouble("particles.radius", 6.0D), 0.0D, fallback.particleRadius()),
                SoundCue.from(ConfigValues.section(config, "ambient-sound"), fallback.ambientSound()),
                Math.max(1, config.getInt("ambient-sound.interval-seconds", fallback.ambientIntervalSeconds())),
                parseEffects(config.getMapList("potion-effects")),
                ConfigValues.atLeast(config.getDouble("mob-damage-multiplier", 1.5D), 0.0D, 1.0D));
    }

    private static List<Effect> parseEffects(List<Map<?, ?>> raw) {
        final List<Effect> effects = new ArrayList<>();
        for (Map<?, ?> entry : raw) {
            if (entry.get("type") instanceof String type) {
                final int level = entry.get("level") instanceof Number number ? number.intValue() : 1;
                effects.add(new Effect(type, Math.max(1, level)));
            }
        }
        return List.copyOf(effects);
    }
}
