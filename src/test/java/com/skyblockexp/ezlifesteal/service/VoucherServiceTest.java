package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.listener.VoucherGuardListener;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class VoucherServiceTest {

    @Test
    void vanillaCraftingWithAVoucherGivesNoResult() {
        final CraftingInventory grid = craftWith("basic");

        verify(grid).setResult(null);
    }

    @Test
    void ordinaryItemsCraftAsUsual() {
        final CraftingInventory grid = craftWith(null);

        verify(grid, never()).setResult(null);
    }

    private CraftingInventory craftWith(String heartId) {
        final PluginAccessor plugin = mock(PluginAccessor.class);
        when(plugin.getHeartIdFrom(any())).thenReturn(heartId);
        final ItemStack item = mock(ItemStack.class);
        when(item.hasItemMeta()).thenReturn(true);
        when(item.getItemMeta()).thenReturn(mock(ItemMeta.class));
        final CraftingInventory grid = mock(CraftingInventory.class);
        when(grid.getMatrix()).thenReturn(new ItemStack[] {null, item});
        final PrepareItemCraftEvent event = mock(PrepareItemCraftEvent.class);
        when(event.getInventory()).thenReturn(grid);
        new VoucherGuardListener(new VoucherService(plugin)).onCraft(event);
        return grid;
    }
}
