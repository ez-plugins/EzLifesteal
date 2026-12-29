package com.skyblockexp.ezlifesteal.service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Remembers when each player last transferred hearts. Kept in memory, so a restart clears it.
 */
public class TransferCooldowns {
    private final Map<UUID, Long> lastTransfers = new ConcurrentHashMap<>();

    private final LongSupplier clock;

    public TransferCooldowns() {
        this(System::currentTimeMillis);
    }

    public TransferCooldowns(LongSupplier clock) {
        this.clock = clock;
    }

    /** Whole seconds, rounded up, until the player may transfer again. */
    public long secondsLeft(UUID playerId, int cooldownSeconds) {
        final Long last = lastTransfers.get(playerId);
        if (last == null) {
            return 0L;
        }
        final long left = last + cooldownSeconds * 1000L - clock.getAsLong();
        return left <= 0L ? 0L : (left + 999L) / 1000L;
    }

    public void record(UUID playerId) {
        lastTransfers.put(playerId, clock.getAsLong());
    }
}
