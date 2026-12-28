package com.skyblockexp.ezlifesteal.storage.yaml;

import com.skyblockexp.ezlifesteal.model.Bounty;
import com.skyblockexp.ezlifesteal.storage.StorageException;
import com.skyblockexp.ezlifesteal.storage.repository.BountyRepository;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Stores all bounties in one YAML file, replaced atomically on each save.
 */
public class YamlBountyRepository implements BountyRepository {

    private final File file;

    public YamlBountyRepository(File file) {
        this.file = file;
    }

    @Override
    public List<Bounty> loadAll() throws StorageException {
        final List<Bounty> bounties = new ArrayList<>();
        if (!file.exists()) {
            return bounties;
        }
        final YamlConfiguration configuration = new YamlConfiguration();
        try {
            configuration.load(file);
        }
        catch (IOException | InvalidConfigurationException exception) {
            throw new StorageException("Failed to read " + file.getName(), exception);
        }
        final ConfigurationSection section = configuration.getConfigurationSection("bounties");
        if (section == null) {
            return bounties;
        }
        for (String key : section.getKeys(false)) {
            final double hearts = section.getDouble(key + ".hearts");
            if (!Double.isFinite(hearts) || hearts <= 0.0D) {
                continue;
            }
            try {
                bounties.add(new Bounty(UUID.fromString(key), section.getString(key + ".name", key), hearts));
            }
            catch (IllegalArgumentException exception) {
                throw new StorageException("Invalid player id in " + file.getName() + ": " + key, exception);
            }
        }
        return bounties;
    }

    @Override
    public void saveAll(Collection<Bounty> bounties) throws StorageException {
        final YamlConfiguration configuration = new YamlConfiguration();
        for (Bounty bounty : bounties) {
            configuration.set("bounties." + bounty.targetId() + ".name", bounty.targetName());
            configuration.set("bounties." + bounty.targetId() + ".hearts", bounty.hearts());
        }
        final Path target = file.toPath();
        final Path temporary = target.resolveSibling(file.getName() + ".tmp");
        try {
            final Path parent = target.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(temporary, configuration.saveToString(), StandardCharsets.UTF_8);
            move(temporary, target);
        }
        catch (IOException exception) {
            throw new StorageException("Failed to save " + file.getName(), exception);
        }
    }

    private void move(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        }
        catch (AtomicMoveNotSupportedException ignored) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
