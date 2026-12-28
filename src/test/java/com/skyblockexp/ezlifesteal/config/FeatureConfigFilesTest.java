package com.skyblockexp.ezlifesteal.config;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** The shipped feature files must parse to the documented defaults, switched off. */
class FeatureConfigFilesTest {

    private YamlConfiguration load(String name) throws Exception {
        final YamlConfiguration yaml = new YamlConfiguration();
        try (var reader = new InputStreamReader(getClass().getClassLoader().getResourceAsStream(name),
                StandardCharsets.UTF_8)) {
            yaml.load(reader);
        }
        return yaml;
    }

    @Test
    void newcomerProtection() throws Exception {
        assertEquals(NewcomerProtectionSettings.disabled(),
                NewcomerProtectionSettings.from(load("newcomer-protection.yml")));
    }

    @Test
    void bounty() throws Exception {
        assertEquals(BountySettings.disabled(), BountySettings.from(load("bounty.yml")));
    }

    @Test
    void bloodMoon() throws Exception {
        final BloodMoonSettings settings = BloodMoonSettings.from(load("blood-moon.yml"));
        final BloodMoonSettings defaults = BloodMoonSettings.defaults();

        assertFalse(settings.schedule().enabled());
        assertEquals(defaults.presentation(), settings.presentation());
        assertEquals(defaults.atmosphere(), settings.atmosphere());
        assertEquals(defaults.rewards(), settings.rewards());
        assertEquals(defaults.countdown(), settings.countdown());
        assertEquals(defaults.schedule().warningMinutes(), settings.schedule().warningMinutes());
    }
}
