package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.config.LifestealConfigAdapter;
import com.skyblockexp.ezlifesteal.model.LifestealProfile;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.service.TransferService.Status;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Statistic;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TransferServiceTest {
    private final PluginAccessor plugin = mock(PluginAccessor.class);
    private final LifestealManager manager = mock(LifestealManager.class);
    private final LifestealConfigAdapter config = mock(LifestealConfigAdapter.class);
    private final Player sender = player();
    private final Player target = player();
    private final LifestealProfile from = new LifestealProfile(sender.getUniqueId(), 10.0);
    private final LifestealProfile to = new LifestealProfile(target.getUniqueId(), 10.0);
    private long now = 1_000_000L;
    private TransferService service;

    @BeforeEach
    void setUp() {
        when(config.getBoolean("transfer.enabled", false)).thenReturn(true);
        when(config.getInt("transfer.cooldown-seconds", 60)).thenReturn(60);
        when(config.getDouble("transfer.max-amount", 5.0)).thenReturn(5.0);
        when(config.getInt("transfer.min-playtime-minutes", 60)).thenReturn(60);
        when(plugin.getLifestealConfigAdapter()).thenReturn(config);
        when(plugin.getLifestealManager()).thenReturn(manager);
        when(plugin.isGlobalLifestealEnabled()).thenReturn(true);
        when(plugin.isLifestealEnabledInWorld("world")).thenReturn(true);
        when(manager.getMinHearts()).thenReturn(1.0);
        when(manager.getMaxHearts()).thenReturn(20.0);
        when(manager.getLoadedProfile(sender.getUniqueId())).thenReturn(Optional.of(from));
        when(manager.getLoadedProfile(target.getUniqueId())).thenReturn(Optional.of(to));
        when(manager.saveProfileAsync(any())).thenReturn(CompletableFuture.completedFuture(null));
        service = new TransferService(plugin, new TransferCooldowns(() -> now));
    }

    @Test
    void movesHeartsAndSavesBothPlayers() {
        assertEquals(Status.SUCCESS, service.transfer(sender, target, 2.5).status());

        assertEquals(7.5, from.getHearts());
        assertEquals(12.5, to.getHearts());
        verify(manager).saveProfileAsync(from);
        verify(manager).saveProfileAsync(to);
    }

    @Test
    void makesTheSenderWaitBetweenTransfers() {
        service.transfer(sender, target, 1.0);
        now += 59_001L;

        final TransferService.Result tooSoon = service.transfer(sender, target, 1.0);

        assertEquals(Status.COOLDOWN, tooSoon.status());
        assertEquals(1L, tooSoon.secondsLeft());
        now += 999L;
        assertEquals(Status.SUCCESS, service.transfer(sender, target, 1.0).status());
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -1.0, 0.3, Double.NaN, Double.POSITIVE_INFINITY})
    void rejectsAmountsThatAreNotPositiveHalfHearts(double amount) {
        assertNothingMoves(Status.INVALID_AMOUNT, amount);
    }

    @ParameterizedTest
    @CsvSource({
        "10.0, 10.0, 5.5, ABOVE_LIMIT",
        "3.0, 10.0, 2.5, INSUFFICIENT_HEARTS",
        "10.0, 18.0, 2.5, RECIPIENT_FULL"
    })
    void rejectsTransfersOutsideTheBounds(double senderHearts, double targetHearts, double amount, Status status) {
        from.setHearts(senderHearts);
        to.setHearts(targetHearts);

        assertEquals(status, service.transfer(sender, target, amount).status());

        assertEquals(senderHearts, from.getHearts());
        assertEquals(targetHearts, to.getHearts());
    }

    @Test
    void staysOffUnlessEnabled() {
        when(config.getBoolean("transfer.enabled", false)).thenReturn(false);

        assertNothingMoves(Status.DISABLED, 1.0);
    }

    @Test
    void needsAnotherOnlinePlayer() {
        assertEquals(Status.NOT_ONLINE, service.transfer(sender, null, 1.0).status());
        assertEquals(Status.SELF, service.transfer(sender, sender, 1.0).status());
    }

    @Test
    void refusesFreshAccounts() {
        when(sender.getStatistic(Statistic.PLAY_ONE_MINUTE)).thenReturn(60 * 1200 - 1);

        assertNothingMoves(Status.PLAYTIME, 1.0);
    }

    @Test
    void refusesWhileEitherPlayerIsInCombat() {
        final CombatTagService combat = mock(CombatTagService.class);
        when(plugin.getCombatTagService()).thenReturn(combat);
        when(combat.isInCombat(target.getUniqueId())).thenReturn(true);

        assertNothingMoves(Status.IN_COMBAT, 1.0);
    }

    @Test
    void refusesUnderNewcomerProtection() {
        final NewcomerProtectionService protection = mock(NewcomerProtectionService.class);
        when(plugin.getNewcomerProtectionService()).thenReturn(protection);
        when(protection.isProtected(sender)).thenReturn(true);

        assertNothingMoves(Status.PROTECTED, 1.0);
    }

    @Test
    void refusesInDisabledWorlds() {
        when(plugin.isLifestealEnabledInWorld("world")).thenReturn(false);

        assertNothingMoves(Status.WORLD_DISABLED, 1.0);
    }

    @Test
    void neverCreatesAProfileThatIsNotLoaded() {
        when(manager.getLoadedProfile(target.getUniqueId())).thenReturn(Optional.empty());

        assertNothingMoves(Status.PROFILE_UNAVAILABLE, 1.0);
        verify(manager, never()).getOrCreateProfile(any());
    }

    private void assertNothingMoves(Status status, double amount) {
        assertEquals(status, service.transfer(sender, target, amount).status());
        assertEquals(10.0, from.getHearts());
        assertEquals(10.0, to.getHearts());
        verify(manager, never()).saveProfileAsync(any());
    }

    private static Player player() {
        final Player player = mock(Player.class);
        final World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getWorld()).thenReturn(world);
        when(player.getStatistic(Statistic.PLAY_ONE_MINUTE)).thenReturn(1_000_000);
        return player;
    }
}
