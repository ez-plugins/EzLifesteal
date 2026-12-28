package com.skyblockexp.ezlifesteal.listener;

import com.skyblockexp.ezlifesteal.config.NewcomerProtectionSettings;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.service.NewcomerProtectionService;
import com.skyblockexp.ezlifesteal.util.AttackerResolver;
import com.skyblockexp.ezlifesteal.util.DurationFormat;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Blocks PvP to and from protected newcomers.
 */
public class NewcomerProtectionListener implements Listener {
    private final PluginAccessor plugin;

    private final NewcomerProtectionService protectionService;

    private final Map<UUID, Long> lastNotices = new ConcurrentHashMap<>();

    public NewcomerProtectionListener(PluginAccessor plugin, NewcomerProtectionService protectionService) {
        this.plugin = plugin;
        this.protectionService = protectionService;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }
        final Player attacker = AttackerResolver.resolve(event.getDamager());
        if (attacker == null || attacker.getUniqueId().equals(victim.getUniqueId()) || !isActiveIn(victim)) {
            return;
        }
        final NewcomerProtectionSettings settings = protectionService.getSettings();
        if (settings.blockAttacking() && protectionService.isProtected(attacker)) {
            event.setCancelled(true);
            notify(attacker, "protection-attacker", Map.of());
        }
        else if (settings.blockBeingAttacked() && protectionService.isProtected(victim)) {
            event.setCancelled(true);
            notify(attacker, "protection-target", Map.of("player", victim.getName()));
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        final Player player = event.getPlayer();
        final long remaining = protectionService.remainingSeconds(player);
        if (protectionService.getSettings().joinMessage() && remaining > 0 && isActiveIn(player)) {
            plugin.getMessageService().sendMessage(player, "protection-join",
                    Map.of("time", DurationFormat.format(remaining)));
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastNotices.remove(event.getPlayer().getUniqueId());
    }

    private boolean isActiveIn(Player player) {
        return plugin.isGlobalLifestealEnabled() && plugin.isLifestealEnabledInWorld(player.getWorld().getName());
    }

    private void notify(Player player, String key, Map<String, String> placeholders) {
        final long now = System.currentTimeMillis();
        final Long last = lastNotices.get(player.getUniqueId());
        if (last != null && now - last < protectionService.getSettings().noticeCooldownSeconds() * 1000L) {
            return;
        }
        lastNotices.put(player.getUniqueId(), now);
        plugin.getMessageService().sendMessage(player, key, placeholders);
    }
}
