package com.skyblockexp.ezlifesteal.listener;

import com.skyblockexp.ezlifesteal.service.CombatTagService;
import com.skyblockexp.ezlifesteal.service.KillCreditService;
import java.util.function.LongSupplier;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByBlockEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;

/**
 * Attributes bed and respawn anchor explosions, which carry no attacker, to the player who set them off.
 */
public class ExplosionCreditListener implements Listener {
    /** The blast happens during the click itself; the margin only covers a slow tick. */
    private static final long BLAST_DELAY_MILLIS = 1000L;

    private static final double BLAST_RADIUS = 12.0D;

    private final KillCreditService killCreditService;

    private final CombatTagService combatTagService;

    private final LongSupplier clock;

    private Player detonator;

    private Location blast;

    private long blastTime;

    public ExplosionCreditListener(KillCreditService killCreditService,
                                   CombatTagService combatTagService,
                                   LongSupplier clock) {
        this.killCreditService = killCreditService;
        this.combatTagService = combatTagService;
        this.clock = clock;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInteract(PlayerInteractEvent event) {
        final Block block = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || block == null
                || event.useInteractedBlock() == Event.Result.DENY || !explodes(block)) {
            return;
        }
        detonator = event.getPlayer();
        blast = block.getLocation();
        blastTime = clock.getAsLong();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockDamage(EntityDamageByBlockEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.BLOCK_EXPLOSION
                || !(event.getEntity() instanceof Player victim)
                || detonator == null
                || clock.getAsLong() - blastTime > BLAST_DELAY_MILLIS) {
            return;
        }
        final Location location = victim.getLocation();
        if (location.getWorld() != blast.getWorld()
                || location.distanceSquared(blast) > BLAST_RADIUS * BLAST_RADIUS) {
            return;
        }
        killCreditService.recordHit(victim, detonator);
        combatTagService.tryTagPlayers(victim, detonator);
    }

    private boolean explodes(Block block) {
        final World.Environment environment = block.getWorld().getEnvironment();
        if (block.getType() == Material.RESPAWN_ANCHOR) {
            return environment != World.Environment.NETHER;
        }
        return block.getType().name().endsWith("_BED") && environment != World.Environment.NORMAL;
    }
}
