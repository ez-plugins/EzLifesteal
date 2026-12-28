package com.skyblockexp.ezlifesteal.service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.LongSupplier;
import org.bukkit.entity.Player;

/**
 * Remembers who last hurt a player, so deaths the server does not attribute (bed or anchor blasts, lava,
 * falls after a knockback) still count as a kill.
 */
public class KillCreditService {
    private final LongSupplier windowMillis;

    private final LongSupplier clock;

    private final Function<UUID, Player> onlinePlayers;

    private final Map<UUID, Hit> lastHits = new ConcurrentHashMap<>();

    public KillCreditService(LongSupplier windowMillis, LongSupplier clock, Function<UUID, Player> onlinePlayers) {
        this.windowMillis = windowMillis;
        this.clock = clock;
        this.onlinePlayers = onlinePlayers;
    }

    public void recordHit(Player victim, Player attacker) {
        if (attacker == null || attacker.getUniqueId().equals(victim.getUniqueId())) {
            return;
        }
        lastHits.put(victim.getUniqueId(), new Hit(attacker.getUniqueId(), clock.getAsLong()));
    }

    /**
     * Returns the player to credit for a death. The server's killer wins unless it is missing or is the victim;
     * then the last attacker within the window is used, if still online.
     */
    public Player resolveKiller(Player victim, Player serverKiller) {
        if (serverKiller != null && !serverKiller.getUniqueId().equals(victim.getUniqueId())) {
            return serverKiller;
        }
        final UUID victimId = victim.getUniqueId();
        final Hit hit = victimId == null ? null : lastHits.get(victimId);
        if (hit == null || clock.getAsLong() - hit.time() >= windowMillis.getAsLong()) {
            return serverKiller;
        }
        final Player attacker = onlinePlayers.apply(hit.attacker());
        return attacker == null ? serverKiller : attacker;
    }

    public void forget(UUID victimId) {
        if (victimId != null) {
            lastHits.remove(victimId);
        }
    }

    private record Hit(UUID attacker, long time) {
    }
}
