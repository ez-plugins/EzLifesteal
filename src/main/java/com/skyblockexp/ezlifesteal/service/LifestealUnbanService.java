package com.skyblockexp.ezlifesteal.service;

import java.util.Optional;
import com.skyblockexp.ezlifesteal.storage.repository.BanRepository;
import com.skyblockexp.ezlifesteal.storage.StorageException;
import com.skyblockexp.ezlifesteal.storage.BanRecord;
import com.skyblockexp.ezlifesteal.config.MessageService;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.util.ban.BanOwnership;
import com.skyblockexp.ezlifesteal.util.ban.PlatformBanAdapter;
import java.util.Map;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

/**
 * Lifts the server ban behind a lifesteal elimination when a player is revived.
 */
public class LifestealUnbanService {
    private static final String KEPT_KEY = "revive-server-ban-kept";

    private final PluginAccessor plugin;

    public LifestealUnbanService(PluginAccessor plugin) {
        this.plugin = plugin;
    }

    /**
     * Removes the player's server ban unless someone other than this plugin issued it.
     *
     * @return {@code false} when such a ban was left in place
     */
    public boolean liftServerBan(UUID playerId, String playerName) {
        final PlatformBanAdapter adapter = plugin.getBanAdapter();
        if (BanOwnership.isIssuedByOther(adapter.getBanEntries(), playerId, playerName, plugin.getPluginName())) {
            return false;
        }
        adapter.removeBan(playerId, playerName);
        return true;
    }

    /**
     * Whether there is anything for a revive to undo: no hearts left, a recorded elimination or a ban this
     * plugin placed.
     */
    public boolean isEliminated(UUID playerId, String playerName, double hearts, double minHearts) {
        if (hearts <= minHearts) {
            return true;
        }
        final PlatformBanAdapter adapter = plugin.getBanAdapter();
        if (adapter.isBanned(playerId, playerName) && !BanOwnership.isIssuedByOther(adapter.getBanEntries(),
                playerId, playerName, plugin.getPluginName())) {
            return true;
        }
        return hasEliminationRecord(playerId);
    }

    private boolean hasEliminationRecord(UUID playerId) {
        final BanRepository repository = plugin.getBanRepository();
        if (repository == null) {
            return false;
        }
        try {
            final Optional<BanRecord> record = repository.loadBan(playerId);
            return record != null && record.isPresent() && record.get().isActive();
        }
        catch (StorageException exception) {
            plugin.getLogger().warning("Failed to check the ban record of " + playerId + ": "
                    + exception.getMessage());
            return false;
        }
    }

    public void notifyServerBanKept(CommandSender receiver, String playerName) {
        final MessageService messages = plugin.getMessageService();
        if (messages.getMessage(KEPT_KEY).isBlank()) {
            receiver.sendMessage(ChatColor.YELLOW + playerName
                    + " still has a server ban that EzLifesteal did not issue. Use /pardon to lift it.");
            return;
        }
        messages.sendMessage(receiver, KEPT_KEY, Map.of("player", playerName));
    }
}
