package com.skyblockexp.ezlifesteal.util;

import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads durations such as {@code 30m}, {@code 24h}, {@code 7d} or {@code 1d 12h}.
 */
public final class DurationParser {
    private static final Pattern PART = Pattern.compile("(\\d{1,6})\\s*([dhms])\\s*");

    private DurationParser() {
    }

    /** Returns the parsed duration, zero for blank or {@code 0}, or empty when the text is not a duration. */
    public static Optional<Duration> parse(String text) {
        final String value = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        if (value.isEmpty() || value.equals("0")) {
            return Optional.of(Duration.ZERO);
        }
        final Matcher matcher = PART.matcher(value);
        Duration total = Duration.ZERO;
        int end = 0;
        while (matcher.find() && matcher.start() == end) {
            final long amount = Long.parseLong(matcher.group(1));
            total = total.plus(switch (matcher.group(2)) {
                case "d" -> Duration.ofDays(amount);
                case "h" -> Duration.ofHours(amount);
                case "m" -> Duration.ofMinutes(amount);
                default -> Duration.ofSeconds(amount);
            });
            end = matcher.end();
        }
        return end == value.length() ? Optional.of(total) : Optional.empty();
    }
}
