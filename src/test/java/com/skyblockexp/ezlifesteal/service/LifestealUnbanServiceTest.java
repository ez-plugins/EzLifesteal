package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.util.ban.BanEntryView;
import com.skyblockexp.ezlifesteal.util.ban.PlatformBanAdapter;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LifestealUnbanServiceTest {

    @ParameterizedTest
    @CsvSource({
        "EzLifesteal, true, true",
        "Server, true, false",
        "Server, false, false"
    })
    void liftsOnlyBansThePluginIssued(String source, boolean entryHasId, boolean lifted) {
        final UUID playerId = UUID.randomUUID();
        final PluginAccessor plugin = mock(PluginAccessor.class);
        final PlatformBanAdapter adapter = mock(PlatformBanAdapter.class);
        when(plugin.getPluginName()).thenReturn("EzLifesteal");
        when(plugin.getBanAdapter()).thenReturn(adapter);
        when(adapter.getBanEntries()).thenReturn(Set.of(
                new BanEntryView(entryHasId ? playerId : null, "Griefer", "reason", source, null, null)));

        assertEquals(lifted, new LifestealUnbanService(plugin).liftServerBan(playerId, "Griefer"));

        verify(adapter, times(lifted ? 1 : 0)).removeBan(playerId, "Griefer");
    }
}
