package com.skyblockexp.ezlifesteal.model;

import java.util.UUID;

/**
 * Hearts held in escrow for whoever kills the target.
 */
public record Bounty(UUID targetId, String targetName, double hearts) {
}
