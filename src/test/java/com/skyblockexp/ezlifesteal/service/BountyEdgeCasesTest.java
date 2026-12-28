package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.config.MessageService;
import com.skyblockexp.ezlifesteal.config.BountySettings;
import com.skyblockexp.ezlifesteal.config.SoundCue;
import com.skyblockexp.ezlifesteal.model.LifestealProfile;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.storage.StorageException;
import com.skyblockexp.ezlifesteal.storage.repository.BountyRepository;
import com.skyblockexp.ezlifesteal.test.BukkitStubs;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BountyEdgeCasesTest {

    private final BountyRepository repository = mock(BountyRepository.class);

    private static BountySettings settings(boolean announce) {
        return new BountySettings(true, 1.0, 8.0, 1.0, 0, 10, true, announce, announce, true,
                SoundCue.NONE, SoundCue.NONE);
    }

    @Test
    void savesEvenWhenTheExecutorIsGoneOrRefuses() throws StorageException {
        final Executor refusing = task -> {
            throw new RejectedExecutionException();
        };
        for (Executor executor : new Executor[] {null, refusing}) {
            final BountyService service = new BountyService(repository, () -> executor, Logger.getAnonymousLogger());
            service.updateSettings(settings(true));
            service.load();
            service.load();
            service.place(new LifestealProfile(UUID.randomUUID(), 10), UUID.randomUUID(), "Alex", 2, 1);
        }
        verify(repository, times(2)).saveAll(anyList());
    }

    @Test
    void failedSavesAreSurvivedAndNothingIsPaidAtTheCap() throws StorageException {
        final BountyService service = new BountyService(repository, () -> Runnable::run, Logger.getAnonymousLogger());
        service.updateSettings(settings(true));
        service.load();
        final UUID target = UUID.randomUUID();
        doThrow(mock(StorageException.class)).when(repository).saveAll(anyList());
        service.place(new LifestealProfile(UUID.randomUUID(), 10), target, "Alex", 2, 1);

        assertEquals(0.0, service.claim(new LifestealProfile(UUID.randomUUID(), 20), target, 20));
        assertEquals(0.0, service.claim(new LifestealProfile(target, 5), target, 20));
        assertEquals(1, service.top(5).size());
        service.clearAll();
        assertEquals(0, service.top(5).size());
    }

    @Test
    void effectsBroadcastOrTellOnlyThePlayerInvolved() {
        final PluginAccessor plugin = mock(PluginAccessor.class);
        final MessageService messages = BukkitStubs.messages();
        when(plugin.getMessageService()).thenReturn(messages);
        final World world = BukkitStubs.world("world");
        final Player killer = BukkitStubs.player("Alex", world);
        final Player victim = BukkitStubs.player("Steve", world);
        final Player bystander = BukkitStubs.player("Sam", world);

        try (BukkitStubs stubs = new BukkitStubs()) {
            stubs.bukkit.when(Bukkit::getOnlinePlayers).thenReturn(List.of(bystander));
            final BountyEffects effects = new BountyEffects(plugin);
            effects.placed(settings(true), killer, victim, 1, 1);
            effects.placed(settings(false), killer, victim, 1, 1);
            effects.claimed(settings(true), killer, victim, 1);
            effects.claimed(settings(false), killer, victim, 1);
            effects.claimed(null, killer, victim, 1);
        }

        verify(messages).sendMessage(eq(bystander), eq("bounty-placed"), any());
        verify(messages).sendMessage(eq(killer), eq("bounty-placed"), any());
        verify(messages, times(2)).sendMessage(eq(bystander), eq("bounty-claimed"), any());
        verify(world, times(2)).strikeLightningEffect(any());
    }
}
