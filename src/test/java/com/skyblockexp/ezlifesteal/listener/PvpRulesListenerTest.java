package com.skyblockexp.ezlifesteal.listener;

import com.skyblockexp.ezlifesteal.config.LifestealConfigAdapter;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import org.bukkit.World;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PvpRulesListenerTest {

    @Test
    void cancelsOnlyWhatIsSwitchedOff() {
        final PluginAccessor plugin = mock(PluginAccessor.class);
        final LifestealConfigAdapter config = mock(LifestealConfigAdapter.class);
        when(plugin.getLifestealConfigAdapter()).thenReturn(config);
        when(plugin.isGlobalLifestealEnabled()).thenReturn(true);
        when(plugin.isLifestealEnabledInWorld("world")).thenReturn(true);
        when(config.getBoolean(anyString(), anyBoolean())).thenReturn(true);
        when(config.getBoolean("pvp-rules.crystal-damage", true)).thenReturn(false);
        final World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        final Player player = mock(Player.class);
        when(player.getWorld()).thenReturn(world);
        final EntityDamageByEntityEvent crystal = mock(EntityDamageByEntityEvent.class);
        when(crystal.getDamager()).thenReturn(mock(EnderCrystal.class));
        when(crystal.getEntity()).thenReturn(player);
        final EntityResurrectEvent totem = mock(EntityResurrectEvent.class);
        when(totem.getEntity()).thenReturn(player);
        final PvpRulesListener listener = new PvpRulesListener(plugin);

        listener.onEntityDamage(crystal);
        listener.onResurrect(totem);

        verify(crystal).setCancelled(true);
        verify(totem, never()).setCancelled(true);
    }
}
