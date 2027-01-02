package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.EzLifestealPlugin;
import com.skyblockexp.ezlifesteal.model.LifestealProfile;
import com.skyblockexp.ezlifesteal.storage.StorageException;
import com.skyblockexp.ezlifesteal.storage.repository.ProfileRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;

public class LifestealManager {
    private record ProfileSaveSnapshot(UUID uniqueId, double hearts, long revision) {
    }

    private final EzLifestealPlugin plugin;

    private final ProfileRepository profileRepository;

    private final HealthAttributeResolver healthAttributeResolver;

    private final Map<UUID, LifestealProfile> profiles = new ConcurrentHashMap<>();


    private final double defaultHearts;

    private final double minHearts;

    private final double maxHearts;

    private final boolean applyHealthScale;

    private final double healthScale;


    public LifestealManager(EzLifestealPlugin plugin,
                            ProfileRepository profileRepository,
                            HealthAttributeResolver healthAttributeResolver,
                            double defaultHearts,
                            double minHearts,
                            double maxHearts,
                            boolean applyHealthScale,
                            double healthScale) {
        this.plugin = plugin;
        this.profileRepository = profileRepository;
        this.healthAttributeResolver = healthAttributeResolver;
        this.defaultHearts = defaultHearts;
        this.minHearts = minHearts;
        this.maxHearts = maxHearts;
        this.applyHealthScale = applyHealthScale;
        this.healthScale = healthScale;
    }

    public CompletableFuture<LifestealProfile> loadProfileAsync(UUID uniqueId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                final Optional<LifestealProfile> loaded = profileRepository.loadProfile(uniqueId);
                final double rawHearts = loaded.map(LifestealProfile::getHearts).orElse(defaultHearts);
                final double heartsFromStorage = HeartValueSanitizer.sanitize(rawHearts, minHearts, defaultHearts,
                        maxHearts);
                if (!Double.isFinite(rawHearts) || Double.compare(rawHearts, heartsFromStorage) != 0) {
                    final String backend =
                            profileRepository == null ? "unknown" : profileRepository.getClass().getSimpleName();
                    plugin.getLogger().warning("Invalid hearts value for UUID " + uniqueId + " from backend " + backend
                            + "; raw=" + rawHearts + ", sanitized=" + heartsFromStorage + '.');
                }
                return profiles.compute(uniqueId, (id, existing) -> {
                    if (existing != null) {
                        if (existing.isDirty()) {
                            return existing;
                        }
                        existing.overwriteHeartsFromStorage(heartsFromStorage);
                        return existing;
                    }
                    final LifestealProfile profile = new LifestealProfile(id, heartsFromStorage);
                    profile.overwriteHeartsFromStorage(heartsFromStorage);
                    return profile;
                });
            }
            catch (StorageException exception) {
                throw new CompletionException(exception);
            }
        }, plugin.getStorageExecutor());
    }

    public CompletableFuture<List<LifestealProfile>> loadTopProfilesAsync(int limit) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return profileRepository.loadTopProfiles(limit).stream()
                        .map(profile -> new LifestealProfile(profile.getUniqueId(), HeartValueSanitizer
                                .sanitize(profile.getHearts(), minHearts, defaultHearts, maxHearts)))
                        .collect(Collectors.toList());
            }
            catch (StorageException exception) {
                throw new CompletionException(exception);
            }
        }, plugin.getStorageExecutor());
    }

    public CompletableFuture<Void> saveProfileAsync(LifestealProfile profile) {
        final ProfileSaveSnapshot snapshot = captureSaveSnapshot(profile);
        return CompletableFuture.runAsync(() -> {
            try {
                profileRepository.saveProfile(new LifestealProfile(snapshot.uniqueId(), snapshot.hearts()));
                profile.markPersisted(snapshot.revision());
            }
            catch (StorageException exception) {
                throw new CompletionException(exception);
            }
        }, plugin.getStorageExecutor());
    }

    private ProfileSaveSnapshot captureSaveSnapshot(LifestealProfile profile) {
        return new ProfileSaveSnapshot(profile.getUniqueId(), profile.getHearts(), profile.getRevision());
    }

    public Optional<LifestealProfile> getLoadedProfile(UUID uniqueId) {
        return Optional.ofNullable(profiles.get(uniqueId));
    }

    /**
     * Returns the cached profile. A miss reads storage on the calling thread, which only happens when the
     * join-time load has not finished or failed; a default profile would overwrite the stored hearts on save.
     *
     * @throws IllegalStateException when storage cannot be read, so that nothing is saved over it
     */
    public LifestealProfile getOrCreateProfile(UUID uniqueId) {
        return profiles.computeIfAbsent(uniqueId, this::readProfile);
    }

    private LifestealProfile readProfile(UUID uniqueId) {
        try {
            final Optional<LifestealProfile> stored = profileRepository == null
                    ? Optional.empty() : profileRepository.loadProfile(uniqueId);
            final double hearts = stored == null || stored.isEmpty() ? defaultHearts : HeartValueSanitizer
                    .sanitize(stored.get().getHearts(), minHearts, defaultHearts, maxHearts);
            return new LifestealProfile(uniqueId, hearts);
        }
        catch (StorageException exception) {
            throw new IllegalStateException("Cannot read the stored hearts of " + uniqueId, exception);
        }
    }

    /** Retains online profiles across a configuration reload and applies the new bounds. */
    public void inheritLoadedProfiles(LifestealManager previousManager) {
        previousManager.getLoadedProfilesSnapshot().forEach(profile -> {
            final double current = profile.getHearts();
            final double adjusted = HeartValueSanitizer.sanitize(current, minHearts, defaultHearts, maxHearts);
            if (Double.compare(current, adjusted) != 0) {
                profile.setHearts(adjusted);
            }
            profiles.put(profile.getUniqueId(), profile);
        });
    }

    /** Returns the currently loaded profiles without exposing the manager's map. */
    public List<LifestealProfile> getLoadedProfilesSnapshot() {
        return List.copyOf(profiles.values());
    }

    public void applyHearts(Player player, LifestealProfile profile) {
        final double maxHealth = Math.max(2.0, Math.min(maxHearts * 2.0, profile.getHearts() * 2.0));
        final Attribute resolvedAttribute = healthAttributeResolver.resolveMaxHealthAttribute();
        var attribute = player.getAttribute(resolvedAttribute);
        if (attribute == null) {
            final Attribute fallbackAttribute = resolveAttributeByFieldName("MAX_HEALTH");
            if (fallbackAttribute != null && fallbackAttribute != resolvedAttribute) {
                attribute = player.getAttribute(fallbackAttribute);
            }
        }
        if (attribute != null) {
            attribute.setBaseValue(maxHealth);
        }
        if (player.getHealth() > maxHealth) {
            player.setHealth(maxHealth);
        }
        if (applyHealthScale && healthScale > 0) {
            player.setHealthScaled(true);
            player.setHealthScale(healthScale);
        }
        else {
            player.setHealthScaled(false);
        }
    }

    private Attribute resolveAttributeByFieldName(String fieldName) {
        try {
            final Object value = Attribute.class.getField(fieldName).get(null);
            if (value instanceof Attribute attribute) {
                return attribute;
            }
        }
        catch (Throwable ignored) {
        }
        return null;
    }

    public double getDefaultHearts() {
        return defaultHearts;
    }

    public double getMinHearts() {
        return minHearts;
    }

    public double getMaxHearts() {
        return maxHearts;
    }

    public CompletableFuture<Void> resetAllHeartsAsync() {
        return CompletableFuture.runAsync(() -> {
            try {
                profileRepository.resetAll(defaultHearts);
                profiles.values().forEach(profile -> profile.setHearts(defaultHearts));
                clearBounties();
            }
            catch (StorageException exception) {
                throw new CompletionException(exception);
            }
        }, plugin.getStorageExecutor());
    }

    /** Escrowed hearts would otherwise survive a full reset. */
    private void clearBounties() {
        final var accessor = plugin.getPluginAccessor();
        if (accessor != null && accessor.getBountyService() != null) {
            accessor.getBountyService().clearAll();
        }
    }

    public EzLifestealPlugin getPlugin() {
        return plugin;
    }

    public void saveAllSync() {
        final Collection<LifestealProfile> snapshot = profiles.values();
        try {
            if (profileRepository == null) {
                return;
            }
            profileRepository.saveProfiles(snapshot);
        }
        catch (StorageException exception) {
            plugin.getLogger().severe("Failed to save profiles: " + exception.getMessage());
        }
    }

    /** Drops a profile that has nothing left to write. */
    public void unloadIfClean(UUID uniqueId) {
        profiles.computeIfPresent(uniqueId, (id, profile) -> profile.isDirty() ? profile : null);
    }

    public void unload(UUID uniqueId) {
        profiles.remove(uniqueId);
    }
}
