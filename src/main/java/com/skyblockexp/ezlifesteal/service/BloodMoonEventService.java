package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.config.BloodMoonSettings;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.util.NumberFormatUtil;
import com.skyblockexp.ezlifesteal.util.SchedulerAdapter;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Runs a Blood Moon from start to finish: ties the schedule to the presentation, atmosphere, leaderboard and
 * prizes.
 */
public class BloodMoonEventService {

    private final PluginAccessor plugin;

    private final BloodMoonService bloodMoon;

    private final BloodMoonScoreboard scoreboard;

    private final BloodMoonPresenter presenter;

    private final BloodMoonAtmosphere atmosphere;

    private final BloodMoonRewardService rewards;

    private final BloodMoonCountdownSync countdowns;

    public BloodMoonEventService(PluginAccessor plugin, BloodMoonService bloodMoon) {
        this(plugin, bloodMoon, new BloodMoonScoreboard(), new BloodMoonPresenter(plugin, bloodMoon),
                new BloodMoonAtmosphere(plugin), new BloodMoonRewardService(plugin),
                new BloodMoonCountdownSync(bloodMoon, new EzCountdownLocator(plugin), System::currentTimeMillis));
    }

    public BloodMoonEventService(PluginAccessor plugin, BloodMoonService bloodMoon, BloodMoonScoreboard scoreboard,
            BloodMoonPresenter presenter, BloodMoonAtmosphere atmosphere, BloodMoonRewardService rewards,
            BloodMoonCountdownSync countdowns) {
        this.countdowns = countdowns;
        this.plugin = plugin;
        this.bloodMoon = bloodMoon;
        this.scoreboard = scoreboard;
        this.presenter = presenter;
        this.atmosphere = atmosphere;
        this.rewards = rewards;
    }

    /** Call once per second from the global tick thread. */
    public void tick() {
        switch (bloodMoon.tick(Bukkit.getOnlinePlayers().size())) {
            case WARNING -> presenter.warning();
            case STARTED -> begin();
            case ENDED -> finish();
            default -> {
            }
        }
        if (bloodMoon.isActive()) {
            atmosphere.apply(bloodMoon.getSettings());
        }
        else {
            atmosphere.restore();
        }
        refreshTimers();
    }

    public boolean start(int durationMinutes) {
        if (!bloodMoon.start(durationMinutes)) {
            return false;
        }
        begin();
        return true;
    }

    public boolean stop() {
        if (!bloodMoon.stop()) {
            return false;
        }
        finish();
        SchedulerAdapter.run(plugin.getPlugin(), () -> {
            atmosphere.restore();
            refreshTimers();
        });
        return true;
    }

    /** Counts a PvP kill that cost hearts. Call on the victim's thread. */
    public void recordKill(Player killer, Player victim, double heartsTaken) {
        if (!bloodMoon.isActiveIn(victim.getWorld().getName())) {
            return;
        }
        final boolean firstBlood = scoreboard.record(killer.getUniqueId(), killer.getName(), victim.getUniqueId(),
                heartsTaken, bloodMoon.getSettings().rewards().uniqueVictimsOnly());
        presenter.kill(killer, victim, scoreboard.kills(killer.getUniqueId()), firstBlood);
    }

    public void sendRanking(org.bukkit.command.CommandSender sender) {
        presenter.sendRanking(sender, scoreboard.ranking(), bloodMoon.getSettings().rewards().leaderboardSize());
    }

    /** Puts the worlds back without announcing or paying anything; used when the plugin stops. */
    public void shutdown() {
        presenter.removeBossBar();
        countdowns.clear();
        try {
            atmosphere.restore();
        }
        catch (RuntimeException exception) {
            // A server that refuses world changes while disabling must not stop the rest of the shutdown.
            plugin.getLogger().warning("Could not restore the world after a Blood Moon: " + exception.getMessage());
        }
    }

    private void refreshTimers() {
        if (countdowns.sync()) {
            presenter.removeBossBar();
        }
        else {
            presenter.refreshBossBar();
        }
    }

    private void begin() {
        scoreboard.reset();
        presenter.started();
        rewards.runCommands(bloodMoon.getSettings().startCommands(), commandPlaceholders());
    }

    private void finish() {
        final BloodMoonSettings settings = bloodMoon.getSettings();
        final List<BloodMoonScoreboard.Entry> ranking = scoreboard.ranking();
        presenter.ended(ranking);
        rewards.reward(settings.rewards(), ranking);
        rewards.runCommands(settings.endCommands(), commandPlaceholders());
    }

    private Map<String, String> commandPlaceholders() {
        return Map.of("multiplier", NumberFormatUtil.formatDouble(bloodMoon.getSettings().gainMultiplier()));
    }
}
