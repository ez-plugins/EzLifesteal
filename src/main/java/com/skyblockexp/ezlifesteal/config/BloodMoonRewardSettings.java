package com.skyblockexp.ezlifesteal.config;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.bukkit.configuration.ConfigurationSection;

/**
 * The end-of-event leaderboard and its prizes.
 */
public record BloodMoonRewardSettings(boolean enabled, int leaderboardSize, int minKills,
        boolean uniqueVictimsOnly, Map<Integer, Place> places) {

    /** Prize for one leaderboard position. */
    public record Place(double hearts, List<String> commands) {
    }

    public static BloodMoonRewardSettings defaults() {
        return new BloodMoonRewardSettings(true, 3, 1, true,
                Map.of(1, new Place(2.0D, List.of()), 2, new Place(1.0D, List.of())));
    }

    static BloodMoonRewardSettings from(ConfigurationSection config) {
        final BloodMoonRewardSettings fallback = defaults();
        final ConfigurationSection section = config.getConfigurationSection("places");
        Map<Integer, Place> places = fallback.places();
        if (section != null) {
            places = new TreeMap<>();
            for (String key : section.getKeys(false)) {
                try {
                    places.put(Integer.parseInt(key), new Place(
                            ConfigValues.atLeast(section.getDouble(key + ".hearts"), 0.0D, 0.0D),
                            section.getStringList(key + ".commands")));
                }
                catch (NumberFormatException exception) {
                    java.util.logging.Logger.getLogger("EzLifesteal")
                            .warning("Ignoring Blood Moon reward place '" + key + "'; use a number.");
                }
            }
        }
        return new BloodMoonRewardSettings(
                config.getBoolean("enabled", true),
                Math.max(1, config.getInt("leaderboard-size", fallback.leaderboardSize())),
                Math.max(1, config.getInt("min-kills", fallback.minKills())),
                config.getBoolean("count-unique-victims-only", true),
                places);
    }
}
