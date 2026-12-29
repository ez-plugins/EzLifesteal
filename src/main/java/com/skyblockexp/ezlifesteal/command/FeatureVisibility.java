package com.skyblockexp.ezlifesteal.command;

import com.skyblockexp.ezlifesteal.config.TransferSettings;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;

/**
 * Hides subcommands of features the server owner has switched off.
 */
public final class FeatureVisibility {
    private FeatureVisibility() {
    }

    public static boolean isEnabled(String subcommand, PluginAccessor plugin) {
        if (plugin == null) {
            return true;
        }
        return switch (subcommand) {
            case "transfer" -> plugin.getLifestealConfigAdapter() == null || TransferSettings
                    .load(plugin.getLifestealConfigAdapter()).enabled();
            case "teambank" -> plugin.isTeamBankEnabled();
            case "protection" -> plugin.getNewcomerProtectionService() != null
                    && plugin.getNewcomerProtectionService().getSettings().enabled();
            case "bounty" -> plugin.getBountyService() != null && plugin.getBountyService().getSettings().enabled();
            default -> true;
        };
    }
}
