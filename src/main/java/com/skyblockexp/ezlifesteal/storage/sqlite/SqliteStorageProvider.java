package com.skyblockexp.ezlifesteal.storage.sqlite;

import com.skyblockexp.ezlifesteal.storage.StorageException;
import com.skyblockexp.ezlifesteal.storage.provider.StorageProvider;
import com.skyblockexp.ezlifesteal.storage.repository.BanRepository;
import com.skyblockexp.ezlifesteal.storage.repository.ProfileRepository;
import com.skyblockexp.ezlifesteal.storage.repository.TeamBankRepository;
import java.io.File;

/**
 * Single-file database storage in {@code data/lifesteal.db}. A new database takes over existing YAML data.
 */
public class SqliteStorageProvider implements StorageProvider {
    private final File dataFolder;

    private final File file;

    private final SqliteProfileRepository profileRepository;

    private final SqliteBanRepository banRepository;

    private final SqliteTeamBankRepository teamBankRepository;

    public SqliteStorageProvider(File dataFolder) {
        this.dataFolder = dataFolder;
        this.file = new File(dataFolder, "lifesteal.db");
        final SqliteDatabase database = new SqliteDatabase(file);
        this.profileRepository = new SqliteProfileRepository(database);
        this.banRepository = new SqliteBanRepository(database);
        this.teamBankRepository = new SqliteTeamBankRepository(database);
    }

    @Override
    public void init() throws StorageException {
        try {
            // Paper ships the driver; loading the class registers it for this plugin.
            Class.forName("org.sqlite.JDBC");
        }
        catch (ClassNotFoundException exception) {
            throw new StorageException("This server has no SQLite driver", exception);
        }
        if (!dataFolder.isDirectory() && !dataFolder.mkdirs()) {
            throw new StorageException("Unable to create " + dataFolder.getAbsolutePath());
        }
        final boolean created = !file.exists();
        profileRepository.init();
        banRepository.init();
        teamBankRepository.init();
        if (created) {
            migrate();
        }
    }

    private void migrate() throws StorageException {
        try {
            YamlDataMigration.copy(dataFolder, this);
        }
        catch (StorageException | RuntimeException exception) {
            // A half-filled database would never be filled again.
            if (!file.delete()) {
                file.deleteOnExit();
            }
            throw new StorageException("Unable to copy the YAML data into SQLite", exception);
        }
    }

    @Override
    public ProfileRepository profiles() {
        return profileRepository;
    }

    @Override
    public BanRepository bans() {
        return banRepository;
    }

    @Override
    public TeamBankRepository teamBanks() {
        return teamBankRepository;
    }

    @Override
    public void close() {
        // Connections are opened per operation.
    }
}
