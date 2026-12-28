package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.config.ConfigLoader;
import com.skyblockexp.ezlifesteal.model.SetupOption;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Edits a draft of the lifesteal-core.yml settings shown in the setup menu and writes it back.
 */
public class SetupService {
    private static final String CORE_FILE = "lifesteal-core.yml";

    private static final List<String> DURATIONS = List.of("0", "1h", "6h", "12h", "24h", "3d", "7d");

    private static final double HEART_LIMIT = 200.0D;

    private final ConfigLoader configLoader;

    public SetupService(ConfigLoader configLoader) {
        this.configLoader = configLoader;
    }

    public Map<SetupOption, Object> load() {
        final YamlConfiguration core = configLoader.load(CORE_FILE);
        final Map<SetupOption, Object> draft = new EnumMap<>(SetupOption.class);
        for (SetupOption option : SetupOption.values()) {
            draft.put(option, core.get(option.key(), option.fallback()));
        }
        return draft;
    }

    /** Copies the values a preset defines into the draft. */
    public void use(Map<SetupOption, Object> draft, Map<String, Object> presetValues) {
        for (SetupOption option : SetupOption.values()) {
            final Object value = presetValues.get(option.key());
            if (value != null) {
                draft.put(option, value);
            }
        }
    }

    /** Moves an option one step up or down; switches flip and durations cycle. */
    public void adjust(Map<SetupOption, Object> draft, SetupOption option, boolean up) {
        final Object current = draft.get(option);
        switch (option.kind()) {
            case TOGGLE -> draft.put(option, !Boolean.parseBoolean(String.valueOf(current)));
            case DURATION -> {
                final int index = DURATIONS.indexOf(String.valueOf(current));
                final int next = index < 0 ? 0 : Math.floorMod(index + (up ? 1 : -1), DURATIONS.size());
                draft.put(option, DURATIONS.get(next));
            }
            case NUMBER -> {
                final double value = number(current) + (up ? option.step() : -option.step());
                draft.put(option, Math.max(lowest(draft, option), Math.min(highest(draft, option), value)));
            }
        }
    }

    /**
     * Writes the settings that differ, keeping the previous file as a {@code .bak} copy.
     *
     * @return how many settings changed; the caller reloads when it is above zero
     */
    public int save(Map<SetupOption, Object> draft) throws IOException {
        final File file = configLoader.resolveFile(CORE_FILE);
        final YamlConfiguration core = configLoader.load(CORE_FILE);
        int changed = 0;
        for (Map.Entry<SetupOption, Object> entry : draft.entrySet()) {
            final SetupOption option = entry.getKey();
            if (!same(core.get(option.key(), option.fallback()), entry.getValue())) {
                core.set(option.key(), entry.getValue());
                changed++;
            }
        }
        if (changed > 0) {
            if (file.exists()) {
                Files.copy(file.toPath(), configLoader.resolveFile(CORE_FILE + ".bak").toPath(),
                        StandardCopyOption.REPLACE_EXISTING);
            }
            core.save(file);
        }
        return changed;
    }

    /** Keeps lowest <= starting <= most hearts. */
    private double lowest(Map<SetupOption, Object> draft, SetupOption option) {
        return switch (option) {
            case DEFAULT_HEARTS -> number(draft.get(SetupOption.MIN_HEARTS));
            case MAX_HEARTS -> number(draft.get(SetupOption.DEFAULT_HEARTS));
            default -> option.step();
        };
    }

    private double highest(Map<SetupOption, Object> draft, SetupOption option) {
        return switch (option) {
            case DEFAULT_HEARTS -> number(draft.get(SetupOption.MAX_HEARTS));
            case MIN_HEARTS -> number(draft.get(SetupOption.DEFAULT_HEARTS));
            default -> HEART_LIMIT;
        };
    }

    private static double number(Object value) {
        return value instanceof Number number ? number.doubleValue() : 0.0D;
    }

    private static boolean same(Object first, Object second) {
        if (first instanceof Number a && second instanceof Number b) {
            return Double.compare(a.doubleValue(), b.doubleValue()) == 0;
        }
        return Objects.equals(String.valueOf(first), String.valueOf(second));
    }
}
