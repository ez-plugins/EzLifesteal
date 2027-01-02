package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.compat.AdapterSupport;
import com.skyblockexp.ezlifesteal.config.TransferSettings;
import com.skyblockexp.ezlifesteal.model.LifestealProfile;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import java.util.Optional;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;

/**
 * Moves hearts from one online player to another. A transfer either moves the full amount or nothing.
 */
public class TransferService {

    public enum Status {
        SUCCESS, DISABLED, WORLD_DISABLED, INVALID_AMOUNT, NOT_ONLINE, SELF, PLAYTIME, IN_COMBAT, PROTECTED,
        COOLDOWN, ABOVE_LIMIT, PROFILE_UNAVAILABLE, INSUFFICIENT_HEARTS, RECIPIENT_FULL
    }

    /**
     * @param senderHearts the sender's hearts after a successful transfer
     * @param secondsLeft  remaining cooldown when the status is {@link Status#COOLDOWN}
     */
    public record Result(Status status, TransferSettings settings, double senderHearts, long secondsLeft) {
    }

    private static final long TICKS_PER_MINUTE = 1200L;

    private final PluginAccessor plugin;

    private final TransferCooldowns cooldowns;

    public TransferService(PluginAccessor plugin, TransferCooldowns cooldowns) {
        this.plugin = plugin;
        this.cooldowns = cooldowns;
    }

    /**
     * @param target the online recipient, or {@code null} when no such player is online
     */
    public synchronized Result transfer(Player sender, Player target, double amount) {
        final TransferSettings settings = TransferSettings.load(plugin.getLifestealConfigAdapter());
        final Status refusal = refusal(sender, target, amount, settings);
        if (refusal != null) {
            final long secondsLeft = refusal == Status.COOLDOWN
                    ? cooldowns.secondsLeft(sender.getUniqueId(), settings.cooldownSeconds()) : 0L;
            return new Result(refusal, settings, 0.0D, secondsLeft);
        }
        return move(sender, target, amount, settings);
    }

    private Status refusal(Player sender, Player target, double amount, TransferSettings settings) {
        if (!settings.enabled()) {
            return Status.DISABLED;
        }
        // Half hearts are the smallest unit a health bar can show.
        if (!Double.isFinite(amount) || amount <= 0.0D || amount * 2.0D != Math.rint(amount * 2.0D)) {
            return Status.INVALID_AMOUNT;
        }
        if (target == null) {
            return Status.NOT_ONLINE;
        }
        if (target.getUniqueId().equals(sender.getUniqueId())) {
            return Status.SELF;
        }
        if (!isActiveIn(sender) || !isActiveIn(target)) {
            return Status.WORLD_DISABLED;
        }
        if (sender.getStatistic(Statistic.PLAY_ONE_MINUTE)
                < settings.minPlaytimeMinutes() * TICKS_PER_MINUTE) {
            return Status.PLAYTIME;
        }
        final CombatTagService combat = plugin.getCombatTagService();
        if (combat != null && (combat.isInCombat(sender.getUniqueId()) || combat.isInCombat(target.getUniqueId()))) {
            return Status.IN_COMBAT;
        }
        final NewcomerProtectionService protection = plugin.getNewcomerProtectionService();
        if (protection != null && (protection.isProtected(sender) || protection.isProtected(target))) {
            return Status.PROTECTED;
        }
        if (cooldowns.secondsLeft(sender.getUniqueId(), settings.cooldownSeconds()) > 0L) {
            return Status.COOLDOWN;
        }
        if (settings.maxAmount() > 0.0D && amount > settings.maxAmount()) {
            return Status.ABOVE_LIMIT;
        }
        return null;
    }

    private Result move(Player sender, Player target, double amount, TransferSettings settings) {
        final LifestealManager manager = plugin.getLifestealManager();
        // Only loaded profiles: a default one created here could overwrite the stored hearts.
        final Optional<LifestealProfile> from = manager.getLoadedProfile(sender.getUniqueId());
        final Optional<LifestealProfile> to = manager.getLoadedProfile(target.getUniqueId());
        if (from.isEmpty() || to.isEmpty()) {
            return new Result(Status.PROFILE_UNAVAILABLE, settings, 0.0D, 0L);
        }
        if (from.get().getHearts() - amount < manager.getMinHearts()) {
            return new Result(Status.INSUFFICIENT_HEARTS, settings, 0.0D, 0L);
        }
        if (to.get().getHearts() + amount > manager.getMaxHearts()) {
            return new Result(Status.RECIPIENT_FULL, settings, 0.0D, 0L);
        }
        if (!from.get().tryRemoveHearts(amount, manager.getMinHearts())) {
            return new Result(Status.INSUFFICIENT_HEARTS, settings, 0.0D, 0L);
        }
        to.get().addHearts(amount, manager.getMaxHearts());
        cooldowns.record(sender.getUniqueId());
        persistAndShow(manager, sender, from.get());
        persistAndShow(manager, target, to.get());
        plugin.requestTopHologramUpdate();
        return new Result(Status.SUCCESS, settings, from.get().getHearts(), 0L);
    }

    private void persistAndShow(LifestealManager manager, Player player, LifestealProfile profile) {
        manager.saveProfileAsync(profile).whenComplete((unused, throwable) -> {
            if (throwable != null) {
                plugin.getLogger().severe("Failed to save " + player.getName() + " after a heart transfer: "
                        + throwable.getMessage());
            }
        });
        AdapterSupport.runForPlayer(plugin.getPlugin(), player, () -> {
            manager.applyHearts(player, profile);
            plugin.sendHeartStatus(player, profile.getHearts());
        });
    }

    private boolean isActiveIn(Player player) {
        return plugin.isGlobalLifestealEnabled() && plugin.isLifestealEnabledInWorld(player.getWorld().getName());
    }
}
