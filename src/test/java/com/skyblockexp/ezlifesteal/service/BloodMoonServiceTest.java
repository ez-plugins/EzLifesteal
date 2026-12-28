package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.config.BloodMoonSettings;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BloodMoonServiceTest {

    private static final long MINUTE = 60_000L;

    private final AtomicLong now = new AtomicLong(1_000L);

    private final BloodMoonService service = new BloodMoonService(now::get);

    private static BloodMoonSettings settings(String... lines) throws Exception {
        final YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(String.join("\n", lines));
        return BloodMoonSettings.from(yaml);
    }

    @Test
    void intervalScheduleWarnsStartsEndsAndRepeats() throws Exception {
        service.updateSettings(settings("schedule:", "  enabled: true", "  interval-minutes: 60",
                "  duration-minutes: 10", "  warning-minutes: [5, 1]", "  min-players: 0",
                "hearts:", "  gain-multiplier: 3.0", "  loss-multiplier: 1.5"));
        assertEquals(BloodMoonService.Transition.NONE, service.tick(0));

        now.addAndGet(55 * MINUTE);
        assertEquals(BloodMoonService.Transition.WARNING, service.tick(0));
        assertEquals(BloodMoonService.Transition.NONE, service.tick(0));
        now.addAndGet(4 * MINUTE);
        assertEquals(BloodMoonService.Transition.WARNING, service.tick(0));

        now.addAndGet(MINUTE);
        assertEquals(BloodMoonService.Transition.STARTED, service.tick(0));
        assertEquals(3.0, service.gainMultiplier("world"));
        assertEquals(1.5, service.lossMultiplier("world"));

        now.addAndGet(10 * MINUTE);
        assertEquals(1.0, service.gainMultiplier("world"));
        assertEquals(BloodMoonService.Transition.ENDED, service.tick(0));
        assertEquals(3600L, service.secondsUntilNext());
    }

    @Test
    void fixedTimesRespectDaysAndTimezone() throws Exception {
        now.set(Instant.parse("2026-12-28T12:00:00Z").toEpochMilli()); // a Monday
        service.updateSettings(settings("schedule:", "  enabled: true", "  times: ['20:00']",
                "  days: [TUESDAY]", "  timezone: UTC"));

        assertEquals(32 * 3600L, service.secondsUntilNext());
    }

    @Test
    void tooFewPlayersSkipsTheStart() throws Exception {
        service.updateSettings(settings("schedule:", "  enabled: true", "  interval-minutes: 10",
                "  min-players: 3"));
        now.addAndGet(10 * MINUTE);

        assertEquals(BloodMoonService.Transition.NONE, service.tick(2));
        assertFalse(service.isActive());
        assertEquals(600L, service.secondsUntilNext());
    }

    @Test
    void manualEventOnlyAffectsConfiguredWorldsAndSurvivesReload() throws Exception {
        service.updateSettings(settings("worlds: [arena]"));
        assertTrue(service.start(2));
        assertFalse(service.start(2));
        assertEquals(2.0, service.gainMultiplier("ARENA"));
        assertEquals(1.0, service.gainMultiplier("spawn"));

        service.updateSettings(settings("schedule:", "  enabled: true"));
        assertTrue(service.isActive());
        assertTrue(service.stop());
        assertFalse(service.stop());
    }
}
