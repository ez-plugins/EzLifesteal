package com.skyblockexp.ezlifesteal.command.subcommand;

import com.skyblockexp.ezlifesteal.config.Messages;
import com.skyblockexp.ezlifesteal.EzLifestealPlugin;
import com.skyblockexp.ezlifesteal.command.LifestealCommand;
import com.skyblockexp.ezlifesteal.gui.ShopGuiManager;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ShopSubcommand implements Subcommand {
    @Override
    public boolean execute(CommandSender sender, Command command, String label, String[] args,
            LifestealCommand context) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used by players.");
            return true;
        }
        final PluginAccessor plugin = context.getPluginAccessorPublic();
        if (plugin != null && plugin.getPlugin() instanceof EzLifestealPlugin ez) {
            if (ez.getEconomy().isEmpty()) {
                Messages.send(plugin.getMessageService(), player, "shop-no-economy", java.util.Map.of(),
                        "The shop needs Vault and an economy plugin, which this server does not have.");
                return true;
            }
            ShopGuiManager.openShop(ez, player);
            return true;
        }
        sender.sendMessage("Unable to open the shop right now.");
        return true;
    }
}
