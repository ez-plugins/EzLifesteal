package com.skyblockexp.ezlifesteal.command.subcommand;

import com.skyblockexp.ezlifesteal.config.Messages;
import com.skyblockexp.ezlifesteal.command.LifestealCommand;
import com.skyblockexp.ezlifesteal.compat.AdapterSupport;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.service.LifestealManager;
import com.skyblockexp.ezlifesteal.service.LifestealUnbanService;
import com.skyblockexp.ezlifesteal.storage.StorageException;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ReviveSubcommand implements Subcommand {
    @Override
    public boolean execute(CommandSender sender, Command command, String label, String[] args,
            LifestealCommand context) {
        if (!context.requirePermissionPublic(sender, "lifesteal.manage.modify", "lifesteal.admin")) {
            return true;
        }
        if (args.length < 2) {
            Messages.usage(context.getPluginAccessorPublic().getMessageService(), sender,
                    "/" + label + " revive <player>");
            return true;
        }
        final PluginAccessor plugin = context.getPluginAccessorPublic();
        final LifestealManager reviveManager = plugin.getLifestealManager();
        final double reviveHearts = reviveManager.getDefaultHearts();
        final String lookupTarget = args[1];

        context.getPlayerLookupServicePublic().lookupUniqueId(lookupTarget)
                .thenAcceptAsync(optionalUuid -> {
                    if (optionalUuid.isEmpty()) {
                        context.sendPlayerNotFoundPublic(sender, lookupTarget);
                        return;
                    }
                    final UUID uuid = optionalUuid.get();
                    final OfflinePlayer reviveTarget = Bukkit.getOfflinePlayer(uuid);
                    if (!AdminTargets.isKnown(reviveTarget)) {
                        context.sendPlayerNotFoundPublic(sender, lookupTarget);
                        return;
                    }
                    reviveManager.loadProfileAsync(uuid).whenComplete((profile, throwable) -> {
                        if (throwable != null) {
                            context.handleAsyncFailure(sender, throwable, "load profile for revive command");
                            return;
                        }
                        final Runnable uiTask = () -> {
                            final String resolvedName = context.resolvePlayerNamePublic(reviveTarget, lookupTarget);
                            final LifestealUnbanService unbans = new LifestealUnbanService(plugin);
                            if (!unbans.isEliminated(uuid, resolvedName, profile.getHearts(),
                                    reviveManager.getMinHearts())) {
                                Messages.send(plugin.getMessageService(), sender, "revive-not-eliminated",
                                        java.util.Map.of("player", resolvedName),
                                        resolvedName + " is not eliminated.");
                                return;
                            }
                            final double restored = Math.max(reviveHearts, profile.getHearts());
                            profile.setHearts(restored);
                            AdminTargets.releaseIfOffline(reviveManager, reviveTarget, uuid,
                                    reviveManager.saveProfileAsync(profile));
                            if (reviveTarget.isOnline()) {
                                final Player online = reviveTarget.getPlayer();
                                if (online != null) {
                                    AdapterSupport.runForPlayer(plugin.getPlugin(), online, () -> {
                                        reviveManager.applyHearts(online, profile);
                                        plugin.sendHeartStatus(online, profile.getHearts());
                                    });
                                }
                            }
                            final boolean unbanned =
                                    unbans.liftServerBan(reviveTarget.getUniqueId(), resolvedName);
                            if (plugin.getBanRepository() != null) {
                                try {
                                    plugin.getBanRepository().removeBan(reviveTarget.getUniqueId());
                                }
                                catch (StorageException exception) {
                                    plugin.getLogger().warning("Failed to remove persisted ban record for "
                                            + reviveTarget.getUniqueId() + ": " + exception.getMessage());
                                }
                            }
                            plugin.getMessageService().sendMessage(sender, "revive-success", java.util.Map.of(
                                    "player", context.resolvePlayerNamePublic(reviveTarget, lookupTarget),
                                    "hearts", context.formatPublic(restored)
                            ));
                            if (!unbanned) {
                                unbans.notifyServerBanKept(sender, resolvedName);
                            }
                            plugin.requestTopHologramUpdate();
                        };
                        context.getMainThreadExecutorPublic().execute(uiTask);
                    });
                }, context.getMainThreadExecutorPublic())
                .exceptionally(throwable -> {
                    context.getMainThreadExecutorPublic()
                            .execute(() -> context.handleLookupFailure(sender, lookupTarget, throwable));
                    return null;
                });
        return true;
    }
}
