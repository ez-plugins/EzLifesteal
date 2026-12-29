package com.skyblockexp.ezlifesteal.command.subcommand;

import com.skyblockexp.ezlifesteal.command.LifestealCommand;
import com.skyblockexp.ezlifesteal.config.MessageService;
import com.skyblockexp.ezlifesteal.model.Bounty;
import com.skyblockexp.ezlifesteal.model.LifestealProfile;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.service.BountyEffects;
import com.skyblockexp.ezlifesteal.service.BountyService;
import com.skyblockexp.ezlifesteal.service.LifestealManager;
import com.skyblockexp.ezlifesteal.service.NewcomerProtectionService;
import com.skyblockexp.ezlifesteal.util.DurationFormat;
import com.skyblockexp.ezlifesteal.util.NumberFormatUtil;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * {@code /lifesteal bounty [list | <player> [hearts]]}.
 */
public class BountySubcommand implements Subcommand {
    @Override
    public boolean execute(CommandSender sender, Command command, String label, String[] args,
            LifestealCommand context) {
        if (!context.requirePermissionPublic(sender, "lifesteal.bounty", "lifesteal.admin")) {
            return true;
        }
        final PluginAccessor plugin = context.getPluginAccessorPublic();
        final BountyService bounties = plugin.getBountyService();
        if (bounties == null) {
            plugin.getMessageService().sendMessage(sender, "bounty-disabled");
            return true;
        }
        if (args.length < 2 || "list".equalsIgnoreCase(args[1])) {
            sendList(sender, plugin.getMessageService(), bounties);
            return true;
        }
        final Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            plugin.getMessageService().sendMessage(sender, "player-not-found", Map.of("player", args[1]));
            return true;
        }
        if (args.length < 3) {
            final double hearts = bounties.getBounty(target.getUniqueId()).map(Bounty::hearts).orElse(0.0D);
            plugin.getMessageService().sendMessage(sender, "bounty-view",
                    Map.of("player", target.getName(), "hearts", format(hearts)));
            return true;
        }
        if (sender instanceof Player placer) {
            place(plugin, bounties, placer, target, args[2]);
        }
        else {
            plugin.getMessageService().sendMessage(sender, "bounty-players-only");
        }
        return true;
    }

    private void place(PluginAccessor plugin, BountyService bounties, Player placer, Player target, String raw) {
        final MessageService messages = plugin.getMessageService();
        final double amount;
        try {
            amount = Double.parseDouble(raw);
        }
        catch (NumberFormatException exception) {
            messages.sendMessage(placer, "modify-invalid-amount");
            return;
        }
        if (placer.getUniqueId().equals(target.getUniqueId())) {
            messages.sendMessage(placer, "bounty-self");
            return;
        }
        final NewcomerProtectionService protection = plugin.getNewcomerProtectionService();
        if (bounties.getSettings().protectNewcomers() && protection != null && protection.isProtected(target)) {
            messages.sendMessage(placer, "protection-target", Map.of("player", target.getName()));
            return;
        }
        final LifestealManager manager = plugin.getLifestealManager();
        final LifestealProfile profile = manager.getLoadedProfile(placer.getUniqueId()).orElse(null);
        if (profile == null || !plugin.isGlobalLifestealEnabled()
                || !plugin.isLifestealEnabledInWorld(placer.getWorld().getName())) {
            messages.sendMessage(placer, "bounty-unavailable");
            return;
        }
        final BountyService.PlaceResult result = bounties.place(profile, target.getUniqueId(), target.getName(),
                amount, Math.max(bounties.getSettings().keepHearts(), manager.getMinHearts()));
        if (result.status() != BountyService.PlaceStatus.SUCCESS) {
            sendRefusal(messages, placer, bounties, result.status());
            return;
        }
        manager.saveProfileAsync(profile).whenComplete((unused, throwable) -> {
            if (throwable != null) {
                plugin.getLogger().severe("Failed to save hearts after a bounty by " + placer.getName()
                        + ": " + throwable.getMessage());
            }
        });
        manager.applyHearts(placer, profile);
        plugin.sendHeartStatus(placer, profile.getHearts());
        plugin.requestTopHologramUpdate();
        new BountyEffects(plugin).placed(bounties.getSettings(), placer, target, amount, result.total());
    }

    private void sendRefusal(MessageService messages, Player placer, BountyService bounties,
            BountyService.PlaceStatus status) {
        final String key = switch (status) {
            case DISABLED -> "bounty-disabled";
            case SELF -> "bounty-self";
            case BELOW_MINIMUM -> "bounty-below-minimum";
            case ABOVE_MAXIMUM -> "bounty-above-maximum";
            case INSUFFICIENT_HEARTS -> "transfer-insufficient-hearts";
            case ON_COOLDOWN -> "bounty-cooldown";
            default -> "bounty-unavailable";
        };
        messages.sendMessage(placer, key, Map.of(
                "min", format(bounties.getSettings().minHearts()),
                "max", format(bounties.getSettings().maxHearts()),
                "time", DurationFormat.format(bounties.cooldownSeconds(placer.getUniqueId()))));
    }

    private void sendList(CommandSender sender, MessageService messages, BountyService bounties) {
        final List<Bounty> top = bounties.top(bounties.getSettings().listSize());
        if (top.isEmpty()) {
            messages.sendMessage(sender, "bounty-list-empty");
            return;
        }
        messages.sendMessage(sender, "bounty-list-header");
        top.forEach(bounty -> messages.sendMessage(sender, "bounty-list-entry",
                Map.of("player", bounty.targetName(), "hearts", format(bounty.hearts()))));
    }

    private static String format(double hearts) {
        return NumberFormatUtil.formatDouble(hearts);
    }
}
