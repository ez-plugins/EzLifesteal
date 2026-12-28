package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.config.BloodMoonSchedule;
import com.skyblockexp.ezlifesteal.config.BloodMoonSettings;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.function.LongSupplier;

/**
 * Keeps the Blood Moon schedule and multipliers. It has no Bukkit dependency; callers poll {@link #tick(int)}
 * and act on the returned transition.
 */
public class BloodMoonService {

    /** What changed since the previous tick. */
    public enum Transition {
        NONE, WARNING, STARTED, ENDED
    }

    private static final long MILLIS_PER_MINUTE = 60_000L;

    private static final int DAYS_TO_SEARCH = 8;

    private final LongSupplier clock;

    private final Set<Integer> sentWarnings = new HashSet<>();

    private BloodMoonSettings settings = BloodMoonSettings.defaults();

    private long endsAt;

    private long eventLength;

    private long nextStartAt;

    public BloodMoonService(LongSupplier clock) {
        this.clock = clock;
    }

    /** Applies new settings. A running event continues; the plan is redone only if the schedule changed. */
    public synchronized void updateSettings(BloodMoonSettings newSettings) {
        final boolean reschedule = !newSettings.schedule().equals(settings.schedule());
        settings = newSettings;
        if (reschedule && endsAt == 0L) {
            scheduleAfter(clock.getAsLong());
        }
    }

    public synchronized BloodMoonSettings getSettings() {
        return settings;
    }

    /** Starts an event now. Returns {@code false} when one is already running. */
    public synchronized boolean start(int durationMinutes) {
        if (endsAt != 0L) {
            return false;
        }
        begin(durationMinutes);
        return true;
    }

    /** Ends the running event. Returns {@code false} when none is running. */
    public synchronized boolean stop() {
        if (endsAt == 0L) {
            return false;
        }
        endsAt = 0L;
        scheduleAfter(clock.getAsLong());
        return true;
    }

    public synchronized Transition tick(int onlinePlayers) {
        final long now = clock.getAsLong();
        if (endsAt != 0L) {
            if (now < endsAt) {
                return Transition.NONE;
            }
            endsAt = 0L;
            scheduleAfter(now);
            return Transition.ENDED;
        }
        if (nextStartAt == 0L) {
            return Transition.NONE;
        }
        if (now >= nextStartAt) {
            if (onlinePlayers < settings.schedule().minPlayers()) {
                scheduleAfter(now);
                return Transition.NONE;
            }
            begin(settings.schedule().durationMinutes());
            return Transition.STARTED;
        }
        return dueWarning(nextStartAt - now) ? Transition.WARNING : Transition.NONE;
    }

    public synchronized boolean isActive() {
        return endsAt != 0L && clock.getAsLong() < endsAt;
    }

    public synchronized boolean isActiveIn(String worldName) {
        return isActive() && settings.appliesTo(worldName);
    }

    /** Factor for hearts won in this world; one outside an event. */
    public synchronized double gainMultiplier(String worldName) {
        return isActiveIn(worldName) ? settings.gainMultiplier() : 1.0D;
    }

    /** Factor for hearts lost in this world; one outside an event. */
    public synchronized double lossMultiplier(String worldName) {
        return isActiveIn(worldName) ? settings.lossMultiplier() : 1.0D;
    }

    public synchronized long remainingSeconds() {
        return isActive() ? toSeconds(endsAt - clock.getAsLong()) : 0L;
    }

    /** Fraction of the running event still to come, between zero and one. */
    public synchronized double remainingFraction() {
        return isActive() ? Math.min(1.0D, (endsAt - clock.getAsLong()) / (double) eventLength) : 0.0D;
    }

    /** Seconds until the next automatic start, or {@code -1} when none is planned. */
    public synchronized long secondsUntilNext() {
        return nextStartAt == 0L || isActive() ? -1L : toSeconds(Math.max(0L, nextStartAt - clock.getAsLong()));
    }

    /** Marks every threshold already reached, so a late schedule warns once rather than several times. */
    private boolean dueWarning(long millisUntilStart) {
        boolean due = false;
        for (int minutes : settings.schedule().warningMinutes()) {
            if (millisUntilStart <= minutes * MILLIS_PER_MINUTE && sentWarnings.add(minutes)) {
                due = true;
            }
        }
        return due;
    }

    private void begin(int durationMinutes) {
        eventLength = Math.max(1, durationMinutes) * MILLIS_PER_MINUTE;
        endsAt = clock.getAsLong() + eventLength;
        nextStartAt = 0L;
    }

    private void scheduleAfter(long from) {
        sentWarnings.clear();
        final BloodMoonSchedule schedule = settings.schedule();
        if (!schedule.enabled()) {
            nextStartAt = 0L;
            return;
        }
        nextStartAt = schedule.times().isEmpty()
                ? from + schedule.intervalMinutes() * MILLIS_PER_MINUTE
                : nextFixedTime(schedule, from);
    }

    private static long nextFixedTime(BloodMoonSchedule schedule, long from) {
        final LocalDate today = Instant.ofEpochMilli(from).atZone(schedule.zone()).toLocalDate();
        for (int offset = 0; offset < DAYS_TO_SEARCH; offset++) {
            final LocalDate date = today.plusDays(offset);
            if (!schedule.days().contains(date.getDayOfWeek())) {
                continue;
            }
            for (LocalTime time : schedule.times()) {
                final long candidate = ZonedDateTime.of(date, time, schedule.zone()).toInstant().toEpochMilli();
                if (candidate > from) {
                    return candidate;
                }
            }
        }
        return 0L;
    }

    private static long toSeconds(long millis) {
        return (millis + 999L) / 1000L;
    }
}
