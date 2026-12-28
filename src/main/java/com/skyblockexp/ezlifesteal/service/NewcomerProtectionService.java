package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.config.NewcomerProtectionSettings;
import org.bukkit.NamespacedKey;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Decides whether a player is still a protected newcomer.
 *
 * <p>Protection is measured with the server's own playtime statistic, so it needs no storage of its own and only
 * counts time actually spent online. Ending it early is remembered on the player.</p>
 */
public class NewcomerProtectionService {
    private static final long TICKS_PER_SECOND = 20L;

    private final NamespacedKey endedKey;

    private final Set<UUID> seenProtected = ConcurrentHashMap.newKeySet();

    private volatile NewcomerProtectionSettings settings = NewcomerProtectionSettings.disabled();

    public NewcomerProtectionService(NamespacedKey endedKey) {
        this.endedKey = endedKey;
    }

    public void updateSettings(NewcomerProtectionSettings newSettings) {
        this.settings = newSettings;
    }

    public NewcomerProtectionSettings getSettings() {
        return settings;
    }

    /** True once, when a player previously seen protected has run out of protected playtime. */
    public boolean pollExpired(Player player) {
        if (isProtected(player)) {
            seenProtected.add(player.getUniqueId());
            return false;
        }
        return seenProtected.remove(player.getUniqueId()) && settings.enabled()
                && !player.getPersistentDataContainer().has(endedKey, PersistentDataType.BYTE);
    }

    public boolean isProtected(Player player) {
        return remainingSeconds(player) > 0L;
    }

    /** Seconds of playtime left under protection, or zero when the player is not protected. */
    public long remainingSeconds(Player player) {
        final NewcomerProtectionSettings current = settings;
        if (!current.enabled() || player.getPersistentDataContainer().has(endedKey, PersistentDataType.BYTE)) {
            return 0L;
        }
        final long durationTicks = current.durationMinutes() * 60L * TICKS_PER_SECOND;
        final long remainingTicks = durationTicks - player.getStatistic(Statistic.PLAY_ONE_MINUTE);
        return Math.max(0L, (remainingTicks + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND);
    }

    /** Permanently ends protection for this player. */
    public void endProtection(Player player) {
        player.getPersistentDataContainer().set(endedKey, PersistentDataType.BYTE, (byte) 1);
    }
}
