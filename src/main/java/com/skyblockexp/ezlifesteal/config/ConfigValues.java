package com.skyblockexp.ezlifesteal.config;

import java.util.Locale;
import org.bukkit.configuration.ConfigurationSection;

/** Forgiving readers shared by the feature settings. */
final class ConfigValues {

    private ConfigValues() {
    }

    static ConfigurationSection section(ConfigurationSection parent, String path) {
        final ConfigurationSection child = parent == null ? null : parent.getConfigurationSection(path);
        return child != null ? child : new org.bukkit.configuration.MemoryConfiguration();
    }

    static <E extends Enum<E>> E enumValue(Class<E> type, String raw, E fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, raw.trim().toUpperCase(Locale.ROOT).replace('-', '_'));
        }
        catch (IllegalArgumentException exception) {
            return fallback;
        }
    }

    static double atLeast(double value, double minimum, double fallback) {
        return Double.isFinite(value) && value >= minimum ? value : fallback;
    }
}
