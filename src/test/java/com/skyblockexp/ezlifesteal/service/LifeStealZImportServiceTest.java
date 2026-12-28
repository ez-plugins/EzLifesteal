package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.integration.LifeStealZReader;
import com.skyblockexp.ezlifesteal.model.ImportSummary;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.storage.BanRecord;
import com.skyblockexp.ezlifesteal.storage.repository.BanRepository;
import com.skyblockexp.ezlifesteal.storage.repository.ProfileRepository;
import java.io.File;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LifeStealZImportServiceTest {
    @TempDir
    private Path directory;

    private final ProfileRepository profiles = mock(ProfileRepository.class);

    private final BanRepository bans = mock(BanRepository.class);

    @Test
    void previewChangesNothingAndApplyImportsHeartsAndEliminations() throws Exception {
        final UUID capped = UUID.randomUUID();
        final UUID eliminated = UUID.randomUUID();
        createDatabase(capped, eliminated);
        final LifeStealZImportService service = service();

        final ImportSummary preview = service.preview();
        assertEquals(2, preview.total());
        verify(profiles, never()).saveProfiles(any());

        final ImportSummary applied = service.apply();
        assertEquals(1, applied.capped());
        assertEquals(1, applied.eliminated());
        assertEquals(20.0D, applied.imported().stream()
                .filter(player -> player.uniqueId().equals(capped)).findFirst().orElseThrow().hearts());
        final ArgumentCaptor<BanRecord> ban = ArgumentCaptor.forClass(BanRecord.class);
        verify(bans).saveBan(ban.capture());
        assertEquals(eliminated, ban.getValue().getUniqueId());
    }

    private void createDatabase(UUID capped, UUID eliminated) throws Exception {
        Class.forName("org.sqlite.JDBC");
        try (Connection connection = DriverManager.getConnection(
                "jdbc:sqlite:" + directory.resolve("userData.db"));
                Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE hearts (uuid CHAR(36) PRIMARY KEY, name VARCHAR(64), maxhp FLOAT)");
            statement.executeUpdate("INSERT INTO hearts VALUES ('" + capped + "', 'Alex', 60.0)");
            statement.executeUpdate("INSERT INTO hearts VALUES ('" + eliminated + "', 'Steve', 0.0)");
        }
    }

    private LifeStealZImportService service() throws Exception {
        final PluginAccessor plugin = mock(PluginAccessor.class);
        final LifestealManager manager = mock(LifestealManager.class);
        when(manager.getMinHearts()).thenReturn(1.0D);
        when(manager.getMaxHearts()).thenReturn(20.0D);
        when(manager.getLoadedProfile(any())).thenReturn(Optional.empty());
        when(plugin.getLifestealManager()).thenReturn(manager);
        when(plugin.getProfileRepository()).thenReturn(profiles);
        when(plugin.getBanRepository()).thenReturn(bans);
        when(plugin.isBanWhenZeroHearts(null)).thenReturn(true);
        when(plugin.getPluginName()).thenReturn("EzLifesteal");
        when(plugin.getLogger()).thenReturn(Logger.getAnonymousLogger());
        when(profiles.loadProfile(any())).thenReturn(Optional.empty());
        return new LifeStealZImportService(plugin, new LifeStealZReader(directory.toFile()),
                new File(directory.toFile(), "backups"));
    }
}
