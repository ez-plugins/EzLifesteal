package com.skyblockexp.ezlifesteal.config;

import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.configuration.ConfigurationSection;

/**
 * What players see and hear during a Blood Moon.
 */
public record BloodMoonPresentation(boolean chat, boolean titles, int titleFadeInTicks, int titleStayTicks,
        int titleFadeOutTicks, boolean bossBar, BarColor bossBarColor, BarStyle bossBarStyle,
        int bossBarFlashSeconds, boolean killBroadcast, boolean killLightning, boolean startLightning,
        SoundCue warningSound, SoundCue startSound, SoundCue endSound, SoundCue killSound) {

    public static BloodMoonPresentation defaults() {
        return new BloodMoonPresentation(true, true, 10, 60, 20, true, BarColor.RED, BarStyle.SEGMENTED_10, 30,
                true, true, true,
                new SoundCue("block.bell.use", 1.0F, 0.5F),
                new SoundCue("entity.wither.spawn", 0.7F, 0.8F),
                new SoundCue("block.beacon.deactivate", 1.0F, 0.8F),
                new SoundCue("entity.lightning_bolt.thunder", 0.6F, 1.0F));
    }

    static BloodMoonPresentation from(ConfigurationSection config) {
        final BloodMoonPresentation fallback = defaults();
        return new BloodMoonPresentation(
                config.getBoolean("chat", true),
                config.getBoolean("titles.enabled", true),
                Math.max(0, config.getInt("titles.fade-in-ticks", fallback.titleFadeInTicks())),
                Math.max(0, config.getInt("titles.stay-ticks", fallback.titleStayTicks())),
                Math.max(0, config.getInt("titles.fade-out-ticks", fallback.titleFadeOutTicks())),
                config.getBoolean("boss-bar.enabled", true),
                ConfigValues.enumValue(BarColor.class, config.getString("boss-bar.color"), fallback.bossBarColor()),
                ConfigValues.enumValue(BarStyle.class, config.getString("boss-bar.style"), fallback.bossBarStyle()),
                Math.max(0, config.getInt("boss-bar.flash-last-seconds", fallback.bossBarFlashSeconds())),
                config.getBoolean("kills.broadcast", true),
                config.getBoolean("kills.lightning", true),
                config.getBoolean("lightning-on-start", true),
                SoundCue.from(ConfigValues.section(config, "sounds.warning"), fallback.warningSound()),
                SoundCue.from(ConfigValues.section(config, "sounds.start"), fallback.startSound()),
                SoundCue.from(ConfigValues.section(config, "sounds.end"), fallback.endSound()),
                SoundCue.from(ConfigValues.section(config, "sounds.kill"), fallback.killSound()));
    }
}
