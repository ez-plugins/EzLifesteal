package com.skyblockexp.ezlifesteal;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Paper reads only {@code paper-plugin.yml}; an undeclared permission defaults to operators, so both
 * descriptors must declare the same permissions.
 */
class PluginDescriptorPermissionsTest {

    @Test
    void paperDescriptorDeclaresTheSamePermissionsAsPluginYml() throws Exception {
        assertEquals(permissions("plugin.yml"), permissions("paper-plugin.yml"));
    }

    @Test
    void paperDescriptorGrantsPlayerCommandsToEveryone() throws Exception {
        final Map<String, Object> permissions = permissions("paper-plugin.yml");

        for (String node : new String[] {"lifesteal.command.base", "lifesteal.top", "lifesteal.transfer",
            "lifesteal.withdraw", "lifesteal.player"}) {
            assertEquals(true, permissions.get(node + "/default"), node);
        }
        assertEquals("op", permissions.get("lifesteal.admin/default"));
    }

    private Map<String, Object> permissions(String resource) throws IOException, InvalidConfigurationException {
        final YamlConfiguration descriptor = new YamlConfiguration();
        descriptor.options().pathSeparator('/');
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream(resource);
                Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            descriptor.load(reader);
        }
        final ConfigurationSection section = descriptor.getConfigurationSection("permissions");
        assertNotNull(section, resource + " declares no permissions");
        final Map<String, Object> values = new LinkedHashMap<>();
        section.getValues(true).forEach((key, value) -> {
            if (!(value instanceof ConfigurationSection)) {
                values.put(key, value);
            }
        });
        return values;
    }
}
