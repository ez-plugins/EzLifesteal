package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.config.ConfigLoader;
import com.skyblockexp.ezlifesteal.model.Preset;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Exercises the shipped presets against the shipped core configuration. */
class PresetServiceTest {

    @TempDir
    Path folder;

    private PresetService service;

    @BeforeEach
    void setUp() throws IOException {
        final ConfigLoader loader = mock(ConfigLoader.class);
        for (String name : List.of("presets.yml", "lifesteal-core.yml")) {
            try (InputStream resource = getClass().getClassLoader().getResourceAsStream(name)) {
                Files.copy(resource, folder.resolve(name));
            }
        }
        when(loader.resolveFile(anyString()))
                .thenAnswer(call -> folder.resolve(call.<String>getArgument(0)).toFile());
        when(loader.load(anyString())).thenAnswer(call ->
                YamlConfiguration.loadConfiguration(folder.resolve(call.<String>getArgument(0)).toFile()));
        service = new PresetService(loader);
    }

    @Test
    void shippedDefaultsMatchTheLifestealPreset() {
        final Preset lifesteal = service.find("LifeSteal").orElseThrow();

        assertEquals(List.of(), service.preview(lifesteal));
        assertEquals(List.of("lifesteal", "casual", "hardcore"),
                service.list().stream().map(Preset::name).toList());
    }

    @Test
    void applyWritesValuesKeepsCommentsAndBacksUp() throws IOException {
        final File core = folder.resolve("lifesteal-core.yml").toFile();

        service.apply(service.find("casual").orElseThrow());

        final YamlConfiguration applied = YamlConfiguration.loadConfiguration(core);
        assertFalse(applied.getBoolean("ban-when-zero-hearts"));
        assertEquals(6.0, applied.getDouble("min-hearts"));
        assertTrue(Files.readString(core.toPath()).contains("# EzLifesteal - Core gameplay settings"));
        assertTrue(YamlConfiguration.loadConfiguration(folder.resolve("lifesteal-core.yml.bak").toFile())
                .getBoolean("ban-when-zero-hearts"));
    }

    @Test
    void applyingMatchingPresetWritesNothing() throws IOException {
        service.apply(service.find("lifesteal").orElseThrow());

        assertFalse(Files.exists(folder.resolve("lifesteal-core.yml.bak")));
    }
}
