package com.skyblockexp.ezlifesteal.util;

/**
 * Compact, language-neutral duration text such as {@code 1h 5m} or {@code 45s}.
 */
public final class DurationFormat {

    private DurationFormat() {
    }

    public static String format(long totalSeconds) {
        final long seconds = Math.max(0L, totalSeconds);
        final long hours = seconds / 3600;
        final long minutes = seconds % 3600 / 60;
        if (hours > 0) {
            return hours + "h " + minutes + "m";
        }
        if (minutes > 0) {
            return minutes + "m " + seconds % 60 + "s";
        }
        return seconds + "s";
    }
}
