package com.skyblockexp.ezlifesteal.command.subcommand;

import com.skyblockexp.ezlifesteal.service.LifestealManager;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.bukkit.OfflinePlayer;

/**
 * Shared rules for commands that change another player's hearts.
 */
final class AdminTargets {
    private AdminTargets() {
    }

    /** Whether the name belongs to someone who has been on this server, so a typo cannot create a profile. */
    static boolean isKnown(OfflinePlayer player) {
        return player.isOnline() || player.hasPlayedBefore();
    }

    /** Drops an offline player's profile from memory once it has been written. */
    static void releaseIfOffline(LifestealManager manager, OfflinePlayer player, UUID playerId,
            CompletableFuture<Void> save) {
        if (save == null) {
            return;
        }
        save.thenRun(() -> {
            if (!player.isOnline()) {
                manager.unload(playerId);
            }
        });
    }
}
