package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.config.BloodMoonAtmosphereSettings;
import com.skyblockexp.ezlifesteal.config.BloodMoonSettings;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.util.PlayerTasks;
import com.skyblockexp.ezlifesteal.util.SoundPlayer;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Night, storm, particles, heartbeat and potion effects. Call {@link #apply} once per second from the global
 * tick thread; {@link #restore} puts the worlds back.
 */
public class BloodMoonAtmosphere {

    /** Long enough that night vision does not flicker between refreshes. */
    private static final int EFFECT_TICKS = 300;

    private record WorldState(long time, boolean storm, boolean thundering) {
    }

    private final PluginAccessor plugin;

    private final Map<UUID, WorldState> saved = new HashMap<>();

    private int seconds;

    private String rejectedParticle = "";

    public BloodMoonAtmosphere(PluginAccessor plugin) {
        this.plugin = plugin;
    }

    public void apply(BloodMoonSettings settings) {
        final BloodMoonAtmosphereSettings atmosphere = settings.atmosphere();
        for (World world : Bukkit.getWorlds()) {
            if (world.getEnvironment() != World.Environment.NORMAL) {
                continue;
            }
            if (settings.appliesTo(world.getName())) {
                darken(world, atmosphere);
            }
            else {
                restore(world);
            }
        }
        final boolean heartbeat = seconds++ % atmosphere.ambientIntervalSeconds() == 0;
        final Particle particle = resolveParticle(atmosphere.particle());
        for (Player player : Bukkit.getOnlinePlayers()) {
            PlayerTasks.run(plugin.getPlugin(), player, () -> {
                if (settings.appliesTo(player.getWorld().getName())) {
                    surround(player, atmosphere, particle, heartbeat);
                }
            });
        }
    }

    public void restore() {
        if (saved.isEmpty()) {
            return;
        }
        Bukkit.getWorlds().forEach(this::restore);
        saved.clear();
        seconds = 0;
    }

    private void darken(World world, BloodMoonAtmosphereSettings atmosphere) {
        if (!atmosphere.forceNight() && !atmosphere.storm()) {
            restore(world);
            return;
        }
        saved.computeIfAbsent(world.getUID(),
                id -> new WorldState(world.getTime(), world.hasStorm(), world.isThundering()));
        if (atmosphere.forceNight()) {
            world.setTime(atmosphere.nightTime());
        }
        if (atmosphere.storm()) {
            world.setStorm(true);
            world.setThundering(true);
        }
    }

    private void restore(World world) {
        final WorldState state = saved.remove(world.getUID());
        if (state != null) {
            world.setTime(state.time());
            world.setStorm(state.storm());
            world.setThundering(state.thundering());
        }
    }

    private void surround(Player player, BloodMoonAtmosphereSettings atmosphere, Particle particle,
            boolean heartbeat) {
        if (particle != null && atmosphere.particleCount() > 0) {
            final double radius = atmosphere.particleRadius();
            player.spawnParticle(particle, player.getLocation().add(0.0D, 1.5D, 0.0D), atmosphere.particleCount(),
                    radius, radius / 2.0D, radius);
        }
        if (heartbeat) {
            SoundPlayer.play(player, atmosphere.ambientSound());
        }
        applyEffects(player, atmosphere.effects());
    }

    private void applyEffects(Player player, List<BloodMoonAtmosphereSettings.Effect> effects) {
        for (BloodMoonAtmosphereSettings.Effect effect : effects) {
            final NamespacedKey key = NamespacedKey.fromString(effect.type().toLowerCase(Locale.ROOT));
            final PotionEffectType type = key == null ? null : PotionEffectType.getByKey(key);
            if (type != null) {
                player.addPotionEffect(new PotionEffect(type, EFFECT_TICKS, effect.level() - 1, true, false));
            }
        }
    }

    /** Particles that need extra data cannot be configured by name alone, so they are skipped. */
    private Particle resolveParticle(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        try {
            final Particle particle = Particle.valueOf(name.trim().toUpperCase(Locale.ROOT));
            if (particle.getDataType() == Void.class) {
                return particle;
            }
        }
        catch (IllegalArgumentException ignored) {
            // Reported below.
        }
        if (!name.equals(rejectedParticle)) {
            rejectedParticle = name;
            plugin.getLogger().warning("Unsupported Blood Moon particle '" + name + "'; showing none.");
        }
        return null;
    }
}
