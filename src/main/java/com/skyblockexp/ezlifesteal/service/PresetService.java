package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.config.ConfigLoader;
import com.skyblockexp.ezlifesteal.model.Preset;
import com.skyblockexp.ezlifesteal.model.PresetChange;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Reads gameplay presets from {@code presets.yml} and writes them to {@code lifesteal-core.yml}.
 */
public class PresetService {

    private static final String PRESETS_FILE = "presets.yml";

    private static final String CORE_FILE = "lifesteal-core.yml";

    private final ConfigLoader configLoader;

    public PresetService(ConfigLoader configLoader) {
        this.configLoader = configLoader;
    }

    /** Returns every preset that defines at least one setting, in file order. */
    public List<Preset> list() {
        final ConfigurationSection root = configLoader.load(PRESETS_FILE).getConfigurationSection("presets");
        if (root == null) {
            return List.of();
        }
        final List<Preset> presets = new ArrayList<>();
        for (String name : root.getKeys(false)) {
            final ConfigurationSection settings = root.getConfigurationSection(name + ".settings");
            if (settings == null) {
                continue;
            }
            final Map<String, Object> values = new LinkedHashMap<>();
            settings.getValues(true).forEach((key, value) -> {
                if (!(value instanceof ConfigurationSection)) {
                    values.put(key, value);
                }
            });
            if (!values.isEmpty()) {
                presets.add(new Preset(name, root.getString(name + ".description", ""),
                        Collections.unmodifiableMap(values)));
            }
        }
        return List.copyOf(presets);
    }

    /** Finds a preset by name, ignoring case. */
    public Optional<Preset> find(String name) {
        return list().stream().filter(preset -> preset.name().equalsIgnoreCase(name)).findFirst();
    }

    /** Returns the values that applying the preset would change. */
    public List<PresetChange> preview(Preset preset) {
        return diff(configLoader.load(CORE_FILE), preset);
    }

    /**
     * Writes the preset to {@code lifesteal-core.yml}, keeping the previous file as a {@code .bak} copy.
     * Nothing is written when the file already matches. The caller is responsible for reloading.
     */
    public List<PresetChange> apply(Preset preset) throws IOException {
        final File file = configLoader.resolveFile(CORE_FILE);
        final YamlConfiguration core = configLoader.load(CORE_FILE);
        final List<PresetChange> changes = diff(core, preset);
        if (changes.isEmpty()) {
            return changes;
        }
        if (file.exists()) {
            Files.copy(file.toPath(), configLoader.resolveFile(CORE_FILE + ".bak").toPath(),
                    StandardCopyOption.REPLACE_EXISTING);
        }
        changes.forEach(change -> core.set(change.key(), change.newValue()));
        core.save(file);
        return changes;
    }

    private List<PresetChange> diff(YamlConfiguration core, Preset preset) {
        final List<PresetChange> changes = new ArrayList<>();
        preset.settings().forEach((key, value) -> {
            final Object current = core.get(key);
            if (!sameValue(current, value)) {
                changes.add(new PresetChange(key, current, value));
            }
        });
        return changes;
    }

    private boolean sameValue(Object current, Object wanted) {
        if (current instanceof Number first && wanted instanceof Number second) {
            return Double.compare(first.doubleValue(), second.doubleValue()) == 0;
        }
        return Objects.equals(current, wanted);
    }
}
