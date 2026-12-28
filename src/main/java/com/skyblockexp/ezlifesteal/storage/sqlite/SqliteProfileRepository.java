package com.skyblockexp.ezlifesteal.storage.sqlite;

import com.skyblockexp.ezlifesteal.model.LifestealProfile;
import com.skyblockexp.ezlifesteal.storage.StorageException;
import com.skyblockexp.ezlifesteal.storage.repository.ProfileRepository;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

class SqliteProfileRepository implements ProfileRepository {
    private static final String SAVE = "INSERT OR REPLACE INTO players (uuid, hearts) VALUES (?, ?)";

    private final SqliteDatabase database;

    SqliteProfileRepository(SqliteDatabase database) {
        this.database = database;
    }

    void init() throws StorageException {
        database.update("CREATE TABLE IF NOT EXISTS players (uuid TEXT PRIMARY KEY, hearts REAL NOT NULL)");
    }

    @Override
    public Optional<LifestealProfile> loadProfile(UUID uniqueId) throws StorageException {
        return database.query(row -> new LifestealProfile(uniqueId, row.getDouble("hearts")),
                "SELECT hearts FROM players WHERE uuid = ?", uniqueId.toString()).stream().findFirst();
    }

    @Override
    public void saveProfile(LifestealProfile profile) throws StorageException {
        database.update(SAVE, profile.getUniqueId().toString(), profile.getHearts());
    }

    /** Saves in one transaction, so imports and migrations do not sync the disk once per player. */
    @Override
    public void saveProfiles(Collection<LifestealProfile> profiles) throws StorageException {
        try (Connection connection = database.connection();
                PreparedStatement statement = connection.prepareStatement(SAVE)) {
            connection.setAutoCommit(false);
            for (LifestealProfile profile : profiles) {
                statement.setString(1, profile.getUniqueId().toString());
                statement.setDouble(2, profile.getHearts());
                statement.addBatch();
            }
            statement.executeBatch();
            connection.commit();
        }
        catch (SQLException exception) {
            throw new StorageException("Unable to save profiles to SQLite", exception);
        }
    }

    @Override
    public List<LifestealProfile> loadTopProfiles(int limit) throws StorageException {
        if (limit <= 0) {
            return List.of();
        }
        return database.query(
                row -> new LifestealProfile(UUID.fromString(row.getString("uuid")), row.getDouble("hearts")),
                "SELECT uuid, hearts FROM players ORDER BY hearts DESC LIMIT ?", limit);
    }

    @Override
    public void resetAll(double defaultHearts) throws StorageException {
        database.update("UPDATE players SET hearts = ?", defaultHearts);
    }
}
