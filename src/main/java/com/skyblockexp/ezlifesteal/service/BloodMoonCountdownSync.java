package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.config.BloodMoonCountdownSettings;
import com.skyblockexp.ezlifesteal.integration.BloodMoonCountdownProvider;
import com.skyblockexp.ezlifesteal.util.NumberFormatUtil;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * Keeps the external timer in step with the Blood Moon. The Blood Moon schedule stays in charge: a timer is only
 * a display, so it is recreated whenever the state, end time or settings change.
 */
public class BloodMoonCountdownSync {

    static final String NEXT_NAME = "ezls-bloodmoon-next";

    static final String ACTIVE_NAME = "ezls-bloodmoon-active";

    /** Tick jitter smaller than this does not count as a new end time. */
    private static final long TOLERANCE_MILLIS = 5_000L;

    private record Shown(String name, long endsAt, BloodMoonCountdownSettings settings, boolean running) {
    }

    private final BloodMoonService bloodMoon;

    private final Supplier<BloodMoonCountdownProvider> providers;

    private final LongSupplier clock;

    private BloodMoonCountdownProvider provider;

    private Shown shown;

    /**
     * @param providers yields the countdown provider, or {@code null} while EzCountdown is not available
     */
    public BloodMoonCountdownSync(BloodMoonService bloodMoon, Supplier<BloodMoonCountdownProvider> providers,
            LongSupplier clock) {
        this.bloodMoon = bloodMoon;
        this.providers = providers;
        this.clock = clock;
    }

    /**
     * Creates, replaces or removes the timer. Call from the global tick thread.
     *
     * @return whether the built-in boss bar should stay hidden
     */
    public synchronized boolean sync() {
        final BloodMoonCountdownSettings settings = bloodMoon.getSettings().countdown();
        final boolean active = bloodMoon.isActive();
        final long seconds = active ? bloodMoon.remainingSeconds() : bloodMoon.secondsUntilNext();
        final BloodMoonCountdownSettings.Display display = active ? settings.active() : settings.next();
        final boolean wanted = settings.enabled() && display.show() && seconds > 0
                && (active || settings.nextLeadMinutes() == 0 || seconds <= settings.nextLeadMinutes() * 60L);
        if (!wanted) {
            clear();
            return false;
        }
        final String name = active ? ACTIVE_NAME : NEXT_NAME;
        final long endsAt = clock.getAsLong() + seconds * 1000L;
        if (shown == null || !shown.name().equals(name) || !shown.settings().equals(settings)
                || Math.abs(shown.endsAt() - endsAt) > TOLERANCE_MILLIS) {
            clear();
            shown = new Shown(name, endsAt, settings, start(name, seconds, display));
        }
        return active && settings.replaceBossBar() && shown.running();
    }

    /** Removes the current timer, if any. */
    public synchronized void clear() {
        if (shown != null && shown.running() && provider != null) {
            provider.cancel(shown.name());
        }
        shown = null;
    }

    private boolean start(String name, long seconds, BloodMoonCountdownSettings.Display display) {
        provider = providers.get();
        if (provider == null) {
            return false;
        }
        final String message = display.formatMessage().replace("%multiplier%",
                NumberFormatUtil.formatDouble(bloodMoon.getSettings().gainMultiplier()));
        return provider.start(name, seconds, message, display);
    }
}
