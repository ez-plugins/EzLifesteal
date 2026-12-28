package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.config.ConfigLoader;
import com.skyblockexp.ezlifesteal.model.SetupOption;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SetupServiceTest {
    @TempDir
    private Path directory;

    @Test
    void keepsHeartLimitsInOrderAndSavesOnlyChanges() throws Exception {
        final File core = directory.resolve("lifesteal-core.yml").toFile();
        Files.writeString(core.toPath(), "# kept\ndefault-hearts: 10.0\nmin-hearts: 10.0\nmax-hearts: 40.0\n");
        final ConfigLoader loader = mock(ConfigLoader.class);
        when(loader.resolveFile(anyString()))
                .thenAnswer(call -> directory.resolve(call.<String>getArgument(0)).toFile());
        when(loader.load(anyString())).thenAnswer(call -> YamlConfiguration.loadConfiguration(core));
        final SetupService service = new SetupService(loader);
        final Map<SetupOption, Object> draft = service.load();
        assertEquals(0, service.save(draft));

        service.adjust(draft, SetupOption.MIN_HEARTS, true);
        assertEquals(10.0D, draft.get(SetupOption.MIN_HEARTS));
        service.adjust(draft, SetupOption.BAN_DURATION, false);
        service.adjust(draft, SetupOption.TOTEMS, true);

        assertEquals(2, service.save(draft));
        final YamlConfiguration saved = YamlConfiguration.loadConfiguration(core);
        assertEquals("7d", saved.getString("elimination.duration"));
        assertEquals(false, saved.getBoolean("pvp-rules.totems", true));
        assertTrue(Files.readString(core.toPath()).contains("# kept"));
    }
}
