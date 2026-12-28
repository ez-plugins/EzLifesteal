package com.skyblockexp.ezlifesteal.runtime;

import com.skyblockexp.ezlifesteal.config.BloodMoonSettings;
import com.skyblockexp.ezlifesteal.config.BountySettings;
import com.skyblockexp.ezlifesteal.config.ConfigLoader;
import com.skyblockexp.ezlifesteal.config.NewcomerProtectionSettings;
import com.skyblockexp.ezlifesteal.listener.BloodMoonMobListener;
import com.skyblockexp.ezlifesteal.listener.NewcomerProtectionListener;
import com.skyblockexp.ezlifesteal.service.BloodMoonEventService;
import com.skyblockexp.ezlifesteal.service.BloodMoonService;
import com.skyblockexp.ezlifesteal.service.BountyService;
import com.skyblockexp.ezlifesteal.service.NewcomerProtectionService;
import com.skyblockexp.ezlifesteal.storage.yaml.YamlBountyRepository;
import com.skyblockexp.ezlifesteal.util.PlayerTasks;
import com.skyblockexp.ezlifesteal.util.SchedulerAdapter;
import java.io.File;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Owns newcomer protection, bounties and Blood Moon events. The services live as long as the plugin, so a reload
 * updates their settings without losing open bounties or a running event.
 */
public final class GrowthFeatureRuntimeService {
    private static final long TICK_PERIOD = 20L;

    private final JavaPlugin plugin;

    private final PluginAccessor accessor;

    private final NewcomerProtectionService protectionService;

    private final BountyService bountyService;

    private final BloodMoonService bloodMoonService = new BloodMoonService(System::currentTimeMillis);

    private final BloodMoonEventService bloodMoonEvents;

    private final ConfigLoader configLoader;

    private SchedulerAdapter.TaskHandle ticker;

    public GrowthFeatureRuntimeService(JavaPlugin plugin, PluginAccessor accessor,
            DefaultPluginRuntimeServices runtime) {
        this.plugin = plugin;
        this.accessor = accessor;
        this.protectionService = new NewcomerProtectionService(
                new NamespacedKey("ezlifesteal", "newcomer_protection_ended"));
        this.bountyService = new BountyService(
                new YamlBountyRepository(new File(plugin.getDataFolder(), "bounties.yml")),
                runtime::getStorageExecutor,
                plugin.getLogger());
        this.bloodMoonEvents = new BloodMoonEventService(accessor, bloodMoonService);
        this.configLoader = new ConfigLoader(plugin);
    }

    public void start() {
        bountyService.load();
        reload();
        final PluginManager pluginManager = plugin.getServer().getPluginManager();
        pluginManager.registerEvents(new NewcomerProtectionListener(accessor, protectionService), plugin);
        pluginManager.registerEvents(new BloodMoonMobListener(bloodMoonService), plugin);
        ticker = SchedulerAdapter.runTimer(plugin, this::tick, TICK_PERIOD, TICK_PERIOD);
    }

    /** Reads each feature's file, creating it from the plugin's copy when missing. */
    public void reload() {
        protectionService.updateSettings(
                NewcomerProtectionSettings.from(configLoader.load("newcomer-protection.yml")));
        bountyService.updateSettings(BountySettings.from(configLoader.load("bounty.yml")));
        bloodMoonService.updateSettings(BloodMoonSettings.from(configLoader.load("blood-moon.yml")));
    }

    public void stop() {
        if (ticker != null) {
            ticker.cancel();
            ticker = null;
        }
        bloodMoonEvents.shutdown();
    }

    private void tick() {
        bloodMoonEvents.tick();
        for (Player player : Bukkit.getOnlinePlayers()) {
            PlayerTasks.run(plugin, player, () -> notifyExpiry(player));
        }
    }

    private void notifyExpiry(Player player) {
        if (protectionService.pollExpired(player) && protectionService.getSettings().expiryMessage()) {
            accessor.getMessageService().sendMessage(player, "protection-expired");
        }
    }

    public NewcomerProtectionService getProtectionService() {
        return protectionService;
    }

    public BountyService getBountyService() {
        return bountyService;
    }

    public BloodMoonService getBloodMoonService() {
        return bloodMoonService;
    }

    public BloodMoonEventService getBloodMoonEventService() {
        return bloodMoonEvents;
    }
}
