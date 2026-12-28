package com.skyblockexp.ezlifesteal.gui;

import com.skyblockexp.ezlifesteal.compat.AdapterSupport;
import java.io.IOException;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

/**
 * Handles clicks in the {@link SetupMenu}.
 */
public class SetupGuiListener implements Listener {
    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof SetupMenu menu)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)
                || event.getRawSlot() < 0 || event.getRawSlot() >= SetupMenu.SIZE) {
            return;
        }
        // The permission may have been taken away while the menu was open.
        if (!player.hasPermission("lifesteal.setup") && !player.hasPermission("lifesteal.admin")) {
            return;
        }
        if (event.getRawSlot() == SetupMenu.SAVE_SLOT) {
            AdapterSupport.runForPlayer(menu.plugin().getPlugin(), player, () -> save(menu, player));
        }
        else if (event.getRawSlot() == SetupMenu.CLOSE_SLOT) {
            AdapterSupport.runForPlayer(menu.plugin().getPlugin(), player, player::closeInventory);
        }
        else if (menu.click(event.getRawSlot(), event.isRightClick())) {
            menu.render();
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof SetupMenu) {
            event.setCancelled(true);
        }
    }

    private void save(SetupMenu menu, Player player) {
        player.closeInventory();
        final int changed;
        try {
            changed = menu.service().save(menu.draft());
        }
        catch (IOException exception) {
            menu.plugin().getLogger().severe("Failed to save the setup menu changes: " + exception.getMessage());
            player.sendMessage(ChatColor.RED + "Could not save the settings. See the console for details.");
            return;
        }
        if (changed == 0) {
            player.sendMessage(ChatColor.GRAY + "Nothing changed.");
            return;
        }
        menu.plugin().reloadPlugin(player);
        player.sendMessage(ChatColor.GREEN + "Saved " + changed + " setting(s). World overrides in "
                + "lifesteal-worlds.yml still apply.");
    }
}
