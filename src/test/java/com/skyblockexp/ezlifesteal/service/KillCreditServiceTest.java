package com.skyblockexp.ezlifesteal.service;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class KillCreditServiceTest {
    private final AtomicLong now = new AtomicLong();

    private final Player victim = player();

    private final Player attacker = player();

    private final KillCreditService service = new KillCreditService(() -> 15_000L, now::get,
            id -> id.equals(attacker.getUniqueId()) ? attacker : null);

    @Test
    void creditsRecentAttackerWhenServerNamesNoKiller() {
        service.recordHit(victim, attacker);
        now.set(14_999L);

        assertSame(attacker, service.resolveKiller(victim, null));
        assertSame(attacker, service.resolveKiller(victim, victim));
    }

    @Test
    void ignoresExpiredForgottenAndSelfHits() {
        service.recordHit(victim, victim);
        assertNull(service.resolveKiller(victim, null));

        service.recordHit(victim, attacker);
        now.set(15_000L);
        assertNull(service.resolveKiller(victim, null));

        now.set(0L);
        service.forget(victim.getUniqueId());
        assertNull(service.resolveKiller(victim, null));
    }

    @Test
    void keepsTheServerKiller() {
        final Player other = player();
        service.recordHit(victim, attacker);

        assertSame(other, service.resolveKiller(victim, other));
    }

    private static Player player() {
        final Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        return player;
    }
}
