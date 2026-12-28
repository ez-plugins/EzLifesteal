package com.skyblockexp.ezlifesteal.config;

import org.bukkit.configuration.ConfigurationSection;

/**
 * Contents of {@code newcomer-protection.yml}.
 *
 * @param enabled               whether new players are protected
 * @param durationMinutes       playtime during which a player stays protected
 * @param blockAttacking        protected players cannot damage other players
 * @param blockBeingAttacked    protected players cannot be damaged by other players
 * @param preventHeartLoss      protected players keep their hearts when they die
 * @param allowOptOut           players may end their protection early
 * @param joinMessage           remind protected players when they join
 * @param expiryMessage         tell players when their protection runs out
 * @param noticeCooldownSeconds minimum time between two "attack blocked" messages
 */
public record NewcomerProtectionSettings(boolean enabled, int durationMinutes, boolean blockAttacking,
        boolean blockBeingAttacked, boolean preventHeartLoss, boolean allowOptOut, boolean joinMessage,
        boolean expiryMessage, int noticeCooldownSeconds) {

    private static final int DEFAULT_DURATION_MINUTES = 60;

    public static NewcomerProtectionSettings disabled() {
        return new NewcomerProtectionSettings(false, DEFAULT_DURATION_MINUTES, true, true, true, true, true, true, 3);
    }

    /** Reads the file, falling back to disabled when it is absent. */
    public static NewcomerProtectionSettings from(ConfigurationSection config) {
        if (config == null) {
            return disabled();
        }
        return new NewcomerProtectionSettings(
                config.getBoolean("enabled", false),
                Math.max(0, config.getInt("duration-minutes", DEFAULT_DURATION_MINUTES)),
                config.getBoolean("block-attacking", true),
                config.getBoolean("block-being-attacked", true),
                config.getBoolean("prevent-heart-loss", true),
                config.getBoolean("allow-opt-out", true),
                config.getBoolean("messages.on-join", true),
                config.getBoolean("messages.on-expiry", true),
                Math.max(0, config.getInt("messages.blocked-cooldown-seconds", 3)));
    }
}
