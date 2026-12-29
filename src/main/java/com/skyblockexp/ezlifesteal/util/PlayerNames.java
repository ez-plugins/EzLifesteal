package com.skyblockexp.ezlifesteal.util;

import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

/**
 * Display names for stored profiles.
 */
public final class PlayerNames {
    private PlayerNames() {
    }

    /** The last known name, or a short placeholder for an id the server has never seen. */
    public static String of(UUID uniqueId) {
        try {
            final OfflinePlayer player = Bukkit.getOfflinePlayer(uniqueId);
            final String name = player == null ? null : player.getName();
            if (name != null && !name.isBlank()) {
                return name;
            }
        }
        catch (RuntimeException exception) {
            // The server cannot be asked outside a running instance.
        }
        return "Unknown (" + uniqueId.toString().substring(0, 8) + ")";
    }
}
