package com.skyblockexp.ezlifesteal.storage.sqlite;

import com.skyblockexp.ezlifesteal.storage.StorageException;
import com.skyblockexp.ezlifesteal.storage.provider.StorageProvider;
import com.skyblockexp.ezlifesteal.storage.repository.BanRepository;
import com.skyblockexp.ezlifesteal.storage.repository.TeamBankRepository;
import com.skyblockexp.ezlifesteal.storage.yaml.YamlStorageProvider;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Copies YAML data into a new SQLite database, so switching the storage type keeps everyone's hearts.
 * The YAML files are left in place.
 */
final class YamlDataMigration {

    private YamlDataMigration() {
    }

    static void copy(File dataFolder, StorageProvider target) throws StorageException {
        try (YamlStorageProvider source = new YamlStorageProvider(dataFolder, "players.yml")) {
            source.init();
            target.profiles().saveProfiles(source.profiles().loadTopProfiles(Integer.MAX_VALUE));
            copyBans(dataFolder, source.bans(), target.bans());
            copyTeamBanks(dataFolder, source.teamBanks(), target.teamBanks());
        }
    }

    /** Expired bans are copied too: their owners still get hearts back when they next join. */
    private static void copyBans(File dataFolder, BanRepository source, BanRepository target)
            throws StorageException {
        for (UUID id : storedIds(new File(dataFolder, "bans"))) {
            final var record = source.loadBan(id);
            if (record.isPresent()) {
                target.saveBan(record.get());
            }
        }
    }

    private static void copyTeamBanks(File dataFolder, TeamBankRepository source, TeamBankRepository target)
            throws StorageException {
        for (UUID id : storedIds(new File(dataFolder, "team-banks"))) {
            final var account = source.loadAccount(id);
            if (account.isPresent()) {
                target.saveAccount(account.get());
            }
        }
    }

    private static List<UUID> storedIds(File directory) {
        final List<UUID> ids = new ArrayList<>();
        final String[] names = directory.list((parent, name) -> name.endsWith(".yml"));
        if (names == null) {
            return ids;
        }
        for (String name : names) {
            try {
                ids.add(UUID.fromString(name.substring(0, name.length() - 4)));
            }
            catch (IllegalArgumentException ignored) {
                // Not a data file.
            }
        }
        return ids;
    }
}
