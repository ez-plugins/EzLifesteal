package com.skyblockexp.ezlifesteal.model;

import java.util.List;

/**
 * Everything the importer needs from LifeStealZ.
 *
 * @param players   stored players, in hearts
 * @param minHearts LifeStealZ's elimination threshold, in hearts
 */
public record LifeStealZData(List<ImportedPlayer> players, double minHearts) {
}
