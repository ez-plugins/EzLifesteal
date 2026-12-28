package com.skyblockexp.ezlifesteal.config;

import com.skyblockexp.ezlifesteal.util.DurationParser;
import java.time.Duration;
import java.util.logging.Logger;

/**
 * The {@code elimination} section of lifesteal-core.yml.
 *
 * @param duration           how long an elimination lasts; zero means until revived
 * @param heartsAfterExpiry  hearts given back when it runs out; zero or less means the starting hearts
 */
public record EliminationSettings(Duration duration, double heartsAfterExpiry) {

    public static EliminationSettings load(LifestealConfigAdapter adapter, Logger logger) {
        if (adapter == null) {
            return new EliminationSettings(Duration.ZERO, 0.0D);
        }
        final String text = adapter.getString("elimination.duration", "0");
        final Duration duration = DurationParser.parse(text).orElseGet(() -> {
            logger.warning("Invalid elimination.duration '" + text
                    + "' in lifesteal-core.yml; eliminations last until revived.");
            return Duration.ZERO;
        });
        return new EliminationSettings(duration, adapter.getDouble("elimination.hearts-after-expiry", 0.0D));
    }

    public boolean isTimed() {
        return !duration.isZero();
    }
}
