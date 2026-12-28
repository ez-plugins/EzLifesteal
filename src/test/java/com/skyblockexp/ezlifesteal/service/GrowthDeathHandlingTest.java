package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.config.MessageService;
import com.skyblockexp.ezlifesteal.config.NewcomerProtectionSettings;
import com.skyblockexp.ezlifesteal.model.LifestealProfile;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.util.SchedulerAdapter;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** How newcomer protection, Blood Moons and bounties change death handling. */
class GrowthDeathHandlingTest {

    private final PluginAccessor plugin = mock(PluginAccessor.class);

    private final Player victim = mock(Player.class);

    private final LifestealManager manager = mock(LifestealManager.class);

    @BeforeEach
    void setUp() {
        final World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        when(victim.getWorld()).thenReturn(world);
        when(victim.getUniqueId()).thenReturn(UUID.randomUUID());
        when(plugin.isGlobalLifestealEnabled()).thenReturn(true);
        when(plugin.isLifestealEnabledInWorld("world")).thenReturn(true);
        when(plugin.getLifestealManager()).thenReturn(manager);
        when(plugin.getMessageService()).thenReturn(mock(MessageService.class));
    }

    @Test
    void protectedNewcomerKeepsTheirHearts() {
        final NewcomerProtectionService protection = mock(NewcomerProtectionService.class);
        when(protection.isProtected(victim)).thenReturn(true);
        when(protection.getSettings())
                .thenReturn(new NewcomerProtectionSettings(true, 60, true, true, true, true, true, true, 3));
        when(plugin.getNewcomerProtectionService()).thenReturn(protection);

        new PlayerDeathService(plugin, mock(BanEnforcementService.class))
                .handlePlayerDeath(victim, null, false, "", "");

        verify(manager, never()).getOrCreateProfile(any());
        verify(manager, never()).saveProfileAsync(any(LifestealProfile.class));
    }

    @Test
    void bloodMoonDoublesPvpHeartsAndTheKillerCollectsTheBounty() {
        final Player killer = mock(Player.class);
        final World world = victim.getWorld();
        when(killer.getWorld()).thenReturn(world);
        when(killer.getUniqueId()).thenReturn(UUID.randomUUID());
        final LifestealProfile victimProfile = new LifestealProfile(victim.getUniqueId(), 10);
        final LifestealProfile killerProfile = new LifestealProfile(killer.getUniqueId(), 10);
        when(manager.getOrCreateProfile(victim.getUniqueId())).thenReturn(victimProfile);
        when(manager.getOrCreateProfile(killer.getUniqueId())).thenReturn(killerProfile);
        when(manager.saveProfileAsync(any(LifestealProfile.class)))
                .thenReturn(CompletableFuture.completedFuture(null));
        when(manager.getMaxHearts()).thenReturn(40.0);
        when(plugin.getHeartsLostOnDeath("world")).thenReturn(1.0);
        when(plugin.getHeartsPerKill("world")).thenReturn(1.0);
        final BloodMoonService bloodMoon = mock(BloodMoonService.class);
        when(bloodMoon.gainMultiplier("world")).thenReturn(2.0);
        when(bloodMoon.lossMultiplier("world")).thenReturn(2.0);
        when(plugin.getBloodMoonService()).thenReturn(bloodMoon);
        final BloodMoonEventService events = mock(BloodMoonEventService.class);
        when(plugin.getBloodMoonEventService()).thenReturn(events);
        final BountyService bounties = mock(BountyService.class);
        when(plugin.getBountyService()).thenReturn(bounties);
        final KillerRewardService rewards = mock(KillerRewardService.class);

        try (var scheduler = mockStatic(SchedulerAdapter.class)) {
            new PlayerDeathService(plugin, mock(BanEnforcementService.class), new DeathOutcomePolicy(),
                    new BanMessageFormatter(), rewards).handlePlayerDeath(victim, killer, false, "", "");
        }

        assertEquals(8.0, victimProfile.getHearts());
        verify(rewards).applyKillerReward(eq(victim), eq(killer), eq(killerProfile), eq(manager),
                eq(new KillerOutcome(true, KillerRewardMode.NUMERIC, 2.0)), eq(2.0));
        final UUID victimId = victim.getUniqueId();
        verify(bounties).claim(eq(killerProfile), eq(victimId), anyDouble());
        verify(events).recordKill(killer, victim, 2.0);
    }
}
