package com.skyblockexp.ezlifesteal.util;

import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Tameable;

/**
 * Finds the player responsible for damage dealt by an entity.
 */
public final class AttackerResolver {

    private AttackerResolver() {
    }

    /** Returns the attacking player, or {@code null} when no player is behind the damage. */
    public static Player resolve(Entity damager) {
        if (damager instanceof Player player) {
            return player;
        }
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Player shooter) {
            return shooter;
        }
        if (damager instanceof TNTPrimed primed && primed.getSource() instanceof Player source) {
            return source;
        }
        if (damager instanceof Tameable tameable && tameable.getOwner() instanceof Player owner) {
            return owner;
        }
        if (damager instanceof AreaEffectCloud cloud && cloud.getSource() instanceof Player caster) {
            return caster;
        }
        return null;
    }
}
