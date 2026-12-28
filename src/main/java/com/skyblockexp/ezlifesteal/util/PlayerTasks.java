package com.skyblockexp.ezlifesteal.util;

import com.skyblockexp.ezlifesteal.compat.AdapterSupport;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * Runs work on the thread that owns a player. On Folia that is the player's entity scheduler, even when the
 * caller is already on another tick thread.
 */
public final class PlayerTasks {

    private PlayerTasks() {
    }

    public static void run(Plugin plugin, Player player, Runnable action) {
        if (plugin != null && AdapterSupport.isFoliaServer()) {
            player.getScheduler().run(plugin, task -> action.run(), null);
            return;
        }
        AdapterSupport.runForPlayer(plugin, player, action);
    }
}
