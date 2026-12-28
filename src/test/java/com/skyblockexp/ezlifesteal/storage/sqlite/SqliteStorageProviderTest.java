package com.skyblockexp.ezlifesteal.storage.sqlite;

import com.skyblockexp.ezlifesteal.model.LifestealProfile;
import com.skyblockexp.ezlifesteal.model.TeamBankAccount;
import com.skyblockexp.ezlifesteal.storage.BanRecord;
import com.skyblockexp.ezlifesteal.storage.yaml.YamlStorageProvider;
import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SqliteStorageProviderTest {
    @TempDir
    private Path directory;

    @Test
    void takesOverYamlDataOnceAndKeepsIt() throws Exception {
        final UUID player = UUID.randomUUID();
        final UUID team = UUID.randomUUID();
        final Instant expired = Instant.now().minusSeconds(60).truncatedTo(ChronoUnit.MILLIS);
        final YamlStorageProvider yaml = new YamlStorageProvider(directory.toFile(), "players.yml");
        yaml.init();
        yaml.profiles().saveProfile(new LifestealProfile(player, 7.0D));
        yaml.bans().saveBan(new BanRecord(player, "Steve", "out", "EzLifesteal", Instant.EPOCH, expired, true));
        yaml.teamBanks().saveAccount(new TeamBankAccount(team, 4.0D));

        final SqliteStorageProvider first = new SqliteStorageProvider(directory.toFile());
        first.init();
        assertEquals(7.0D, first.profiles().loadProfile(player).orElseThrow().getHearts());
        assertEquals(expired, first.bans().loadBan(player).orElseThrow().getExpiresAt());
        assertTrue(first.bans().loadActiveBans().isEmpty());
        assertEquals(4.0D, first.teamBanks().loadAccount(team).orElseThrow().getHearts());

        first.profiles().saveProfile(new LifestealProfile(player, 9.0D));
        final SqliteStorageProvider second = new SqliteStorageProvider(directory.toFile());
        second.init();
        assertEquals(9.0D, second.profiles().loadTopProfiles(5).get(0).getHearts());
        second.profiles().resetAll(10.0D);
        second.bans().removeBan(player);
        assertEquals(10.0D, second.profiles().loadProfile(player).orElseThrow().getHearts());
        assertTrue(second.bans().loadBan(player).isEmpty());
    }
}
