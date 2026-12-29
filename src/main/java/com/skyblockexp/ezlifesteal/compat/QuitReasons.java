package com.skyblockexp.ezlifesteal.compat;

import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Reads Paper's quit reason, which the Spigot API does not expose.
 */
public final class QuitReasons {
    private QuitReasons() {
    }

    /** Whether the server or a plugin removed the player, as opposed to the player leaving. */
    public static boolean wasKicked(PlayerQuitEvent event) {
        try {
            final Object reason = PlayerQuitEvent.class.getMethod("getReason").invoke(event);
            return reason != null && "KICKED".equals(reason.toString());
        }
        catch (ReflectiveOperationException exception) {
            return false;
        }
    }
}
