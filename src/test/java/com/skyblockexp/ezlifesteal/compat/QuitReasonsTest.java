package com.skyblockexp.ezlifesteal.compat;

import org.bukkit.event.player.PlayerQuitEvent;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;

class QuitReasonsTest {

    @Test
    void aQuitWithoutAReasonIsNotAKick() {
        assertFalse(QuitReasons.wasKicked(mock(PlayerQuitEvent.class)));
    }
}
