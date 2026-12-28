package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.model.LifestealProfile;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CombatLogoutRewardTest {

    @Test
    void rewardsOnlyAnOnlineOpponent() {
        final PluginAccessor plugin = mock(PluginAccessor.class);
        final LifestealManager manager = mock(LifestealManager.class);
        final KillerRewardService rewards = mock(KillerRewardService.class);
        when(plugin.getLifestealManager()).thenReturn(manager);
        when(plugin.isLifestealEnabledInWorld(any())).thenReturn(true);
        when(plugin.getHeartsPerKill(any())).thenReturn(1.0D);
        final Player logger = player();
        final Player opponent = player();
        final UUID opponentId = opponent.getUniqueId();
        when(manager.getOrCreateProfile(opponentId)).thenReturn(new LifestealProfile(opponentId, 10.0D));
        final PlayerDeathService service = new PlayerDeathService(plugin, mock(BanEnforcementService.class),
                new DeathOutcomePolicy(), new BanMessageFormatter(), rewards);

        service.rewardCombatLogout(logger, opponent, 1.0D);
        verify(manager, never()).getOrCreateProfile(opponentId);

        when(opponent.isOnline()).thenReturn(true);
        service.rewardCombatLogout(logger, opponent, 1.0D);
        verify(manager).getOrCreateProfile(opponentId);
    }

    private static Player player() {
        final Player player = mock(Player.class);
        final org.bukkit.World world = mock(org.bukkit.World.class);
        when(world.getName()).thenReturn("world");
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getWorld()).thenReturn(world);
        return player;
    }
}
