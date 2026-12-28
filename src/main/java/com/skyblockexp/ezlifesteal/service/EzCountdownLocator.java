package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.integration.BloodMoonCountdownProvider;
import com.skyblockexp.ezlifesteal.integration.EzCountdownBloodMoonHook;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import java.util.function.Supplier;
import org.bukkit.Bukkit;

/**
 * Creates the EzCountdown hook only when EzCountdown is enabled, so its classes are never loaded without it.
 */
class EzCountdownLocator implements Supplier<BloodMoonCountdownProvider> {

    private final PluginAccessor plugin;

    private boolean warned;

    EzCountdownLocator(PluginAccessor plugin) {
        this.plugin = plugin;
    }

    @Override
    public BloodMoonCountdownProvider get() {
        if (Bukkit.getPluginManager().isPluginEnabled("EzCountdown")) {
            try {
                return new EzCountdownBloodMoonHook(plugin.getLogger());
            }
            catch (LinkageError error) {
                plugin.getLogger().warning("EzCountdown is installed but incompatible: " + error.getMessage());
                return null;
            }
        }
        if (!warned) {
            warned = true;
            plugin.getLogger().warning("blood-moon.yml enables ezcountdown, but EzCountdown is not enabled.");
        }
        return null;
    }
}
