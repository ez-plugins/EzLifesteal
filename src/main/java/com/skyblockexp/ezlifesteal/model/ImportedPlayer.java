package com.skyblockexp.ezlifesteal.model;

import java.util.UUID;

/**
 * A player read from another lifesteal plugin.
 */
public record ImportedPlayer(UUID uniqueId, String name, double hearts) {
}
