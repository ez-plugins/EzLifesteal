package com.skyblockexp.ezlifesteal.config;

import java.util.List;
import org.bukkit.configuration.ConfigurationSection;

/**
 * The {@code ezcountdown} section of {@code blood-moon.yml}.
 *
 * @param enabled         show Blood Moon timers through EzCountdown when it is installed
 * @param replaceBossBar  hide the built-in boss bar while EzCountdown shows the running event
 * @param nextLeadMinutes how long before an automatic start the upcoming timer appears; zero means always
 * @param next            timer counting down to the next automatic start
 * @param active          timer counting down to the end of the running event
 */
public record BloodMoonCountdownSettings(boolean enabled, boolean replaceBossBar, int nextLeadMinutes,
        Display next, Display active) {

    /** How one EzCountdown timer looks. */
    public record Display(boolean show, List<String> displayTypes, String formatMessage, String bossBarColor,
            String bossBarStyle, int updateIntervalSeconds, String visibilityPermission) {

        static Display from(ConfigurationSection config, Display fallback) {
            return new Display(
                    config.getBoolean("show", fallback.show()),
                    config.contains("display-types")
                            ? config.getStringList("display-types") : fallback.displayTypes(),
                    config.getString("format-message", fallback.formatMessage()),
                    config.getString("boss-bar-color", fallback.bossBarColor()),
                    config.getString("boss-bar-style", fallback.bossBarStyle()),
                    Math.max(1, config.getInt("update-interval-seconds", fallback.updateIntervalSeconds())),
                    config.getString("visibility-permission", fallback.visibilityPermission()));
        }
    }

    public static BloodMoonCountdownSettings defaults() {
        return new BloodMoonCountdownSettings(false, true, 30,
                new Display(true, List.of("BOSS_BAR"), "&4Blood Moon &7rises in &f{formatted}", "PURPLE", "SOLID",
                        1, ""),
                new Display(true, List.of("BOSS_BAR"), "&4Blood Moon &7- hearts x%multiplier% - &f{formatted}",
                        "RED", "SEGMENTED_10", 1, ""));
    }

    static BloodMoonCountdownSettings from(ConfigurationSection config) {
        final BloodMoonCountdownSettings fallback = defaults();
        return new BloodMoonCountdownSettings(
                config.getBoolean("enabled", false),
                config.getBoolean("replace-boss-bar", true),
                Math.max(0, config.getInt("next-lead-minutes", fallback.nextLeadMinutes())),
                Display.from(ConfigValues.section(config, "next-event"), fallback.next()),
                Display.from(ConfigValues.section(config, "active-event"), fallback.active()));
    }
}
