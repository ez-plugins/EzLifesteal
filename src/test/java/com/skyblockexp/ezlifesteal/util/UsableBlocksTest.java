package com.skyblockexp.ezlifesteal.util;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UsableBlocksTest {

    private boolean usable(Material type) {
        final Block block = mock(Block.class);
        when(block.getType()).thenReturn(type);
        return UsableBlocks.isUsable(block);
    }

    @Test
    void workstationsAndDoorsTakeTheClick() {
        assertTrue(usable(Material.CRAFTING_TABLE));
        assertTrue(usable(Material.OAK_DOOR));
    }

    @Test
    void stairsAndPlainBlocksDoNot() {
        assertFalse(usable(Material.OAK_STAIRS));
        assertFalse(usable(Material.STONE));
        assertFalse(UsableBlocks.isUsable(null));
    }
}
