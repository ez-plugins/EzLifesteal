package com.skyblockexp.ezlifesteal.command.subcommand;

import com.skyblockexp.ezlifesteal.command.LifestealCommand;
import com.skyblockexp.ezlifesteal.config.ConfigLoader;
import com.skyblockexp.ezlifesteal.model.Preset;
import com.skyblockexp.ezlifesteal.model.PresetChange;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.service.PresetService;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;

/**
 * {@code /lifesteal preset [name] [confirm]}: lists, previews and applies gameplay presets.
 */
public class PresetSubcommand implements Subcommand {

    private final Function<PluginAccessor, PresetService> serviceFactory;

    public PresetSubcommand() {
        this(plugin -> new PresetService(new ConfigLoader(plugin.getPlugin())));
    }

    public PresetSubcommand(Function<PluginAccessor, PresetService> serviceFactory) {
        this.serviceFactory = serviceFactory;
    }

    @Override
    public boolean execute(CommandSender sender, Command command, String label, String[] args,
            LifestealCommand context) {
        if (!context.requirePermissionPublic(sender, "lifesteal.preset", "lifesteal.admin")) {
            return true;
        }
        final PluginAccessor plugin = context.getPluginAccessorPublic();
        final PresetService service = serviceFactory.apply(plugin);
        if (args.length < 2) {
            sendList(sender, label, service.list());
            return true;
        }
        final Optional<Preset> preset = service.find(args[1]);
        if (preset.isEmpty()) {
            sender.sendMessage(ChatColor.RED + "Unknown preset '" + args[1] + "'.");
            sendList(sender, label, service.list());
        }
        else if (args.length > 2 && "confirm".equalsIgnoreCase(args[2])) {
            apply(sender, plugin, service, preset.get());
        }
        else {
            sendPreview(sender, label, preset.get(), service.preview(preset.get()));
        }
        return true;
    }

    private void sendList(CommandSender sender, String label, List<Preset> presets) {
        if (presets.isEmpty()) {
            sender.sendMessage(ChatColor.RED + "No presets are defined in presets.yml.");
            return;
        }
        sender.sendMessage(ChatColor.GOLD + "Gameplay presets:");
        presets.forEach(preset -> sender.sendMessage(ChatColor.YELLOW + preset.name() + ChatColor.GRAY + " - "
                + preset.description()));
        sender.sendMessage(ChatColor.GRAY + "Preview one with /" + label + " preset <name>");
    }

    private void sendPreview(CommandSender sender, String label, Preset preset, List<PresetChange> changes) {
        if (changes.isEmpty()) {
            sender.sendMessage(ChatColor.GREEN + "Your settings already match the " + preset.name() + " preset.");
            return;
        }
        sender.sendMessage(ChatColor.GOLD + "The " + preset.name() + " preset would change:");
        sendChanges(sender, changes);
        sender.sendMessage(ChatColor.GRAY + "Apply with /" + label + " preset " + preset.name() + " confirm");
    }

    private void apply(CommandSender sender, PluginAccessor plugin, PresetService service, Preset preset) {
        final List<PresetChange> changes;
        try {
            changes = service.apply(preset);
        }
        catch (IOException exception) {
            plugin.getLogger().severe("Failed to apply preset " + preset.name() + ": " + exception.getMessage());
            sender.sendMessage(ChatColor.RED + "Could not apply the preset. See the console for details.");
            return;
        }
        if (changes.isEmpty()) {
            sender.sendMessage(ChatColor.GREEN + "Your settings already match the " + preset.name() + " preset.");
            return;
        }
        plugin.reloadPlugin(sender);
        sender.sendMessage(ChatColor.GREEN + "Applied the " + preset.name() + " preset:");
        sendChanges(sender, changes);
        sender.sendMessage(ChatColor.GRAY + "The previous settings are in lifesteal-core.yml.bak. "
                + "World overrides in lifesteal-worlds.yml still apply.");
    }

    private void sendChanges(CommandSender sender, List<PresetChange> changes) {
        changes.forEach(change -> sender.sendMessage(ChatColor.GRAY + "  " + change.key() + ": "
                + (change.oldValue() == null ? "unset" : change.oldValue()) + ChatColor.WHITE + " -> "
                + change.newValue()));
    }
}
