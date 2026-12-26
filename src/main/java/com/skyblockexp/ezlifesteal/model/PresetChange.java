package com.skyblockexp.ezlifesteal.model;

/**
 * One value a preset would change.
 *
 * @param key      the configuration key
 * @param oldValue the current value, or {@code null} if the key is absent
 * @param newValue the value defined by the preset
 */
public record PresetChange(String key, Object oldValue, Object newValue) { }
