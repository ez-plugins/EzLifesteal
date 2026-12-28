package com.skyblockexp.ezlifesteal.listener;

import com.skyblockexp.ezlifesteal.config.LifestealConfigAdapter;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityResurrectEvent;

/**
 * Enforces the {@code pvp-rules} section of lifesteal-core.yml.
 */
public class PvpRulesListener implements Listener {
    /** Message id of the damage type used by exploding beds and respawn anchors. */
    private static final String BAD_RESPAWN_POINT = "badRespawnPoint";

    private final PluginAccessor plugin;

    public PvpRulesListener(PluginAccessor plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof EnderCrystal && event.getEntity() instanceof Player victim
                && isOff("pvp-rules.crystal-damage", victim)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBlockDamage(EntityDamageByBlockEvent event) {
        if (event.getEntity() instanceof Player victim
                && BAD_RESPAWN_POINT.equals(event.getDamageSource().getDamageType().getTranslationKey())
                && isOff("pvp-rules.anchor-and-bed-damage", victim)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onResurrect(EntityResurrectEvent event) {
        if (event.getEntity() instanceof Player player && isOff("pvp-rules.totems", player)) {
            event.setCancelled(true);
        }
    }

    private boolean isOff(String key, Player player) {
        final LifestealConfigAdapter config = plugin.getLifestealConfigAdapter();
        return config != null && !config.getBoolean(key, true)
                && plugin.isGlobalLifestealEnabled()
                && plugin.isLifestealEnabledInWorld(player.getWorld().getName());
    }
}
