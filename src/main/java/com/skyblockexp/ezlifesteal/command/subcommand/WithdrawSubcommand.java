package com.skyblockexp.ezlifesteal.command.subcommand;

import java.util.Map;
import com.skyblockexp.ezlifesteal.config.Messages;
import com.skyblockexp.ezlifesteal.config.MessageService;
import com.skyblockexp.ezlifesteal.command.LifestealCommand;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.service.HeartWithdrawService;
import com.skyblockexp.ezlifesteal.service.LifestealManager;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class WithdrawSubcommand implements Subcommand {

    private final HeartWithdrawService heartWithdrawService;

    public WithdrawSubcommand() {
        this(new HeartWithdrawService());
    }

    public WithdrawSubcommand(HeartWithdrawService heartWithdrawService) {
        this.heartWithdrawService = heartWithdrawService;
    }

    @Override
    public boolean execute(CommandSender sender, Command command, String label, String[] args,
            LifestealCommand context) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be used by players.");
            return true;
        }
        if (!context.requirePermissionPublic(sender, "lifesteal.withdraw", "lifesteal.admin")) {
            return true;
        }
        final MessageService messages = context.getPluginAccessorPublic().getMessageService();
        final int count = parseCount(args);
        if (count <= 0) {
            Messages.usage(messages, sender, "/" + label + " withdraw [amount]");
            return true;
        }

        final PluginAccessor plugin = context.getPluginAccessorPublic();
        final LifestealManager manager = plugin.getLifestealManager();

        final HeartWithdrawService.WithdrawResult result = heartWithdrawService.withdraw(player, manager,
                plugin.getHeartRegistry(), count);
        switch (result.status()) {
            case SUCCESS -> {
                plugin.sendHeartStatus(player, result.remainingHearts());
                final String remaining = context.formatPublic(result.remainingHearts());
                Messages.send(messages, player, "withdraw-success",
                        Map.of("amount", Integer.toString(count), "heart", result.heartId(), "hearts", remaining),
                        ChatColor.GRAY + "Withdrew " + count + "x " + result.heartId()
                                + " voucher. Remaining hearts: " + remaining);
            }
            case INSUFFICIENT_HEARTS -> plugin.getMessageService().sendMessage(player, "transfer-insufficient-hearts");
            case PROFILE_NOT_LOADED -> manager.loadProfileAsync(player.getUniqueId())
                    .thenAccept(profile -> context.getMainThreadExecutorPublic().execute(() ->
                            execute(player, command, label, args, context)))
                    .exceptionally(throwable -> {
                        context.getMainThreadExecutorPublic().execute(() ->
                                context.handleAsyncFailure(player, throwable, "loading withdraw profile"));
                        return null;
                    });
            case UNAVAILABLE -> Messages.send(messages, player, "withdraw-unavailable", Map.of(),
                    ChatColor.RED + "Withdraw voucher is currently unavailable.");
            default -> {
            }
        }
        return true;
    }

    /** {@code withdraw [amount]}; returns 0 for anything that is not a whole positive number. */
    private int parseCount(String[] args) {
        if (args.length < 2) {
            return 1;
        }
        if (args.length > 2) {
            return 0;
        }
        try {
            return Math.max(0, Integer.parseInt(args[1]));
        }
        catch (NumberFormatException exception) {
            return 0;
        }
    }
}
