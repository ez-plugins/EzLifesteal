package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.config.BountySettings;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.util.NumberFormatUtil;
import com.skyblockexp.ezlifesteal.util.PlayerTasks;
import com.skyblockexp.ezlifesteal.util.SoundPlayer;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * The messages, sounds and effects that go with bounties.
 */
public class BountyEffects {

    private final PluginAccessor plugin;

    public BountyEffects(PluginAccessor plugin) {
        this.plugin = plugin;
    }

    public void placed(BountySettings settings, Player placer, Player target, double amount, double total) {
        final Map<String, String> placeholders = Map.of("player", placer.getName(), "target", target.getName(),
                "amount", NumberFormatUtil.formatDouble(amount), "hearts", NumberFormatUtil.formatDouble(total));
        if (!settings.announcePlaced()) {
            plugin.getMessageService().sendMessage(placer, "bounty-placed", placeholders);
            return;
        }
        Bukkit.getOnlinePlayers().forEach(online -> PlayerTasks.run(plugin.getPlugin(), online, () -> {
            plugin.getMessageService().sendMessage(online, "bounty-placed", placeholders);
            SoundPlayer.play(online, settings.placedSound());
        }));
    }

    /** Call on the victim's thread. {@code settings} may be {@code null}, which announces in chat only. */
    public void claimed(BountySettings settings, Player killer, Player victim, double paid) {
        final Map<String, String> placeholders = Map.of("player", killer.getName(), "target", victim.getName(),
                "hearts", NumberFormatUtil.formatDouble(paid));
        if (settings != null && !settings.announceClaimed()) {
            plugin.getMessageService().sendMessage(killer, "bounty-claimed", placeholders);
        }
        else {
            Bukkit.getOnlinePlayers().forEach(online -> PlayerTasks.run(plugin.getPlugin(), online, () -> {
                plugin.getMessageService().sendMessage(online, "bounty-claimed", placeholders);
                SoundPlayer.play(online, settings == null ? null : settings.claimedSound());
            }));
        }
        if (settings != null && settings.lightningOnClaim()) {
            victim.getWorld().strikeLightningEffect(victim.getLocation());
        }
    }
}
