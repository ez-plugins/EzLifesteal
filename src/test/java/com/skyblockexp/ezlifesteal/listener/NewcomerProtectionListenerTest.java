package com.skyblockexp.ezlifesteal.listener;

import com.skyblockexp.ezlifesteal.config.MessageService;
import com.skyblockexp.ezlifesteal.config.NewcomerProtectionSettings;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.service.NewcomerProtectionService;
import java.util.UUID;
import org.bukkit.World;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NewcomerProtectionListenerTest {

    private final PluginAccessor plugin = mock(PluginAccessor.class);

    private final NewcomerProtectionService protection = mock(NewcomerProtectionService.class);

    private final Player attacker = player("Attacker");

    private final Player victim = player("Victim");

    private final EntityDamageByEntityEvent event = mock(EntityDamageByEntityEvent.class);

    private final NewcomerProtectionListener listener = new NewcomerProtectionListener(plugin, protection);

    @BeforeEach
    void setUp() {
        final Arrow arrow = mock(Arrow.class);
        when(arrow.getShooter()).thenReturn(attacker);
        when(event.getEntity()).thenReturn(victim);
        when(event.getDamager()).thenReturn(arrow);
        when(plugin.isGlobalLifestealEnabled()).thenReturn(true);
        when(plugin.isLifestealEnabledInWorld("world")).thenReturn(true);
        when(plugin.getMessageService()).thenReturn(mock(MessageService.class));
        when(protection.getSettings())
                .thenReturn(new NewcomerProtectionSettings(true, 60, true, true, true, true, true, true, 3));
    }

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
    void cancelsShotsAtAProtectedPlayer() {
        when(protection.isProtected(victim)).thenReturn(true);
        listener.onDamage(event);
        verify(event).setCancelled(true);
    }

    @Test
    void cancelsShotsFromAProtectedPlayer() {
        when(protection.isProtected(attacker)).thenReturn(true);
        listener.onDamage(event);
        verify(event).setCancelled(true);
    }

    @Test
    void leavesOrdinaryPvpAlone() {
        listener.onDamage(event);
        verify(event, never()).setCancelled(true);
    }
}
