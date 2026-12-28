package com.skyblockexp.ezlifesteal.config;

import org.bukkit.configuration.ConfigurationSection;

/**
 * Contents of {@code bounty.yml}.
 *
 * @param enabled           whether new bounties can be placed
 * @param minHearts         smallest amount a single placement may add
 * @param maxHearts         largest total bounty on one player
 * @param keepHearts        hearts a placer must still have afterwards
 * @param cooldownSeconds   wait between two placements by the same player
 * @param listSize          entries shown by the bounty list
 * @param protectNewcomers  refuse bounties on protected newcomers
 * @param announcePlaced    broadcast new bounties to everyone
 * @param announceClaimed   broadcast claimed bounties to everyone
 * @param lightningOnClaim  show a harmless lightning strike where the target died
 * @param placedSound       played to everyone when a bounty is placed
 * @param claimedSound      played to everyone when a bounty is claimed
 */
public record BountySettings(boolean enabled, double minHearts, double maxHearts, double keepHearts,
        int cooldownSeconds, int listSize, boolean protectNewcomers, boolean announcePlaced, boolean announceClaimed,
        boolean lightningOnClaim, SoundCue placedSound, SoundCue claimedSound) {

    public static BountySettings disabled() {
        return new BountySettings(false, 1.0D, 20.0D, 1.0D, 0, 10, true, true, true, true,
                new SoundCue("block.note_block.bell", 1.0F, 0.6F),
                new SoundCue("ui.toast.challenge_complete", 1.0F, 1.0F));
    }

    /** Reads the file, falling back to disabled when it is absent. */
    public static BountySettings from(ConfigurationSection config) {
        final BountySettings fallback = disabled();
        if (config == null) {
            return fallback;
        }
        final double min = Math.max(0.5D, config.getDouble("min-hearts", fallback.minHearts()));
        return new BountySettings(
                config.getBoolean("enabled", false),
                min,
                Math.max(min, config.getDouble("max-hearts", fallback.maxHearts())),
                ConfigValues.atLeast(config.getDouble("keep-hearts", 1.0D), 0.5D, fallback.keepHearts()),
                Math.max(0, config.getInt("cooldown-seconds", fallback.cooldownSeconds())),
                Math.max(1, config.getInt("list-size", fallback.listSize())),
                config.getBoolean("protect-newcomers", true),
                config.getBoolean("announce.placed", true),
                config.getBoolean("announce.claimed", true),
                config.getBoolean("effects.lightning-on-claim", true),
                SoundCue.from(ConfigValues.section(config, "effects.placed-sound"), fallback.placedSound()),
                SoundCue.from(ConfigValues.section(config, "effects.claimed-sound"), fallback.claimedSound()));
    }
}
