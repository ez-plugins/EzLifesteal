package com.skyblockexp.ezlifesteal.config;

import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;

/**
 * When Blood Moons happen.
 *
 * @param enabled         whether events start automatically
 * @param intervalMinutes quiet time between events; ignored when {@code times} is set
 * @param durationMinutes length of an event
 * @param warningMinutes  minutes before an automatic start at which players are warned
 * @param times           fixed times of day to start at
 * @param days            days on which the fixed times apply
 * @param zone            time zone of the fixed times
 * @param minPlayers      players that must be online for an automatic start
 */
public record BloodMoonSchedule(boolean enabled, int intervalMinutes, int durationMinutes,
        List<Integer> warningMinutes, List<LocalTime> times, Set<DayOfWeek> days, ZoneId zone, int minPlayers) {

    public static BloodMoonSchedule defaults() {
        return new BloodMoonSchedule(false, 180, 15, List.of(5, 1), List.of(), EnumSet.allOf(DayOfWeek.class),
                ZoneId.systemDefault(), 2);
    }

    static BloodMoonSchedule from(ConfigurationSection config) {
        final BloodMoonSchedule fallback = defaults();
        return new BloodMoonSchedule(
                config.getBoolean("enabled", false),
                Math.max(1, config.getInt("interval-minutes", fallback.intervalMinutes())),
                Math.max(1, config.getInt("duration-minutes", fallback.durationMinutes())),
                config.contains("warning-minutes")
                        ? config.getIntegerList("warning-minutes").stream().filter(minute -> minute > 0).toList()
                        : fallback.warningMinutes(),
                parseTimes(config.getStringList("times")),
                parseDays(config.getStringList("days")),
                parseZone(config.getString("timezone", "")),
                Math.max(0, config.getInt("min-players", fallback.minPlayers())));
    }

    private static List<LocalTime> parseTimes(List<String> raw) {
        final List<LocalTime> times = new ArrayList<>();
        for (String value : raw) {
            try {
                times.add(LocalTime.parse(value.trim()));
            }
            catch (DateTimeException exception) {
                java.util.logging.Logger.getLogger("EzLifesteal")
                        .warning("Ignoring invalid Blood Moon time '" + value + "'; use HH:mm.");
            }
        }
        return times.stream().sorted().toList();
    }

    private static Set<DayOfWeek> parseDays(List<String> raw) {
        final Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (String value : raw) {
            final DayOfWeek day = ConfigValues.enumValue(DayOfWeek.class, value, null);
            if (day != null) {
                days.add(day);
            }
        }
        return days.isEmpty() ? EnumSet.allOf(DayOfWeek.class) : days;
    }

    private static ZoneId parseZone(String raw) {
        if (raw == null || raw.isBlank()) {
            return ZoneId.systemDefault();
        }
        try {
            return ZoneId.of(raw.trim());
        }
        catch (DateTimeException exception) {
            java.util.logging.Logger.getLogger("EzLifesteal")
                    .warning("Unknown Blood Moon timezone '" + raw + "'; using the server's.");
            return ZoneId.systemDefault();
        }
    }
}
