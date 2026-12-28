package com.skyblockexp.ezlifesteal.command.subcommand;

import com.skyblockexp.ezlifesteal.command.LifestealCommand;
import com.skyblockexp.ezlifesteal.config.ConfigLoader;
import com.skyblockexp.ezlifesteal.gui.SetupMenu;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.service.PresetService;
import com.skyblockexp.ezlifesteal.service.SetupService;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * {@code /lifesteal setup}: opens the settings menu.
 */
public class SetupSubcommand implements Subcommand {

    @Override
    public boolean execute(CommandSender sender, Command command, String label, String[] args,
            LifestealCommand context) {
        if (!context.requirePermissionPublic(sender, "lifesteal.setup", "lifesteal.admin")) {
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "The setup menu can only be opened in game. Use /" + label
                    + " preset from the console.");
            return true;
        }
        final PluginAccessor plugin = context.getPluginAccessorPublic();
        final ConfigLoader configLoader = new ConfigLoader(plugin.getPlugin());
        player.openInventory(new SetupMenu(plugin, new SetupService(configLoader),
                new PresetService(configLoader).list()).getInventory());
        return true;
    }
}
