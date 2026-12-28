package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.model.LifestealProfile;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.storage.BanRecord;
import com.skyblockexp.ezlifesteal.storage.repository.BanRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TimedEliminationServiceTest {
    private final UUID id = UUID.randomUUID();

    private final BanRepository bans = mock(BanRepository.class);

    private final LifestealManager manager = mock(LifestealManager.class);

    @Test
    void restoresStartingHeartsOnceTheTimeIsUp() throws Exception {
        final LifestealProfile profile = new LifestealProfile(id, 1.0D);

        service(Instant.now().minusSeconds(1)).restoreIfExpired(profile, manager);

        assertEquals(10.0D, profile.getHearts());
        verify(bans).removeBan(id);
    }

    @Test
    void leavesARunningEliminationAlone() throws Exception {
        final LifestealProfile profile = new LifestealProfile(id, 1.0D);

        service(Instant.now().plusSeconds(3600)).restoreIfExpired(profile, manager);

        assertEquals(1.0D, profile.getHearts());
        verify(bans, never()).removeBan(id);
    }

    private TimedEliminationService service(Instant expiry) throws Exception {
        final PluginAccessor plugin = mock(PluginAccessor.class);
        when(plugin.getBanRepository()).thenReturn(bans);
        when(plugin.getPluginName()).thenReturn("EzLifesteal");
        when(plugin.getLogger()).thenReturn(Logger.getAnonymousLogger());
        when(manager.getMinHearts()).thenReturn(1.0D);
        when(manager.getDefaultHearts()).thenReturn(10.0D);
        when(manager.saveProfileAsync(org.mockito.ArgumentMatchers.any()))
                .thenReturn(CompletableFuture.completedFuture(null));
        when(bans.loadBan(id)).thenReturn(Optional.of(
                new BanRecord(id, "Steve", "out", "EzLifesteal", Instant.EPOCH, expiry, true)));
        return new TimedEliminationService(plugin);
    }
}
