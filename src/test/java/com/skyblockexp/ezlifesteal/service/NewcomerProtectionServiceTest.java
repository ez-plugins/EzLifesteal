package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.config.NewcomerProtectionSettings;
import org.bukkit.NamespacedKey;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NewcomerProtectionServiceTest {

    private final NamespacedKey key = new NamespacedKey("ezlifesteal", "ended");

    private final NewcomerProtectionService service = new NewcomerProtectionService(key);

    private final Player player = mock(Player.class);

    private final PersistentDataContainer data = mock(PersistentDataContainer.class);

    @BeforeEach
    void setUp() {
        when(player.getPersistentDataContainer()).thenReturn(data);
        service.updateSettings(new NewcomerProtectionSettings(true, 1, true, true, true, true, true, true, 3));
    }

    @Test
    void protectsUntilEnoughPlaytime() {
        when(player.getStatistic(Statistic.PLAY_ONE_MINUTE)).thenReturn(600);
        assertEquals(30L, service.remainingSeconds(player));

        when(player.getStatistic(Statistic.PLAY_ONE_MINUTE)).thenReturn(1200);
        assertFalse(service.isProtected(player));
    }

    @Test
    void endingIsRemembered() {
        assertTrue(service.isProtected(player));
        service.endProtection(player);
        verify(data).set(key, PersistentDataType.BYTE, (byte) 1);

        when(data.has(key, PersistentDataType.BYTE)).thenReturn(true);
        assertFalse(service.isProtected(player));
    }

    @Test
    void disabledProtectsNobody() {
        service.updateSettings(NewcomerProtectionSettings.disabled());
        assertFalse(service.isProtected(player));
    }
}
