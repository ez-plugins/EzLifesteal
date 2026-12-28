package com.skyblockexp.ezlifesteal.storage.sqlite;

import com.skyblockexp.ezlifesteal.storage.StorageException;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Opens connections to the SQLite file and runs the small statements the repositories need.
 */
class SqliteDatabase {
    /** Maps one result row. */
    interface RowMapper<T> {
        T map(ResultSet row) throws SQLException;
    }

    private final File file;

    SqliteDatabase(File file) {
        this.file = file;
    }

    Connection connection() throws SQLException {
        final Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath());
        try (var statement = connection.createStatement()) {
            // Ban records are written from the main thread while the storage thread may be saving.
            statement.execute("PRAGMA busy_timeout = 5000");
        }
        return connection;
    }

    void update(String sql, Object... parameters) throws StorageException {
        try (Connection connection = connection();
                PreparedStatement statement = prepare(connection, sql, parameters)) {
            statement.executeUpdate();
        }
        catch (SQLException exception) {
            throw new StorageException("SQLite write failed: " + exception.getMessage(), exception);
        }
    }

    <T> List<T> query(RowMapper<T> mapper, String sql, Object... parameters) throws StorageException {
        try (Connection connection = connection();
                PreparedStatement statement = prepare(connection, sql, parameters);
                ResultSet rows = statement.executeQuery()) {
            final List<T> results = new ArrayList<>();
            while (rows.next()) {
                results.add(mapper.map(rows));
            }
            return results;
        }
        catch (SQLException exception) {
            throw new StorageException("SQLite read failed: " + exception.getMessage(), exception);
        }
    }

    private PreparedStatement prepare(Connection connection, String sql, Object[] parameters) throws SQLException {
        final PreparedStatement statement = connection.prepareStatement(sql);
        for (int index = 0; index < parameters.length; index++) {
            statement.setObject(index + 1, parameters[index]);
        }
        return statement;
    }
}
