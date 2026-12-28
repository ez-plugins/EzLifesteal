package com.skyblockexp.ezlifesteal.config;

import org.bukkit.configuration.ConfigurationSection;

/**
 * A sound named by its Minecraft key, such as {@code entity.wither.spawn}. An empty key plays nothing.
 */
public record SoundCue(String key, float volume, float pitch) {

    public static final SoundCue NONE = new SoundCue("", 1.0F, 1.0F);

    /** Reads {@code sound}, {@code volume} and {@code pitch} from a section, keeping the fallback's values. */
    static SoundCue from(ConfigurationSection section, SoundCue fallback) {
        return new SoundCue(
                section.getString("sound", fallback.key()),
                (float) section.getDouble("volume", fallback.volume()),
                (float) section.getDouble("pitch", fallback.pitch()));
    }

    public boolean isSilent() {
        return key == null || key.isBlank();
    }
}
