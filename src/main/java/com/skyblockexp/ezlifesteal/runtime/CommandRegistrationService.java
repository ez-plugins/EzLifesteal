package com.skyblockexp.ezlifesteal.runtime;

import com.skyblockexp.ezlifesteal.EzLifestealPlugin;
import com.skyblockexp.ezlifesteal.command.HeartsCommand;
import com.skyblockexp.ezlifesteal.command.LifestealCommand;
import com.skyblockexp.ezlifesteal.command.LifestealPaperCommand;
import com.skyblockexp.ezlifesteal.command.PaperDelegatingCommand;
import com.skyblockexp.ezlifesteal.command.LifestealTabCompleter;
import com.skyblockexp.ezlifesteal.command.BeaconCommand;
import com.skyblockexp.ezlifesteal.command.ReviveCommand;
import com.skyblockexp.ezlifesteal.service.BeaconReviveService;
import com.skyblockexp.ezlifesteal.service.ReviveAnimationService;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandMap;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;

public final class CommandRegistrationService {

    private final EzLifestealPlugin plugin;

    private final PluginAccessor pluginAccessor;

    private final Map<String, PaperDelegatingCommand> paperCommands = new HashMap<>();


    public CommandRegistrationService(EzLifestealPlugin plugin, PluginAccessor pluginAccessor) {
        this.plugin = plugin;
        this.pluginAccessor = pluginAccessor;
    }

    public void start() {
        final LifestealCommand executor = new LifestealCommand(pluginAccessor);
        final LifestealTabCompleter tabCompleter = new LifestealTabCompleter(plugin);
        final PluginCommand pluginCommand = safeGetCommand("lifesteal");
        if (pluginCommand != null) {
            pluginCommand.setExecutor(executor);
            pluginCommand.setTabCompleter(tabCompleter);
        }
        else {
            final boolean paperRegistered = tryRegisterPaperCommand(executor, tabCompleter);
            if (!paperRegistered) {
                plugin.getLogger()
                        .severe("Unable to register /lifesteal command; command definition is missing from plugin.yml");
            }
        }

        final PluginCommand heartsCommand = safeGetCommand("hearts");
        if (heartsCommand != null) {
            heartsCommand.setExecutor(new HeartsCommand(executor));
        }
        else {
            registerStandalone("hearts", new HeartsCommand(executor), null);
        }

        final ReviveCommand reviveExecutor = new ReviveCommand(
                new BeaconReviveService(pluginAccessor, new ReviveAnimationService(pluginAccessor)));
        final PluginCommand reviveCommand = safeGetCommand("revive");
        if (reviveCommand != null) {
            reviveCommand.setExecutor(reviveExecutor);
        }
        else {
            registerStandalone("revive", reviveExecutor, null);
        }

        final BeaconCommand beaconCmd = new BeaconCommand(executor, tabCompleter);
        final PluginCommand beaconPluginCommand = safeGetCommand("beacon");
        if (beaconPluginCommand != null) {
            beaconPluginCommand.setExecutor(beaconCmd);
            beaconPluginCommand.setTabCompleter(beaconCmd);
        }
        else {
            registerStandalone("beacon", beaconCmd, beaconCmd);
        }
    }

    public void reload() {
        start();
    }

    public void stop() {
        // No-op
    }

    private boolean tryRegisterPaperCommand(LifestealCommand executor, org.bukkit.command.TabCompleter tabCompleter) {
        try {
            registerCommand(new LifestealPaperCommand(plugin, executor, tabCompleter));
            return true;
        }
        catch (NoSuchMethodError | UnsupportedOperationException exception) {
            return false;
        }
        catch (Throwable throwable) {
            plugin.getLogger().warning("Failed to register Paper command handler: " + throwable.getMessage());
            return false;
        }
    }

    private void registerStandalone(String name, CommandExecutor executor, TabCompleter completer) {
        final PaperDelegatingCommand existing = paperCommands.get(name);
        if (existing != null) {
            existing.setDelegates(executor, completer);
            return;
        }
        try {
            final PaperDelegatingCommand command = new PaperDelegatingCommand(plugin, name, executor, completer);
            registerCommand(command);
            paperCommands.put(name, command);
        }
        catch (ReflectiveOperationException | RuntimeException exception) {
            plugin.getLogger().warning("Failed to register /" + name + ": " + exception.getMessage());
        }
    }

    private void registerCommand(Command command) throws ReflectiveOperationException {
        final Object commandMapHandle =
                plugin.getServer().getClass().getMethod("getCommandMap").invoke(plugin.getServer());
        if (!(commandMapHandle instanceof CommandMap commandMap)) {
            throw new UnsupportedOperationException("Server does not expose a command map instance");
        }
        commandMap.register(plugin.getDescription().getName().toLowerCase(Locale.ROOT), command);
    }

    private PluginCommand safeGetCommand(String name) {
        try {
            return plugin.getCommand(name);
        }
        catch (UnsupportedOperationException exception) {
            return null;
        }
    }
}
