package com.skyblockexp.ezlifesteal.config;

/**
 * The {@code transfer} section of lifesteal-core.yml. Transfers move hearts between accounts on request, so
 * they stay off until a server owner switches them on.
 *
 * @param enabled            whether players may use {@code /lifesteal transfer}
 * @param cooldownSeconds    wait between two transfers by the same player
 * @param maxAmount          most hearts per transfer; zero means unlimited
 * @param minPlaytimeMinutes playtime a sender needs, which stops fresh alt accounts feeding a main account
 */
public record TransferSettings(boolean enabled, int cooldownSeconds, double maxAmount, int minPlaytimeMinutes) {

    private static final int DEFAULT_COOLDOWN_SECONDS = 60;

    private static final double DEFAULT_MAX_AMOUNT = 5.0D;

    private static final int DEFAULT_MIN_PLAYTIME_MINUTES = 60;

    public static TransferSettings load(LifestealConfigAdapter adapter) {
        if (adapter == null) {
            return new TransferSettings(false, DEFAULT_COOLDOWN_SECONDS, DEFAULT_MAX_AMOUNT,
                    DEFAULT_MIN_PLAYTIME_MINUTES);
        }
        return new TransferSettings(
                adapter.getBoolean("transfer.enabled", false),
                Math.max(0, adapter.getInt("transfer.cooldown-seconds", DEFAULT_COOLDOWN_SECONDS)),
                Math.max(0.0D, adapter.getDouble("transfer.max-amount", DEFAULT_MAX_AMOUNT)),
                Math.max(0, adapter.getInt("transfer.min-playtime-minutes", DEFAULT_MIN_PLAYTIME_MINUTES)));
    }
}
