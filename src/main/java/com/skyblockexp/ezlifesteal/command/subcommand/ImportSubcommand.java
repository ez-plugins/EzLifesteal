package com.skyblockexp.ezlifesteal.command.subcommand;

import com.skyblockexp.ezlifesteal.command.LifestealCommand;
import com.skyblockexp.ezlifesteal.integration.LifeStealZReader;
import com.skyblockexp.ezlifesteal.model.ImportSummary;
import com.skyblockexp.ezlifesteal.model.ImportedPlayer;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.service.LifeStealZImportService;
import com.skyblockexp.ezlifesteal.service.LifestealManager;
import com.skyblockexp.ezlifesteal.storage.StorageException;
import com.skyblockexp.ezlifesteal.util.SchedulerAdapter;
import java.io.File;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * {@code /lifesteal import lifestealz [confirm]}: previews or runs an import from LifeStealZ.
 */
public class ImportSubcommand implements Subcommand {

    private final Function<PluginAccessor, LifeStealZImportService> serviceFactory;

    private final AtomicBoolean running = new AtomicBoolean();

    public ImportSubcommand() {
        this(plugin -> {
            final File dataFolder = plugin.getPlugin().getDataFolder();
            return new LifeStealZImportService(plugin,
                    new LifeStealZReader(new File(dataFolder.getAbsoluteFile().getParentFile(), "LifeStealZ")),
                    new File(dataFolder, "backups"));
        });
    }

    public ImportSubcommand(Function<PluginAccessor, LifeStealZImportService> serviceFactory) {
        this.serviceFactory = serviceFactory;
    }

    @Override
    public boolean execute(CommandSender sender, Command command, String label, String[] args,
            LifestealCommand context) {
        if (!context.requirePermissionPublic(sender, "lifesteal.import", "lifesteal.admin")) {
            return true;
        }
        if (args.length < 2 || !"lifestealz".equalsIgnoreCase(args[1])) {
            sender.sendMessage(ChatColor.YELLOW + "Usage: /" + label + " import lifestealz [confirm]");
            return true;
        }
        final PluginAccessor plugin = context.getPluginAccessorPublic();
        final LifeStealZImportService service = serviceFactory.apply(plugin);
        if (!service.isAvailable()) {
            sender.sendMessage(ChatColor.RED + "No plugins/LifeStealZ folder was found.");
            return true;
        }
        if (!running.compareAndSet(false, true)) {
            sender.sendMessage(ChatColor.RED + "An import is already running.");
            return true;
        }
        final boolean confirmed = args.length > 2 && "confirm".equalsIgnoreCase(args[2]);
        sender.sendMessage(ChatColor.GRAY + "Reading LifeStealZ data...");
        CompletableFuture.supplyAsync(() -> {
            try {
                return confirmed ? service.apply() : service.preview();
            }
            catch (StorageException exception) {
                throw new CompletionException(exception);
            }
        }, plugin.getLifestealManager().getPlugin().getStorageExecutor()).whenComplete((summary, throwable) ->
                SchedulerAdapter.run(plugin.getPlugin(), () -> {
                    running.set(false);
                    if (throwable != null) {
                        plugin.getLogger().severe("LifeStealZ import failed: " + throwable.getMessage());
                        sender.sendMessage(ChatColor.RED + "Import failed. See the console for details.");
                        return;
                    }
                    if (confirmed) {
                        applyToServer(plugin, service, summary);
                    }
                    report(sender, label, summary, confirmed);
                }));
        return true;
    }

    private void applyToServer(PluginAccessor plugin, LifeStealZImportService service, ImportSummary summary) {
        final Instant expiry = service.expiryFrom(Instant.now());
        for (ImportedPlayer player : summary.toBan()) {
            plugin.getBanAdapter().addBan(player.uniqueId(), player.name(), service.reason(), plugin.getPluginName(),
                    expiry);
            final Player online = Bukkit.getPlayer(player.uniqueId());
            if (online != null) {
                online.kickPlayer(service.reason());
            }
        }
        final LifestealManager manager = plugin.getLifestealManager();
        for (Player online : Bukkit.getOnlinePlayers()) {
            manager.getLoadedProfile(online.getUniqueId()).ifPresent(profile -> {
                manager.applyHearts(online, profile);
                plugin.sendHeartStatus(online, profile.getHearts());
            });
        }
        plugin.requestTopHologramUpdate();
    }

    private void report(CommandSender sender, String label, ImportSummary summary, boolean confirmed) {
        sender.sendMessage(ChatColor.GOLD + (confirmed ? "Imported " : "Found ") + summary.total()
                + " LifeStealZ players.");
        sender.sendMessage(ChatColor.GRAY + "Already known to EzLifesteal: " + summary.overwritten());
        sender.sendMessage(ChatColor.GRAY + "Above the heart maximum (capped): " + summary.capped());
        sender.sendMessage(ChatColor.GRAY + "Eliminated: " + summary.eliminated() + " (to ban: "
                + summary.toBan().size() + ")");
        if (confirmed) {
            sender.sendMessage(ChatColor.GREEN + "Done. Replaced hearts are saved in plugins/EzLifesteal/backups.");
            sender.sendMessage(ChatColor.GRAY + "Remove the LifeStealZ jar before the next restart.");
        }
        else {
            sender.sendMessage(ChatColor.GRAY + "Nothing changed yet. Run /" + label
                    + " import lifestealz confirm to import.");
        }
    }
}
