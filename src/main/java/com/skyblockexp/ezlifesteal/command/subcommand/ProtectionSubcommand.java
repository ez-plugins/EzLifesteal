package com.skyblockexp.ezlifesteal.command.subcommand;

import com.skyblockexp.ezlifesteal.config.Messages;
import com.skyblockexp.ezlifesteal.command.LifestealCommand;
import com.skyblockexp.ezlifesteal.config.MessageService;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.service.NewcomerProtectionService;
import com.skyblockexp.ezlifesteal.util.DurationFormat;
import java.util.Map;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * {@code /lifesteal protection [off]}: shows or ends the sender's newcomer protection.
 */
public class ProtectionSubcommand implements Subcommand {

    @Override
    public boolean execute(CommandSender sender, Command command, String label, String[] args,
            LifestealCommand context) {
        final PluginAccessor plugin = context.getPluginAccessorPublic();
        final MessageService messages = plugin.getMessageService();
        final NewcomerProtectionService protection = plugin.getNewcomerProtectionService();
        if (!(sender instanceof Player player) || protection == null) {
            messages.sendMessage(sender, "protection-none");
            return true;
        }
        final String action = args.length > 1 ? args[1] : "";
        final boolean end = "off".equalsIgnoreCase(action) || "end".equalsIgnoreCase(action);
        if (!action.isEmpty() && !end) {
            Messages.usage(messages, sender, "/" + label + " protection [off]");
            return true;
        }
        final long remaining = protection.remainingSeconds(player);
        if (remaining <= 0) {
            messages.sendMessage(player, "protection-none");
            return true;
        }
        if (end) {
            if (!protection.getSettings().allowOptOut()) {
                messages.sendMessage(player, "protection-opt-out-disabled");
                return true;
            }
            protection.endProtection(player);
            messages.sendMessage(player, "protection-ended");
            return true;
        }
        messages.sendMessage(player, "protection-status", Map.of("time", DurationFormat.format(remaining)));
        return true;
    }
}
