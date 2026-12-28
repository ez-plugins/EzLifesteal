package com.skyblockexp.ezlifesteal.listener;

import com.skyblockexp.ezlifesteal.service.BloodMoonService;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

/**
 * Makes hostile mobs hit harder during a Blood Moon.
 */
public class BloodMoonMobListener implements Listener {

    private final BloodMoonService bloodMoon;

    public BloodMoonMobListener(BloodMoonService bloodMoon) {
        this.bloodMoon = bloodMoon;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMobDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player player) || !bloodMoon.isActiveIn(player.getWorld().getName())) {
            return;
        }
        Entity damager = event.getDamager();
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Entity shooter) {
            damager = shooter;
        }
        if (damager instanceof Enemy) {
            event.setDamage(event.getDamage() * bloodMoon.getSettings().atmosphere().mobDamageMultiplier());
        }
    }
}
