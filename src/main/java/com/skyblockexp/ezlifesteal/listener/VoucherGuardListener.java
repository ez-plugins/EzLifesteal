package com.skyblockexp.ezlifesteal.listener;

import com.skyblockexp.ezlifesteal.service.VoucherService;
import org.bukkit.Keyed;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantInventory;
import org.bukkit.inventory.Recipe;

/**
 * Stops heart vouchers from being used up as the ordinary items they look like.
 */
public class VoucherGuardListener implements Listener {
    private static final String OWN_NAMESPACE = "ezlifesteal";

    private final VoucherService vouchers;

    public VoucherGuardListener(VoucherService vouchers) {
        this.vouchers = vouchers;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onCraft(PrepareItemCraftEvent event) {
        if (isOwnRecipe(event.getRecipe())) {
            return;
        }
        for (ItemStack item : event.getInventory().getMatrix()) {
            if (vouchers.isVoucher(item)) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onAnvil(PrepareAnvilEvent event) {
        if (vouchers.isVoucher(event.getInventory().getItem(0))
                || vouchers.isVoucher(event.getInventory().getItem(1))) {
            event.setResult(null);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onTradeClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory() instanceof MerchantInventory)) {
            return;
        }
        final ItemStack swapped = event.getHotbarButton() >= 0 && event.getWhoClicked() instanceof Player player
                ? player.getInventory().getItem(event.getHotbarButton()) : null;
        if (vouchers.isVoucher(event.getCurrentItem()) || vouchers.isVoucher(event.getCursor())
                || vouchers.isVoucher(swapped)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onTradeDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory() instanceof MerchantInventory
                && vouchers.isVoucher(event.getOldCursor())) {
            event.setCancelled(true);
        }
    }

    /** Server owners may configure heart recipes that take vouchers as ingredients. */
    private boolean isOwnRecipe(Recipe recipe) {
        return recipe instanceof Keyed keyed && OWN_NAMESPACE.equals(keyed.getKey().getNamespace());
    }
}
