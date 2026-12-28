package com.skyblockexp.ezlifesteal.storage.sqlite;

import com.skyblockexp.ezlifesteal.model.TeamBankAccount;
import com.skyblockexp.ezlifesteal.storage.StorageException;
import com.skyblockexp.ezlifesteal.storage.repository.TeamBankRepository;
import java.util.Optional;
import java.util.UUID;

class SqliteTeamBankRepository implements TeamBankRepository {
    private final SqliteDatabase database;

    SqliteTeamBankRepository(SqliteDatabase database) {
        this.database = database;
    }

    void init() throws StorageException {
        database.update("CREATE TABLE IF NOT EXISTS team_banks (team_id TEXT PRIMARY KEY, hearts REAL NOT NULL)");
    }

    @Override
    public Optional<TeamBankAccount> loadAccount(UUID teamId) throws StorageException {
        return database.query(row -> new TeamBankAccount(teamId, row.getDouble("hearts")),
                "SELECT hearts FROM team_banks WHERE team_id = ?", teamId.toString()).stream().findFirst();
    }

    @Override
    public void saveAccount(TeamBankAccount account) throws StorageException {
        final double hearts = account.getHearts();
        database.update("INSERT OR REPLACE INTO team_banks (team_id, hearts) VALUES (?, ?)",
                account.getTeamId().toString(), Double.isFinite(hearts) && hearts > 0.0D ? hearts : 0.0D);
    }
}
