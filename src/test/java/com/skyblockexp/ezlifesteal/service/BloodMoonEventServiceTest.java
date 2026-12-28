package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BloodMoonEventServiceTest {

    private final BloodMoonService bloodMoon = new BloodMoonService(new AtomicLong(1_000L)::get);

    private final BloodMoonPresenter presenter = mock(BloodMoonPresenter.class);

    private final BloodMoonRewardService rewards = mock(BloodMoonRewardService.class);

    private final BloodMoonEventService events = new BloodMoonEventService(mock(PluginAccessor.class), bloodMoon,
            new BloodMoonScoreboard(), presenter, mock(BloodMoonAtmosphere.class), rewards,
            mock(BloodMoonCountdownSync.class));

    private static Player player(String name) {
        final Player player = mock(Player.class);
        final World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        when(player.getWorld()).thenReturn(world);
        when(player.getName()).thenReturn(name);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        return player;
    }

    @Test
    void killsOnlyCountWhileTheMoonIsUp() {
        final Player killer = player("Alex");
        final Player victim = player("Steve");

        events.recordKill(killer, victim, 1);
        verify(presenter, never()).kill(any(), any(), anyInt(), anyBoolean());

        events.start(5);
        events.recordKill(killer, victim, 1);
        verify(presenter).started();
        verify(presenter).kill(killer, victim, 1, true);
    }

    @Test
    void startingTwiceAnnouncesOnce() {
        events.start(5);
        events.start(5);

        verify(presenter).started();
        verify(rewards).runCommands(any(List.class), any());
    }
}
