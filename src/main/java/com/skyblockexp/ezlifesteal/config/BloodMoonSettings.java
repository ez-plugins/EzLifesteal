package com.skyblockexp.ezlifesteal.config;

import java.util.List;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Contents of {@code blood-moon.yml}.
 *
 * @param gainMultiplier       factor for hearts won in PvP
 * @param lossMultiplier       factor for hearts lost in PvP
 * @param affectsCombatLogout  apply the loss factor to combat logouts
 * @param worlds               worlds the event affects; empty means all
 * @param startCommands        console commands run when an event starts
 * @param endCommands          console commands run when an event ends
 * @param countdown            optional EzCountdown timers
 */
public record BloodMoonSettings(BloodMoonSchedule schedule, double gainMultiplier, double lossMultiplier,
        boolean affectsCombatLogout, List<String> worlds, BloodMoonPresentation presentation,
        BloodMoonAtmosphereSettings atmosphere, BloodMoonRewardSettings rewards, List<String> startCommands,
        List<String> endCommands, BloodMoonCountdownSettings countdown) {

    public static BloodMoonSettings defaults() {
        return new BloodMoonSettings(BloodMoonSchedule.defaults(), 2.0D, 2.0D, true, List.of(),
                BloodMoonPresentation.defaults(), BloodMoonAtmosphereSettings.defaults(),
                BloodMoonRewardSettings.defaults(), List.of(), List.of(),
                BloodMoonCountdownSettings.defaults());
    }

    /** Reads the file, falling back to the unscheduled defaults when it is absent. */
    public static BloodMoonSettings from(ConfigurationSection config) {
        if (config == null) {
            return defaults();
        }
        return new BloodMoonSettings(
                BloodMoonSchedule.from(ConfigValues.section(config, "schedule")),
                ConfigValues.atLeast(config.getDouble("hearts.gain-multiplier", 2.0D), 0.0D, 2.0D),
                ConfigValues.atLeast(config.getDouble("hearts.loss-multiplier", 2.0D), 0.0D, 2.0D),
                config.getBoolean("hearts.affect-combat-logout", true),
                config.getStringList("worlds"),
                BloodMoonPresentation.from(ConfigValues.section(config, "presentation")),
                BloodMoonAtmosphereSettings.from(ConfigValues.section(config, "atmosphere")),
                BloodMoonRewardSettings.from(ConfigValues.section(config, "rewards")),
                config.getStringList("commands.on-start"),
                config.getStringList("commands.on-end"),
                BloodMoonCountdownSettings.from(ConfigValues.section(config, "ezcountdown")));
    }

    public boolean appliesTo(String worldName) {
        return worlds.isEmpty() || worlds.stream().anyMatch(world -> world.equalsIgnoreCase(worldName));
    }
}
