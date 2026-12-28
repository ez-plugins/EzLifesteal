package com.skyblockexp.ezlifesteal.integration;

import com.skyblockexp.ezcountdown.api.EzCountdownApi;
import com.skyblockexp.ezcountdown.api.model.CountdownBuilder;
import com.skyblockexp.ezcountdown.api.model.CountdownType;
import com.skyblockexp.ezcountdown.display.DisplayType;
import com.skyblockexp.ezlifesteal.config.BloodMoonCountdownSettings;
import java.time.Duration;
import java.util.EnumSet;
import java.util.Locale;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.plugin.RegisteredServiceProvider;

/**
 * EzCountdown-backed Blood Moon timers. Only load this class when EzCountdown is enabled.
 */
public final class EzCountdownBloodMoonHook implements BloodMoonCountdownProvider {

    private final Logger logger;

    public EzCountdownBloodMoonHook(Logger logger) {
        this.logger = logger;
    }

    @Override
    public boolean start(String name, long seconds, String message, BloodMoonCountdownSettings.Display display) {
        final EzCountdownApi api = resolveApi();
        if (api == null) {
            return false;
        }
        try {
            final EnumSet<DisplayType> types = EnumSet.noneOf(DisplayType.class);
            for (String type : display.displayTypes()) {
                final DisplayType parsed = parse(DisplayType.class, type, null);
                if (parsed != null) {
                    types.add(parsed);
                }
            }
            final CountdownBuilder builder = CountdownBuilder.builder(name)
                    .type(CountdownType.DURATION)
                    .displayTypes(types.isEmpty() ? EnumSet.of(DisplayType.BOSS_BAR) : types)
                    .duration(Duration.ofSeconds(seconds))
                    .formatMessage(message)
                    .bossBarColor(parse(BarColor.class, display.bossBarColor(), BarColor.RED))
                    .bossBarStyle(parse(BarStyle.class, display.bossBarStyle(), BarStyle.SOLID))
                    .updateIntervalSeconds(display.updateIntervalSeconds())
                    .ephemeral(true);
            if (!display.visibilityPermission().isBlank()) {
                builder.visibilityPermission(display.visibilityPermission());
            }
            api.deleteCountdown(name);
            api.createCountdown(builder.build());
            return api.startCountdown(name);
        }
        catch (Exception exception) {
            logger.warning("Failed to start EzCountdown '" + name + "': " + exception.getMessage());
            return false;
        }
    }

    @Override
    public void cancel(String name) {
        final EzCountdownApi api = resolveApi();
        if (api == null) {
            return;
        }
        try {
            api.deleteCountdown(name);
        }
        catch (Exception exception) {
            logger.warning("Failed to cancel EzCountdown '" + name + "': " + exception.getMessage());
        }
    }

    private EzCountdownApi resolveApi() {
        final RegisteredServiceProvider<EzCountdownApi> provider =
                Bukkit.getServicesManager().getRegistration(EzCountdownApi.class);
        return provider == null ? null : provider.getProvider();
    }

    private <E extends Enum<E>> E parse(Class<E> type, String raw, E fallback) {
        try {
            return Enum.valueOf(type, raw.trim().toUpperCase(Locale.ROOT));
        }
        catch (IllegalArgumentException exception) {
            logger.warning("Unknown Blood Moon countdown value '" + raw + "' for " + type.getSimpleName() + ".");
            return fallback;
        }
    }
}
