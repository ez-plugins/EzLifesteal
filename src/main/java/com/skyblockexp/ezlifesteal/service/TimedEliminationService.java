package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.config.EliminationSettings;
import com.skyblockexp.ezlifesteal.model.LifestealProfile;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.storage.BanRecord;
import com.skyblockexp.ezlifesteal.storage.StorageException;
import com.skyblockexp.ezlifesteal.storage.repository.BanRepository;
import java.time.Instant;
import java.util.Optional;

/**
 * Gives hearts back to players whose timed elimination has run out. Call off the main thread.
 */
public class TimedEliminationService {
    private final PluginAccessor plugin;

    public TimedEliminationService(PluginAccessor plugin) {
        this.plugin = plugin;
    }

    public void restoreIfExpired(LifestealProfile profile, LifestealManager manager) {
        final BanRepository repository = plugin.getBanRepository();
        if (repository == null) {
            return;
        }
        try {
            final Optional<BanRecord> ban = repository.loadBan(profile.getUniqueId());
            if (ban.isEmpty() || !isExpiredElimination(ban.get())) {
                return;
            }
            // Someone who already has hearts was revived another way; only the stale record goes.
            if (profile.getHearts() <= manager.getMinHearts()) {
                profile.setHearts(restoredHearts(manager));
                manager.saveProfileAsync(profile).whenComplete((unused, throwable) -> {
                    if (throwable != null) {
                        plugin.getLogger().severe("Failed to save restored hearts for "
                                + profile.getUniqueId() + ": " + throwable.getMessage());
                    }
                });
            }
            repository.removeBan(profile.getUniqueId());
        }
        catch (StorageException exception) {
            plugin.getLogger().warning("Failed to check the elimination of " + profile.getUniqueId()
                    + ": " + exception.getMessage());
        }
    }

    private boolean isExpiredElimination(BanRecord record) {
        return record.getExpiresAt() != null
                && !record.getExpiresAt().isAfter(Instant.now())
                && plugin.getPluginName().equals(record.getSource());
    }

    private double restoredHearts(LifestealManager manager) {
        final double configured = EliminationSettings
                .load(plugin.getLifestealConfigAdapter(), plugin.getLogger())
                .heartsAfterExpiry();
        return configured > 0.0D ? Math.min(configured, manager.getMaxHearts()) : manager.getDefaultHearts();
    }
}
