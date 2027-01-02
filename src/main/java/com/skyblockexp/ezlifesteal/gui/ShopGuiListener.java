package com.skyblockexp.ezlifesteal.gui;

import com.skyblockexp.ezlifesteal.config.Messages;
import com.skyblockexp.ezlifesteal.compat.AdapterSupport;
import com.skyblockexp.ezlifesteal.heart.Heart;
import com.skyblockexp.ezlifesteal.model.ShopOffer;
import com.skyblockexp.ezlifesteal.util.NumberFormatUtil;
import java.math.BigDecimal;
import java.math.RoundingMode;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class ShopGuiListener implements Listener {
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof ShopMenu menu)) {
            return;
        }
        event.setCancelled(true);
        // Only the shop's own slots can be bought. Item lore and data are player-controlled and are never read.
        final ShopOffer offer = menu.offerAt(event.getRawSlot()).orElse(null);
        if (offer == null) {
            return;
        }
        final String heartId = offer.heartId();
        final double price = offer.price();
        final int quantity = offer.quantity();
        final var plugin = menu.plugin;
        final var player = menu.viewer;
        if (!Double.isFinite(price) || price < 0.0) {
            tell(menu, "shop-invalid-price", "", "This item has an invalid price and cannot be purchased.");
            return;
        }
        final double chargeAmount = roundCurrency(price);
        final Economy economy = plugin.getEconomy().orElse(null);
        if (economy == null) {
            tell(menu, "shop-no-economy", "", "Currency support is unavailable on this server.");
            return;
        }
        try {
            if (!economy.has(player, chargeAmount)) {
                tell(menu, "shop-insufficient-funds", NumberFormatUtil.formatCompact(chargeAmount),
                        "You do not have enough funds to purchase this item. Price: "
                                + NumberFormatUtil.formatCompact(chargeAmount) + ".");
                return;
            }
        }
        catch (Throwable throwable) {
            tell(menu, "shop-no-economy", "", "Currency support is unavailable on this server.");
            return;
        }
        final var r = economy.withdrawPlayer(player, chargeAmount);
        if (r != null && r.transactionSuccess()) {
            final Heart heart = plugin.getHeartRegistry().getById(heartId);
            if (heart != null) {
                final ItemStack toGive = heart.createItemStack();
                toGive.setAmount(Math.max(1, Math.min(toGive.getMaxStackSize(), quantity)));
                final var leftover = player.getInventory().addItem(toGive);
                if (!leftover.isEmpty()) {
                    AdapterSupport.dropItemLeftoversAtPlayer(plugin, player, leftover);
                }
                tell(menu, "shop-purchased", NumberFormatUtil.formatCompact(chargeAmount), "Purchase successful for " + NumberFormatUtil.formatCompact(chargeAmount) + ".");
                for (String cmd : offer.commands()) {
                    if (cmd.isBlank()) {
                        continue;
                    }
                    final String resolved = cmd.replace("{player}", player.getName());
                    org.bukkit.Bukkit.dispatchCommand(org.bukkit.Bukkit.getConsoleSender(), resolved);
                }
            }
            else {
                tell(menu, "shop-item-unavailable", "", "This item is no longer available.");
            }
        }
        else {
            tell(menu, "shop-payment-failed", NumberFormatUtil.formatCompact(chargeAmount), "Failed to withdraw funds for purchase of "
                    + NumberFormatUtil.formatCompact(chargeAmount) + ".");
        }
    }

    private void tell(ShopMenu menu, String key, String price, String fallback) {
        Messages.send(menu.plugin.getMessageService(), menu.viewer, key, java.util.Map.of("price", price),
                menu.plugin.getMessageService().getPrefix() + fallback);
    }

    private double roundCurrency(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
