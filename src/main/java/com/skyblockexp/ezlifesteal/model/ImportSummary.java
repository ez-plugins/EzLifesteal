package com.skyblockexp.ezlifesteal.model;

import java.util.List;

/**
 * Outcome of an import or its preview.
 *
 * @param total       players found
 * @param overwritten players who already had an EzLifesteal profile
 * @param capped      players above the configured heart maximum
 * @param eliminated  players without hearts left in the source plugin
 * @param toBan       eliminated players that still need a server ban
 * @param imported    players with their new heart count
 */
public record ImportSummary(int total,
                            int overwritten,
                            int capped,
                            int eliminated,
                            List<ImportedPlayer> toBan,
                            List<ImportedPlayer> imported) {
}
