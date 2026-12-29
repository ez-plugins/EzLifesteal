package com.skyblockexp.ezlifesteal.util.ban;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Tells the plugin's own eliminations apart from server bans placed by staff or other plugins, which
 * EzLifesteal must neither record as its own nor lift.
 */
public final class BanOwnership {
    private BanOwnership() {
    }

    /** Whether the player has a server ban that was not issued by {@code pluginName}. */
    public static boolean isIssuedByOther(Set<BanEntryView> entries, UUID playerId, String playerName,
            String pluginName) {
        return entries.stream().anyMatch(entry -> isFor(entry, playerId, playerName)
                && !Objects.equals(pluginName, entry.getSource()));
    }

    private static boolean isFor(BanEntryView entry, UUID playerId, String playerName) {
        if (entry.getPlayerId() != null) {
            return entry.getPlayerId().equals(playerId);
        }
        return playerName != null && playerName.equalsIgnoreCase(entry.getPlayerName());
    }
}
