package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.config.BloodMoonRewardSettings;
import com.skyblockexp.ezlifesteal.model.LifestealProfile;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.util.NumberFormatUtil;
import com.skyblockexp.ezlifesteal.util.PlayerTasks;
import com.skyblockexp.ezlifesteal.util.SchedulerAdapter;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Pays the leaderboard prizes and runs the configured event commands.
 */
public class BloodMoonRewardService {

    private final PluginAccessor plugin;

    public BloodMoonRewardService(PluginAccessor plugin) {
        this.plugin = plugin;
    }

    public void reward(BloodMoonRewardSettings settings, List<BloodMoonScoreboard.Entry> ranking) {
        if (!settings.enabled()) {
            return;
        }
        for (int index = 0; index < ranking.size(); index++) {
            final int rank = index + 1;
            final BloodMoonScoreboard.Entry entry = ranking.get(index);
            final BloodMoonRewardSettings.Place place = settings.places().get(rank);
            if (place == null || entry.kills() < settings.minKills()) {
                continue;
            }
            runCommands(place.commands(), Map.of("player", entry.name(), "rank", Integer.toString(rank),
                    "kills", Integer.toString(entry.kills()),
                    "hearts", NumberFormatUtil.formatDouble(place.hearts())));
            if (place.hearts() > 0.0D) {
                grantHearts(entry, rank, place.hearts());
            }
        }
    }

    /** Runs each command from the console, replacing {@code %name%} placeholders. */
    public void runCommands(List<String> commands, Map<String, String> placeholders) {
        for (String raw : commands) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            String command = raw;
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                command = command.replace("%" + entry.getKey() + "%", entry.getValue());
            }
            final String resolved = command;
            SchedulerAdapter.run(plugin.getPlugin(),
                    () -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), resolved));
        }
    }

    private void grantHearts(BloodMoonScoreboard.Entry entry, int rank, double hearts) {
        final LifestealManager manager = plugin.getLifestealManager();
        manager.loadProfileAsync(entry.playerId())
                .thenCompose(profile -> {
                    profile.addHearts(hearts, manager.getMaxHearts());
                    return manager.saveProfileAsync(profile).thenApply(unused -> profile);
                })
                .whenComplete((profile, throwable) -> {
                    if (throwable != null) {
                        plugin.getLogger().severe("Failed to pay the Blood Moon prize to " + entry.name()
                                + ": " + throwable.getMessage());
                        return;
                    }
                    SchedulerAdapter.run(plugin.getPlugin(), () -> apply(manager, profile, rank, hearts));
                });
    }

    private void apply(LifestealManager manager, LifestealProfile profile, int rank, double hearts) {
        final Player player = Bukkit.getPlayer(profile.getUniqueId());
        if (player == null) {
            manager.unload(profile.getUniqueId());
            return;
        }
        PlayerTasks.run(plugin.getPlugin(), player, () -> {
            manager.applyHearts(player, profile);
            plugin.sendHeartStatus(player, profile.getHearts());
            plugin.getMessageService().sendMessage(player, "bloodmoon-reward", Map.of(
                    "rank", Integer.toString(rank), "hearts", NumberFormatUtil.formatDouble(hearts)));
        });
        plugin.requestTopHologramUpdate();
    }
}
