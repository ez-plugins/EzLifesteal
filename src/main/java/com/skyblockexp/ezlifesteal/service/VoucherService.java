package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Recognises heart voucher items.
 */
public class VoucherService {
    private final PluginAccessor plugin;

    public VoucherService(PluginAccessor plugin) {
        this.plugin = plugin;
    }

    public boolean isVoucher(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        final ItemMeta meta = item.getItemMeta();
        return meta != null && plugin.getHeartIdFrom(meta.getPersistentDataContainer()) != null;
    }
}
