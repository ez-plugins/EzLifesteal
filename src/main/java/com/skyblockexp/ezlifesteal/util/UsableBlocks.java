package com.skyblockexp.ezlifesteal.util;

import java.util.List;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.inventory.InventoryHolder;

/**
 * Blocks that do something when right-clicked. Bukkit's "interactable" flag is not used because it also covers
 * stairs and fences.
 */
public final class UsableBlocks {
    private static final Set<String> NAMES = Set.of("CRAFTING_TABLE", "ENCHANTING_TABLE", "ENDER_CHEST", "ANVIL",
            "CHIPPED_ANVIL", "DAMAGED_ANVIL", "GRINDSTONE", "SMITHING_TABLE", "STONECUTTER", "LOOM",
            "CARTOGRAPHY_TABLE", "BEACON", "LEVER");

    private static final List<String> SUFFIXES = List.of("_DOOR", "_TRAPDOOR", "_BUTTON", "_FENCE_GATE", "_BED",
            "_SIGN");

    private UsableBlocks() {
    }

    public static boolean isUsable(Block block) {
        if (block == null) {
            return false;
        }
        final Material type = block.getType();
        if (type == null) {
            return false;
        }
        final String name = type.name();
        return NAMES.contains(name) || SUFFIXES.stream().anyMatch(name::endsWith)
                || block.getState() instanceof InventoryHolder;
    }
}
