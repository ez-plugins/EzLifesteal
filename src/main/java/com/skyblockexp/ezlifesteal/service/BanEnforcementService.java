package com.skyblockexp.ezlifesteal.service;

import java.util.concurrent.Executor;
import com.skyblockexp.ezlifesteal.config.EliminationSettings;
import com.skyblockexp.ezlifesteal.config.MessageService;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.storage.BanRecord;
import com.skyblockexp.ezlifesteal.storage.StorageException;
import com.skyblockexp.ezlifesteal.storage.repository.BanRepository;
import com.skyblockexp.ezlifesteal.util.DurationFormat;
import com.skyblockexp.ezlifesteal.util.SchedulerAdapter;
import java.time.Instant;
import java.util.Map;
import org.bukkit.entity.Player;

/**
 * Applies bans at runtime and persists ban metadata to storage.
 */
public class BanEnforcementService {
    private final PluginAccessor plugin;

    public BanEnforcementService(PluginAccessor plugin) {
        this.plugin = plugin;
    }

    public void applyBanWithStorage(Player player, String banReason, String kickReason) {
        final Instant now = Instant.now();
        final EliminationSettings elimination =
                EliminationSettings.load(plugin.getLifestealConfigAdapter(), plugin.getLogger());
        final Instant expiry = elimination.isTimed() ? now.plus(elimination.duration()) : null;
        final String duration = elimination.isTimed()
                ? DurationFormat.format(elimination.duration().toSeconds()) : "";
        final String reason = banReason == null ? null : banReason.replace("%duration%", duration);
        final String kickMessage = buildKickMessage(kickReason, elimination, duration);
        final BanRepository banRepository = plugin.getBanRepository();
        if (banRepository != null) {
            final BanRecord record = new BanRecord(
                    player.getUniqueId(),
                    player.getName(),
                    reason,
                    plugin.getPluginName(),
                    now,
                    expiry,
                    true
            );
            final Executor executor = plugin.getStorageExecutor();
            if (executor == null) {
                persist(banRepository, record);
            }
            else {
                executor.execute(() -> persist(banRepository, record));
            }
        }

        SchedulerAdapter.run(plugin.getPlugin(), () -> {
            plugin.getBanAdapter().addBan(player.getUniqueId(), player.getName(), reason,
                    plugin.getPluginName(), expiry);
            if (player.isOnline()) {
                player.kickPlayer(kickMessage);
            }
        });
    }

    private void persist(BanRepository repository, BanRecord record) {
        try {
            repository.saveBan(record);
        }
        catch (StorageException exception) {
            plugin.getLogger().warning("Failed to persist ban record for "
                    + record.getUniqueId() + ": " + exception.getMessage());
        }
    }

    /** Tells a timed-out player when to come back, unless the configured message already does. */
    private String buildKickMessage(String template, EliminationSettings elimination, String duration) {
        if (template == null) {
            return null;
        }
        final String message = template.replace("%duration%", duration);
        final MessageService messages = plugin.getMessageService();
        if (!elimination.isTimed() || template.contains("%duration%") || messages == null) {
            return message;
        }
        final String hint = messages.format("elimination-timed-kick", Map.of("duration", duration));
        return hint == null || hint.isBlank() ? message : message + "\n" + hint;
    }
}
