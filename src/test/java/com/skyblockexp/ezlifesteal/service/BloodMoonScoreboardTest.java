package com.skyblockexp.ezlifesteal.service;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BloodMoonScoreboardTest {

    private final BloodMoonScoreboard scoreboard = new BloodMoonScoreboard();

    @Test
    void ranksUniqueKillsAndFlagsFirstBlood() {
        final UUID alex = UUID.randomUUID();
        final UUID steve = UUID.randomUUID();
        final UUID victim = UUID.randomUUID();

        assertTrue(scoreboard.record(alex, "Alex", victim, 1, true));
        assertFalse(scoreboard.record(alex, "Alex", victim, 1, true));
        scoreboard.record(steve, "Steve", victim, 1, true);
        scoreboard.record(steve, "Steve", UUID.randomUUID(), 1, true);

        assertEquals("Steve", scoreboard.ranking().get(0).name());
        assertEquals(1, scoreboard.kills(alex));
        scoreboard.reset();
        assertTrue(scoreboard.ranking().isEmpty());
    }
}
