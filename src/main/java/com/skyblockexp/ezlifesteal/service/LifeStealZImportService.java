package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.config.EliminationSettings;
import com.skyblockexp.ezlifesteal.integration.LifeStealZReader;
import com.skyblockexp.ezlifesteal.model.ImportSummary;
import com.skyblockexp.ezlifesteal.model.ImportedPlayer;
import com.skyblockexp.ezlifesteal.model.LifeStealZData;
import com.skyblockexp.ezlifesteal.model.LifestealProfile;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.storage.BanRecord;
import com.skyblockexp.ezlifesteal.storage.StorageException;
import com.skyblockexp.ezlifesteal.storage.repository.BanRepository;
import com.skyblockexp.ezlifesteal.storage.repository.ProfileRepository;
import com.skyblockexp.ezlifesteal.util.DurationFormat;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.bukkit.ChatColor;

/**
 * Copies hearts and eliminations from LifeStealZ. Call off the main thread.
 */
public class LifeStealZImportService {
    private final PluginAccessor plugin;

    private final LifeStealZReader reader;

    private final File backupDirectory;

    public LifeStealZImportService(PluginAccessor plugin, LifeStealZReader reader, File backupDirectory) {
        this.plugin = plugin;
        this.reader = reader;
        this.backupDirectory = backupDirectory;
    }

    public boolean isAvailable() {
        return reader.isPresent();
    }

    /** Reports what {@link #apply()} would do without changing anything. */
    public ImportSummary preview() throws StorageException {
        return run(false);
    }

    /**
     * Writes the imported hearts and ban records, after backing up the profiles it replaces. The caller applies
     * the server bans and online players' health on the main thread.
     */
    public ImportSummary apply() throws StorageException {
        return run(true);
    }

    private ImportSummary run(boolean write) throws StorageException {
        final LifeStealZData data = reader.read();
        final LifestealManager manager = plugin.getLifestealManager();
        final ProfileRepository profiles = plugin.getProfileRepository();
        final boolean banEliminated = plugin.isBanWhenZeroHearts(null);
        final List<ImportedPlayer> imported = new ArrayList<>();
        final List<ImportedPlayer> toBan = new ArrayList<>();
        final List<String> backup = new ArrayList<>();
        int capped = 0;
        int eliminated = 0;
        for (ImportedPlayer source : data.players()) {
            final boolean out = source.hearts() <= data.minHearts();
            final double hearts = out ? manager.getMinHearts()
                    : Math.max(manager.getMinHearts(), Math.min(manager.getMaxHearts(), source.hearts()));
            if (!out && source.hearts() > manager.getMaxHearts()) {
                capped++;
            }
            final ImportedPlayer player = new ImportedPlayer(source.uniqueId(), source.name(), hearts);
            imported.add(player);
            if (out) {
                eliminated++;
                if (banEliminated) {
                    toBan.add(player);
                }
            }
            final Optional<LifestealProfile> existing = profiles.loadProfile(source.uniqueId());
            existing.ifPresent(profile -> backup.add(source.uniqueId() + "," + profile.getHearts()));
        }
        if (write) {
            writeBackup(backup);
            saveProfiles(imported, manager, profiles);
            saveBans(toBan);
        }
        return new ImportSummary(data.players().size(), backup.size(), capped, eliminated, toBan, imported);
    }

    private void saveProfiles(List<ImportedPlayer> players, LifestealManager manager, ProfileRepository profiles)
            throws StorageException {
        final List<LifestealProfile> batch = new ArrayList<>();
        for (ImportedPlayer player : players) {
            manager.getLoadedProfile(player.uniqueId()).ifPresent(loaded -> loaded.setHearts(player.hearts()));
            batch.add(new LifestealProfile(player.uniqueId(), player.hearts()));
        }
        profiles.saveProfiles(batch);
    }

    private void saveBans(List<ImportedPlayer> players) throws StorageException {
        final BanRepository bans = plugin.getBanRepository();
        if (bans == null) {
            return;
        }
        final Instant now = Instant.now();
        final Instant expiry = expiryFrom(now);
        for (ImportedPlayer player : players) {
            bans.saveBan(new BanRecord(player.uniqueId(), player.name(), reason(),
                    plugin.getPluginName(), now, expiry, true));
        }
    }

    /** The configured zero-heart ban message, also used for imported eliminations. */
    public String reason() {
        final var adapter = plugin.getLifestealConfigAdapter();
        final String fallback = "You have run out of hearts.";
        final String message = adapter == null ? fallback : adapter.getString("zero-heart-ban-message", fallback);
        final EliminationSettings settings = EliminationSettings.load(adapter, plugin.getLogger());
        return ChatColor.translateAlternateColorCodes('&', message.replace("%duration%",
                settings.isTimed() ? DurationFormat.format(settings.duration().toSeconds()) : ""));
    }

    /** When an elimination starting now ends, or {@code null} when it lasts until revived. */
    public Instant expiryFrom(Instant start) {
        final EliminationSettings settings =
                EliminationSettings.load(plugin.getLifestealConfigAdapter(), plugin.getLogger());
        return settings.isTimed() ? start.plus(settings.duration()) : null;
    }

    private void writeBackup(List<String> lines) throws StorageException {
        if (lines.isEmpty()) {
            return;
        }
        try {
            Files.createDirectories(backupDirectory.toPath());
            Files.write(backupDirectory.toPath().resolve("import-" + Instant.now().toEpochMilli() + ".csv"), lines,
                    StandardCharsets.UTF_8);
        }
        catch (IOException exception) {
            throw new StorageException("Unable to back up the current hearts; nothing was imported", exception);
        }
    }
}
