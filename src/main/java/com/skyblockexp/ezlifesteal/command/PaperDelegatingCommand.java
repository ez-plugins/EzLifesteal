package com.skyblockexp.ezlifesteal.command;

import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginIdentifiableCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.Plugin;

/** Bridges standalone commands to Bukkit executors on Paper servers. */
public final class PaperDelegatingCommand extends Command implements PluginIdentifiableCommand {
    private final Plugin plugin;
    private CommandExecutor executor;
    private TabCompleter completer;

    public PaperDelegatingCommand(Plugin plugin, String name, CommandExecutor executor, TabCompleter completer) {
        super(name);
        this.plugin = plugin;
        setDelegates(executor, completer);
        setPermission("lifesteal.command.base");
    }

    public void setDelegates(CommandExecutor executor, TabCompleter completer) {
        this.executor = executor;
        this.completer = completer;
    }

    @Override
    public boolean execute(CommandSender sender, String label, String[] args) {
        return !testPermission(sender) || executor.onCommand(sender, this, label, args);
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
        if (completer != null) {
            final List<String> suggestions = completer.onTabComplete(sender, this, alias, args);
            if (suggestions != null) {
                return suggestions;
            }
        }
        return super.tabComplete(sender, alias, args);
    }

    @Override
    public Plugin getPlugin() {
        return plugin;
    }
}
