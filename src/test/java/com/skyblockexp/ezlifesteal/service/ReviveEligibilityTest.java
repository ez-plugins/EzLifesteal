package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.util.ban.PlatformBanAdapter;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReviveEligibilityTest {

    private final UUID playerId = UUID.randomUUID();

    private final PluginAccessor plugin = mock(PluginAccessor.class);

    private final PlatformBanAdapter bans = mock(PlatformBanAdapter.class);

    private boolean eliminated(double hearts) {
        when(plugin.getBanAdapter()).thenReturn(bans);
        return new LifestealUnbanService(plugin).isEliminated(playerId, "player", hearts, 1.0D);
    }

    @Test
    void aPlayerWithHeartsAndNoBanIsNotEliminated() {
        assertFalse(eliminated(14.0D));
    }

    @Test
    void aPlayerAtTheMinimumIsEliminated() {
        assertTrue(eliminated(1.0D));
    }

    @Test
    void aBannedPlayerIsEliminated() {
        when(bans.isBanned(playerId, "player")).thenReturn(true);

        assertTrue(eliminated(14.0D));
    }
}
