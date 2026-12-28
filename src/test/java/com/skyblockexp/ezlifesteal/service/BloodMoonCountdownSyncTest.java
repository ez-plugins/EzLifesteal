package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.config.BloodMoonSettings;
import com.skyblockexp.ezlifesteal.integration.BloodMoonCountdownProvider;
import java.util.concurrent.atomic.AtomicLong;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BloodMoonCountdownSyncTest {

    private final AtomicLong now = new AtomicLong(1_000L);

    private final BloodMoonService bloodMoon = new BloodMoonService(now::get);

    private final BloodMoonCountdownProvider provider = mock(BloodMoonCountdownProvider.class);

    private final BloodMoonCountdownSync sync = new BloodMoonCountdownSync(bloodMoon, () -> provider, now::get);

    private void configure(String... lines) throws Exception {
        final YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(String.join("\n", lines));
        bloodMoon.updateSettings(BloodMoonSettings.from(yaml));
    }

    @Test
    void runningEventIsShownOnceAndRemovedWhenItStops() throws Exception {
        configure("ezcountdown:", "  enabled: true");
        when(provider.start(anyString(), anyLong(), anyString(), any())).thenReturn(true);
        bloodMoon.start(10);

        assertTrue(sync.sync());
        now.addAndGet(1_000L);
        assertTrue(sync.sync());
        verify(provider).start(eq("ezls-bloodmoon-active"), eq(600L),
                eq("&4Blood Moon &7- hearts x2 - &f{formatted}"), any());

        bloodMoon.stop();
        assertFalse(sync.sync());
        verify(provider).cancel("ezls-bloodmoon-active");
    }

    @Test
    void upcomingEventAppearsInsideTheLeadTime() throws Exception {
        configure("schedule:", "  enabled: true", "  interval-minutes: 60", "ezcountdown:", "  enabled: true",
                "  next-lead-minutes: 10");

        sync.sync();
        verify(provider, never()).start(anyString(), anyLong(), anyString(), any());

        now.addAndGet(50 * 60_000L);
        sync.sync();
        verify(provider).start(eq("ezls-bloodmoon-next"), eq(600L), anyString(), any());
    }

    @Test
    void disabledOrFailingTimersKeepTheBuiltInBar() throws Exception {
        bloodMoon.start(10);
        assertFalse(sync.sync());
        verify(provider, never()).start(anyString(), anyLong(), anyString(), any());

        configure("ezcountdown:", "  enabled: true");
        assertFalse(sync.sync());
    }
}
