package com.skyblockexp.ezlifesteal.util;

import com.skyblockexp.ezlifesteal.config.SoundCue;
import org.bukkit.entity.Player;

/** Plays configured sounds. */
public final class SoundPlayer {

    private SoundPlayer() {
    }

    public static void play(Player player, SoundCue cue) {
        if (cue != null && !cue.isSilent()) {
            player.playSound(player.getLocation(), cue.key(), cue.volume(), cue.pitch());
        }
    }
}
