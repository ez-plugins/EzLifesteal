package com.skyblockexp.ezlifesteal.command.subcommand;

import com.skyblockexp.ezlifesteal.config.Messages;
import com.skyblockexp.ezlifesteal.command.LifestealCommand;
import com.skyblockexp.ezlifesteal.config.MessageService;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.service.TransferCooldowns;
import com.skyblockexp.ezlifesteal.service.TransferService;
import java.math.BigDecimal;
import java.util.Map;
import java.util.function.Function;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TransferSubcommand implements Subcommand {
    private final TransferCooldowns cooldowns = new TransferCooldowns();

    private final Function<String, Player> onlinePlayers;

    public TransferSubcommand() {
        this(Bukkit::getPlayerExact);
    }

    TransferSubcommand(Function<String, Player> onlinePlayers) {
        this.onlinePlayers = onlinePlayers;
    }

    @Override
    public boolean execute(CommandSender sender, Command command, String label, String[] args,
            LifestealCommand context) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used by players.");
            return true;
        }
        if (!context.requirePermissionPublic(sender, "lifesteal.transfer", "lifesteal.admin")) {
            return true;
        }
        if (args.length < 3) {
            Messages.usage(context.getPluginAccessorPublic().getMessageService(), sender,
                    "/" + label + " transfer <player> <amount>");
            return true;
        }
        final PluginAccessor plugin = context.getPluginAccessorPublic();
        final double amount;
        try {
            amount = Double.parseDouble(args[2]);
        }
        catch (NumberFormatException ex) {
            plugin.getMessageService().sendMessage(sender, "transfer-invalid-amount");
            return true;
        }
        final Player target = onlinePlayers.apply(args[1]);
        final TransferService service = new TransferService(plugin, cooldowns);
        report(plugin.getMessageService(), player, target, amount, service.transfer(player, target, amount));
        return true;
    }

    private void report(MessageService messages, Player sender, Player target, double amount,
            TransferService.Result result) {
        final String key = switch (result.status()) {
            case SUCCESS -> "transfer-success";
            case DISABLED -> "transfer-disabled";
            case WORLD_DISABLED -> "transfer-world-disabled";
            case INVALID_AMOUNT -> "transfer-invalid-amount";
            case NOT_ONLINE -> "transfer-not-online";
            case SELF -> "transfer-self";
            case PLAYTIME -> "transfer-playtime";
            case IN_COMBAT -> "transfer-in-combat";
            case PROTECTED -> "transfer-protected";
            case COOLDOWN -> "transfer-cooldown";
            case ABOVE_LIMIT -> "transfer-above-limit";
            case PROFILE_UNAVAILABLE -> "transfer-profile-unavailable";
            case INSUFFICIENT_HEARTS -> "transfer-insufficient-hearts";
            case RECIPIENT_FULL -> "transfer-recipient-full";
        };
        final String targetName = target == null ? "" : target.getName();
        final Map<String, String> placeholders = Map.of(
                "player", targetName,
                "amount", plain(amount),
                "remaining", plain(result.senderHearts()),
                "seconds", Long.toString(result.secondsLeft()),
                "max", plain(result.settings().maxAmount()),
                "minutes", Integer.toString(result.settings().minPlaytimeMinutes()));
        messages.sendMessage(sender, key, placeholders);
        if (result.status() == TransferService.Status.SUCCESS) {
            messages.sendMessage(target, "transfer-received",
                    Map.of("player", sender.getName(), "amount", plain(amount)));
        }
    }

    private static String plain(double value) {
        return Double.isFinite(value) ? BigDecimal.valueOf(value).stripTrailingZeros().toPlainString() : "";
    }
}
