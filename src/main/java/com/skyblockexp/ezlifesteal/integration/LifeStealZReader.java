package com.skyblockexp.ezlifesteal.integration;

import com.skyblockexp.ezlifesteal.model.ImportedPlayer;
import com.skyblockexp.ezlifesteal.model.LifeStealZData;
import com.skyblockexp.ezlifesteal.storage.StorageException;
import com.skyblockexp.ezlifesteal.storage.mysql.MySqlStorageSupport;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Reads the {@code hearts} table of a LifeStealZ installation. It never writes to it.
 */
public class LifeStealZReader {
    /** LifeStealZ stores health points; two make a heart. */
    private static final double HEALTH_PER_HEART = 2.0D;

    private final File directory;

    public LifeStealZReader(File directory) {
        this.directory = directory;
    }

    public boolean isPresent() {
        return directory.isDirectory();
    }

    public LifeStealZData read() throws StorageException {
        final YamlConfiguration storage = YamlConfiguration.loadConfiguration(new File(directory, "storage.yml"));
        final double minHearts = YamlConfiguration.loadConfiguration(new File(directory, "config.yml"))
                .getDouble("minHearts", 0.0D);
        final String type = storage.getString("type", "SQLite").toLowerCase(Locale.ROOT);
        try (Connection connection = type.equals("sqlite") ? openSqlite() : openMySql(storage);
                PreparedStatement statement = connection.prepareStatement("SELECT uuid, name, maxhp FROM hearts");
                ResultSet rows = statement.executeQuery()) {
            final List<ImportedPlayer> players = new ArrayList<>();
            while (rows.next()) {
                final UUID uniqueId = parseUuid(rows.getString("uuid"));
                if (uniqueId != null) {
                    players.add(new ImportedPlayer(uniqueId, rows.getString("name"),
                            rows.getDouble("maxhp") / HEALTH_PER_HEART));
                }
            }
            return new LifeStealZData(players, minHearts);
        }
        catch (SQLException exception) {
            throw new StorageException("Unable to read LifeStealZ data: " + exception.getMessage(), exception);
        }
    }

    private Connection openSqlite() throws StorageException, SQLException {
        final File database = new File(directory, "userData.db");
        if (!database.isFile()) {
            throw new StorageException("No database found at " + database.getPath());
        }
        try {
            // Paper ships the driver; loading the class registers it for this plugin.
            Class.forName("org.sqlite.JDBC");
        }
        catch (ClassNotFoundException exception) {
            throw new StorageException("This server has no SQLite driver", exception);
        }
        return DriverManager.getConnection("jdbc:sqlite:" + database.getAbsolutePath());
    }

    private Connection openMySql(YamlConfiguration storage) throws SQLException {
        return new MySqlStorageSupport(storage.getString("host", "localhost"), storage.getInt("port", 3306),
                storage.getString("database", "lifestealz"), storage.getString("username", "root"),
                storage.getString("password", ""), false).connection();
    }

    private static UUID parseUuid(String text) {
        try {
            return text == null ? null : UUID.fromString(text);
        }
        catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
