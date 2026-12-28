package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.config.BloodMoonPresentation;
import com.skyblockexp.ezlifesteal.config.SoundCue;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.util.DurationFormat;
import com.skyblockexp.ezlifesteal.util.NumberFormatUtil;
import com.skyblockexp.ezlifesteal.util.PlayerTasks;
import com.skyblockexp.ezlifesteal.util.SoundPlayer;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;

/**
 * Chat, titles, sounds and the boss bar of a Blood Moon.
 */
public class BloodMoonPresenter {

    private final PluginAccessor plugin;

    private final BloodMoonService bloodMoon;

    private BossBar bossBar;

    private boolean flash;

    public BloodMoonPresenter(PluginAccessor plugin, BloodMoonService bloodMoon) {
        this.plugin = plugin;
        this.bloodMoon = bloodMoon;
    }

    public void warning() {
        final Map<String, String> placeholders = Map.of("time",
                DurationFormat.format(bloodMoon.secondsUntilNext()));
        announce("bloodmoon-warning", "bloodmoon-title-warning", placeholders, style().warningSound());
    }

    public void started() {
        announce("bloodmoon-started", "bloodmoon-title-start", eventPlaceholders(), style().startSound());
        if (style().startLightning()) {
            forEachInEvent(player -> player.getWorld().strikeLightningEffect(player.getLocation()));
        }
    }

    public void ended(List<BloodMoonScoreboard.Entry> ranking) {
        announce("bloodmoon-ended", "bloodmoon-title-end", Map.of(), style().endSound());
        final int size = bloodMoon.getSettings().rewards().leaderboardSize();
        if (bloodMoon.getSettings().rewards().enabled() && !ranking.isEmpty()) {
            forEach(player -> sendRanking(player, ranking, size));
        }
    }

    public void sendRanking(org.bukkit.command.CommandSender sender, List<BloodMoonScoreboard.Entry> ranking,
            int size) {
        if (ranking.isEmpty()) {
            plugin.getMessageService().sendMessage(sender, "bloodmoon-top-empty");
            return;
        }
        plugin.getMessageService().sendMessage(sender, "bloodmoon-top-header");
        for (int index = 0; index < Math.min(size, ranking.size()); index++) {
            final BloodMoonScoreboard.Entry entry = ranking.get(index);
            plugin.getMessageService().sendMessage(sender, "bloodmoon-top-entry", Map.of(
                    "rank", Integer.toString(index + 1), "player", entry.name(),
                    "kills", Integer.toString(entry.kills()),
                    "hearts", NumberFormatUtil.formatDouble(entry.hearts())));
        }
    }

    /** Call on the victim's thread. */
    public void kill(Player killer, Player victim, int killCount, boolean firstBlood) {
        if (style().killLightning()) {
            victim.getWorld().strikeLightningEffect(victim.getLocation());
        }
        final Map<String, String> placeholders = Map.of("player", killer.getName(), "target", victim.getName(),
                "count", Integer.toString(killCount));
        final boolean broadcast = style().killBroadcast();
        final SoundCue sound = style().killSound();
        forEach(player -> {
            if (broadcast) {
                plugin.getMessageService()
                        .sendMessage(player, firstBlood ? "bloodmoon-first-blood" : "bloodmoon-kill", placeholders);
            }
            SoundPlayer.play(player, sound);
        });
    }

    /** Creates, updates or removes the boss bar to match the current state. */
    public void refreshBossBar() {
        final BloodMoonPresentation style = style();
        if (!bloodMoon.isActive() || !style.bossBar()) {
            removeBossBar();
            return;
        }
        final String title = plugin.getMessageService().render("bloodmoon-bossbar", eventPlaceholders());
        if (bossBar == null) {
            bossBar = Bukkit.createBossBar(title, style.bossBarColor(), style.bossBarStyle());
        }
        flash = bloodMoon.remainingSeconds() <= style.bossBarFlashSeconds() && !flash;
        bossBar.setColor(flash ? BarColor.WHITE : style.bossBarColor());
        bossBar.setStyle(style.bossBarStyle());
        bossBar.setTitle(title);
        bossBar.setProgress(bloodMoon.remainingFraction());
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (bloodMoon.isActiveIn(player.getWorld().getName())) {
                bossBar.addPlayer(player);
            }
            else {
                bossBar.removePlayer(player);
            }
        }
    }

    public void removeBossBar() {
        if (bossBar != null) {
            bossBar.removeAll();
            bossBar = null;
        }
    }

    private Map<String, String> eventPlaceholders() {
        return Map.of(
                "multiplier", NumberFormatUtil.formatDouble(bloodMoon.getSettings().gainMultiplier()),
                "loss", NumberFormatUtil.formatDouble(bloodMoon.getSettings().lossMultiplier()),
                "time", DurationFormat.format(bloodMoon.remainingSeconds()));
    }

    private void announce(String chatKey, String titleKey, Map<String, String> placeholders, SoundCue sound) {
        final BloodMoonPresentation style = style();
        final String title = plugin.getMessageService().render(titleKey, placeholders);
        final String subtitle = plugin.getMessageService()
                .render(titleKey.replace("-title-", "-subtitle-"), placeholders);
        forEach(player -> {
            if (style.chat()) {
                plugin.getMessageService().sendMessage(player, chatKey, placeholders);
            }
            if (style.titles() && !(title.isEmpty() && subtitle.isEmpty())) {
                player.sendTitle(title, subtitle, style.titleFadeInTicks(), style.titleStayTicks(),
                        style.titleFadeOutTicks());
            }
            SoundPlayer.play(player, sound);
        });
    }

    private void forEach(Consumer<Player> action) {
        Bukkit.getOnlinePlayers()
                .forEach(player -> PlayerTasks.run(plugin.getPlugin(), player, () -> action.accept(player)));
    }

    private void forEachInEvent(Consumer<Player> action) {
        forEach(player -> {
            if (bloodMoon.getSettings().appliesTo(player.getWorld().getName())) {
                action.accept(player);
            }
        });
    }

    private BloodMoonPresentation style() {
        return bloodMoon.getSettings().presentation();
    }
}
