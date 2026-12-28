package com.skyblockexp.ezlifesteal.listener;

import com.skyblockexp.ezlifesteal.service.CombatTagService;
import com.skyblockexp.ezlifesteal.service.KillCreditService;
import java.util.concurrent.atomic.AtomicLong;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByBlockEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExplosionCreditListenerTest {
    private final AtomicLong now = new AtomicLong();

    private final KillCreditService credit = mock(KillCreditService.class);

    private final ExplosionCreditListener listener =
            new ExplosionCreditListener(credit, mock(CombatTagService.class), now::get);

    private final World world = mock(World.class);

    private final Player detonator = mock(Player.class);

    private final Player victim = mock(Player.class);

    @Test
    void creditsWhoeverSetOffARespawnAnchor() {
        clickAnchor(World.Environment.NORMAL);
        listener.onBlockDamage(blast());

        verify(credit).recordHit(victim, detonator);
    }

    @Test
    void ignoresAnAnchorThatCannotExplodeAndLaterBlasts() {
        clickAnchor(World.Environment.NETHER);
        listener.onBlockDamage(blast());

        clickAnchor(World.Environment.NORMAL);
        now.set(5_000L);
        listener.onBlockDamage(blast());

        verify(credit, never()).recordHit(any(), any());
    }

    private void clickAnchor(World.Environment environment) {
        when(world.getEnvironment()).thenReturn(environment);
        final Block block = mock(Block.class);
        when(block.getType()).thenReturn(Material.RESPAWN_ANCHOR);
        when(block.getWorld()).thenReturn(world);
        when(block.getLocation()).thenReturn(new Location(world, 0, 0, 0));
        final PlayerInteractEvent event = mock(PlayerInteractEvent.class);
        when(event.getAction()).thenReturn(Action.RIGHT_CLICK_BLOCK);
        when(event.getClickedBlock()).thenReturn(block);
        when(event.useInteractedBlock()).thenReturn(Event.Result.ALLOW);
        when(event.getPlayer()).thenReturn(detonator);
        listener.onInteract(event);
    }

    private EntityDamageByBlockEvent blast() {
        when(victim.getLocation()).thenReturn(new Location(world, 3, 0, 0));
        final EntityDamageByBlockEvent event = mock(EntityDamageByBlockEvent.class);
        when(event.getCause()).thenReturn(EntityDamageEvent.DamageCause.BLOCK_EXPLOSION);
        when(event.getEntity()).thenReturn(victim);
        return event;
    }
}
