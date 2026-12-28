package com.skyblockexp.ezlifesteal.storage.sqlite;

import com.skyblockexp.ezlifesteal.storage.BanRecord;
import com.skyblockexp.ezlifesteal.storage.StorageException;
import com.skyblockexp.ezlifesteal.storage.repository.BanRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Ban records with times stored as epoch milliseconds.
 */
class SqliteBanRepository implements BanRepository {
    private static final String COLUMNS = "uuid, player_name, reason, source, created_at, expires_at, active";

    private final SqliteDatabase database;

    SqliteBanRepository(SqliteDatabase database) {
        this.database = database;
    }

    void init() throws StorageException {
        database.update("CREATE TABLE IF NOT EXISTS bans (uuid TEXT PRIMARY KEY, player_name TEXT, reason TEXT, "
                + "source TEXT, created_at INTEGER NOT NULL, expires_at INTEGER, active INTEGER NOT NULL)");
    }

    @Override
    public void saveBan(BanRecord record) throws StorageException {
        database.update("INSERT OR REPLACE INTO bans (" + COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?, ?)",
                record.getUniqueId().toString(), record.getPlayerName(), record.getReason(), record.getSource(),
                record.getCreatedAt().toEpochMilli(),
                record.getExpiresAt() == null ? null : record.getExpiresAt().toEpochMilli(),
                record.isActive() ? 1 : 0);
    }

    @Override
    public void removeBan(UUID uniqueId) throws StorageException {
        database.update("DELETE FROM bans WHERE uuid = ?", uniqueId.toString());
    }

    @Override
    public Optional<BanRecord> loadBan(UUID uniqueId) throws StorageException {
        return database.query(this::map, "SELECT " + COLUMNS + " FROM bans WHERE uuid = ?", uniqueId.toString())
                .stream().findFirst();
    }

    @Override
    public List<BanRecord> loadActiveBans() throws StorageException {
        return database.query(this::map, "SELECT " + COLUMNS
                + " FROM bans WHERE active = 1 AND (expires_at IS NULL OR expires_at > ?)",
                Instant.now().toEpochMilli());
    }

    private BanRecord map(ResultSet row) throws SQLException {
        final long expires = row.getLong("expires_at");
        final Instant expiresAt = row.wasNull() ? null : Instant.ofEpochMilli(expires);
        return new BanRecord(UUID.fromString(row.getString("uuid")), row.getString("player_name"),
                row.getString("reason"), row.getString("source"),
                Instant.ofEpochMilli(row.getLong("created_at")), expiresAt, row.getInt("active") == 1);
    }
}
