package com.skyblockexp.ezlifesteal.runtime;

import com.skyblockexp.ezlifesteal.EzLifestealPlugin;
import com.skyblockexp.ezlifesteal.config.LifestealConfigAdapter;
import com.skyblockexp.ezlifesteal.config.SmurfConfigAdapter;
import com.skyblockexp.ezlifesteal.killstreak.KillStreakSettings;
import com.skyblockexp.ezlifesteal.listener.PlayerListener;
import com.skyblockexp.ezlifesteal.service.AdminSettingsFactory;
import com.skyblockexp.ezlifesteal.service.LifestealSettingsFactory;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OperationalSettingsTest {
    @Test
    void appliesOperationalSettingsAndReadsCurrentKillStreakState() {
        Registry registry = new Registry();
        DefaultPluginRuntimeServices runtime = spy(new DefaultPluginRuntimeServices(mock(EzLifestealPlugin.class), registry));
        LifestealConfigAdapter adapter = mock(LifestealConfigAdapter.class);
        SmurfConfigAdapter smurf = mock(SmurfConfigAdapter.class);
        doReturn(adapter).when(runtime).getLifestealConfigAdapter();
        doReturn(smurf).when(runtime).getSmurfConfigAdapter();
        when(adapter.getBoolean("combat-logout-protection.enabled", false)).thenReturn(true);
        when(adapter.getDouble("combat-logout-protection.tag-duration-seconds", 15.0)).thenReturn(12.5);
        LifestealSettingsFactory.LifestealSettings settings = mock(LifestealSettingsFactory.LifestealSettings.class);
        when(settings.zeroHeartCommands()).thenReturn(List.of("say %player%"));
        AdminSettingsFactory.AdminSettings admin = new AdminSettingsFactory.AdminSettings(null, false, false, true,
                List.of());
        PlayerListener listener = mock(PlayerListener.class);
        runtime.setPlayerListener(listener);

        runtime.applyOperationalSettings(settings, admin);

        verify(listener).updateSettings(null, null, true, 12500L);
        assertTrue(runtime.isCombatLogoutProtectionEnabled());
        assertEquals(12500L, runtime.getCombatLogoutTagDurationMillis());
        assertTrue(runtime.isRestrictSmurfAlertsToAdmins());
        KillStreakSettings streaks = new KillStreakSettings(true, true, Map.of());
        registry.getGameplayState().setKillStreakSettings(streaks);
        assertSame(streaks, runtime.getKillStreakSettings());
        registry.getGameplayState().setKillStreakSettings(KillStreakSettings.disabled());
        assertFalse(runtime.getKillStreakSettings().enabled());
    }
}
