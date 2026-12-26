package com.skyblockexp.ezlifesteal.model;

import java.util.Map;

/**
 * A named set of {@code lifesteal-core.yml} values that can be applied together.
 *
 * @param name        the name used on the command line
 * @param description what the preset plays like
 * @param settings    configuration keys and their values, in file order
 */
public record Preset(String name, String description, Map<String, Object> settings) { }
