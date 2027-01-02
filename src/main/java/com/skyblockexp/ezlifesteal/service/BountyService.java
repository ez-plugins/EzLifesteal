package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.config.BountySettings;
import com.skyblockexp.ezlifesteal.model.Bounty;
import com.skyblockexp.ezlifesteal.model.LifestealProfile;
import com.skyblockexp.ezlifesteal.storage.StorageException;
import com.skyblockexp.ezlifesteal.storage.repository.BountyRepository;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Holds open bounties in memory and moves hearts into and out of them.
 *
 * <p>Hearts are never created here: placing takes them from the placer and claiming hands the same hearts to the
 * killer. Anything that does not fit under the killer's cap stays on the target.</p>
 */
public class BountyService {

    /** Outcome of a placement attempt. */
    public enum PlaceStatus {
        SUCCESS, DISABLED, UNAVAILABLE, SELF, BELOW_MINIMUM, ABOVE_MAXIMUM, INSUFFICIENT_HEARTS, ON_COOLDOWN
    }

    /**
     * @param status outcome of the attempt
     * @param total  bounty on the target afterwards
     */
    public record PlaceResult(PlaceStatus status, double total) {
    }

    private final BountyRepository repository;

    private final Supplier<? extends Executor> executor;

    private final Logger logger;

    private final Map<UUID, Bounty> bounties = new LinkedHashMap<>();

    private final LongSupplier clock;

    private final Map<UUID, Long> lastPlacements = new HashMap<>();

    private BountySettings settings = BountySettings.disabled();

    private boolean loaded;

    public BountyService(BountyRepository repository, Supplier<? extends Executor> executor, Logger logger) {
        this(repository, executor, logger, System::currentTimeMillis);
    }

    public BountyService(BountyRepository repository, Supplier<? extends Executor> executor, Logger logger,
            LongSupplier clock) {
        this.clock = clock;
        this.repository = repository;
        this.executor = executor;
        this.logger = logger;
    }

    /**
     * Reads stored bounties once. If that fails, bounties stay unavailable so the unreadable file is never
     * overwritten.
     */
    public synchronized void load() {
        if (loaded) {
            return;
        }
        try {
            repository.loadAll().forEach(bounty -> bounties.put(bounty.targetId(), bounty));
            loaded = true;
        }
        catch (StorageException exception) {
            logger.log(Level.SEVERE, "Bounties are disabled until the bounty file is fixed.", exception);
        }
    }

    public synchronized void updateSettings(BountySettings newSettings) {
        this.settings = newSettings;
    }

    public synchronized BountySettings getSettings() {
        return settings;
    }

    /**
     * Moves hearts from the placer onto the target's bounty.
     *
     * @param placer       the paying player's profile
     * @param target       the hunted player
     * @param targetName   name shown in listings
     * @param amount       hearts to add
     * @param heartsToKeep hearts the placer must still have afterwards
     */
    public synchronized PlaceResult place(LifestealProfile placer, UUID target, String targetName, double amount,
            double heartsToKeep) {
        final double current = bounties.containsKey(target) ? bounties.get(target).hearts() : 0.0D;
        final PlaceStatus refusal = refusalFor(placer, target, amount, heartsToKeep, current);
        if (refusal != null) {
            return new PlaceResult(refusal, current);
        }
        if (!placer.tryRemoveHearts(amount, heartsToKeep)) {
            return new PlaceResult(PlaceStatus.INSUFFICIENT_HEARTS, current);
        }
        lastPlacements.put(placer.getUniqueId(), clock.getAsLong());
        bounties.put(target, new Bounty(target, targetName, current + amount));
        persist();
        return new PlaceResult(PlaceStatus.SUCCESS, current + amount);
    }

    private PlaceStatus refusalFor(LifestealProfile placer, UUID target, double amount, double heartsToKeep,
            double current) {
        if (!settings.enabled()) {
            return PlaceStatus.DISABLED;
        }
        if (!loaded) {
            return PlaceStatus.UNAVAILABLE;
        }
        if (placer.getUniqueId().equals(target)) {
            return PlaceStatus.SELF;
        }
        if (cooldownSeconds(placer.getUniqueId()) > 0L) {
            return PlaceStatus.ON_COOLDOWN;
        }
        if (!Double.isFinite(amount) || amount < settings.minHearts()) {
            return PlaceStatus.BELOW_MINIMUM;
        }
        if (current + amount > settings.maxHearts()) {
            return PlaceStatus.ABOVE_MAXIMUM;
        }
        if (placer.getHearts() - amount < heartsToKeep) {
            return PlaceStatus.INSUFFICIENT_HEARTS;
        }
        return null;
    }

    /** Seconds before this player may place another bounty. */
    public synchronized long cooldownSeconds(UUID placer) {
        final Long last = lastPlacements.get(placer);
        if (last == null) {
            return 0L;
        }
        final long remaining = last + settings.cooldownSeconds() * 1000L - clock.getAsLong();
        return Math.max(0L, (remaining + 999L) / 1000L);
    }

    /**
     * Pays the target's bounty to the killer, up to the heart cap. Open bounties stay claimable after new
     * placements are disabled, so escrowed hearts are never stranded.
     *
     * @return hearts added to the killer
     */
    public synchronized double claim(LifestealProfile killer, UUID target, double maxHearts) {
        final Bounty bounty = bounties.get(target);
        if (bounty == null || killer.getUniqueId().equals(target)) {
            return 0.0D;
        }
        final double paid = Math.min(bounty.hearts(), Math.max(0.0D, maxHearts - killer.getHearts()));
        if (paid <= 0.0D) {
            return 0.0D;
        }
        killer.addHearts(paid, maxHearts);
        if (bounty.hearts() - paid > 0.0D) {
            bounties.put(target, new Bounty(target, bounty.targetName(), bounty.hearts() - paid));
        }
        else {
            bounties.remove(target);
        }
        persist();
        return paid;
    }

    public synchronized Optional<Bounty> getBounty(UUID target) {
        return Optional.ofNullable(bounties.get(target));
    }

    /** The largest bounties first. */
    public synchronized List<Bounty> top(int limit) {
        return bounties.values().stream()
                .sorted(Comparator.comparingDouble(Bounty::hearts).reversed())
                .limit(limit)
                .toList();
    }

    /** Drops every bounty without refunds; used when all hearts are reset. */
    public synchronized void clearAll() {
        if (!loaded || bounties.isEmpty()) {
            return;
        }
        bounties.clear();
        persist();
    }

    private void persist() {
        final List<Bounty> snapshot = List.copyOf(bounties.values());
        final Runnable save = () -> {
            try {
                repository.saveAll(snapshot);
            }
            catch (StorageException exception) {
                logger.log(Level.SEVERE, "Failed to save bounties.", exception);
            }
        };
        final Executor current = executor.get();
        if (current == null) {
            save.run();
            return;
        }
        try {
            current.execute(save);
        }
        catch (RejectedExecutionException exception) {
            save.run();
        }
    }
}
