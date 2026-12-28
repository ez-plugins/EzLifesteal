package com.skyblockexp.ezlifesteal.gui;

import com.skyblockexp.ezlifesteal.model.Preset;
import com.skyblockexp.ezlifesteal.model.SetupOption;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.service.SetupService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * The {@code /lifesteal setup} inventory. Changes are a draft until the save button is clicked.
 */
public class SetupMenu implements InventoryHolder {
    static final int SIZE = 36;

    static final int PRESET_ROW = 18;

    static final int SAVE_SLOT = 31;

    static final int CLOSE_SLOT = 35;

    private final PluginAccessor plugin;

    private final SetupService service;

    private final Map<SetupOption, Object> draft;

    private final List<Preset> presets;

    private Inventory inventory;

    public SetupMenu(PluginAccessor plugin, SetupService service, List<Preset> presets) {
        this.plugin = plugin;
        this.service = service;
        this.presets = presets.size() > 9 ? presets.subList(0, 9) : presets;
        this.draft = service.load();
    }

    @Override
    public Inventory getInventory() {
        if (inventory == null) {
            inventory = Bukkit.createInventory(this, SIZE, "Lifesteal setup");
            render();
        }
        return inventory;
    }

    PluginAccessor plugin() {
        return plugin;
    }

    SetupService service() {
        return service;
    }

    Map<SetupOption, Object> draft() {
        return draft;
    }

    /** Applies a click and returns whether the menu needs redrawing. */
    boolean click(int slot, boolean rightClick) {
        final SetupOption[] options = SetupOption.values();
        if (slot >= 0 && slot < options.length) {
            service.adjust(draft, options[slot], !rightClick);
            return true;
        }
        final int preset = slot - PRESET_ROW;
        if (preset >= 0 && preset < presets.size()) {
            service.use(draft, presets.get(preset).settings());
            return true;
        }
        return false;
    }

    void render() {
        final SetupOption[] options = SetupOption.values();
        for (int slot = 0; slot < options.length; slot++) {
            inventory.setItem(slot, optionItem(options[slot]));
        }
        for (int index = 0; index < presets.size(); index++) {
            final Preset preset = presets.get(index);
            inventory.setItem(PRESET_ROW + index, item(Material.BOOK, ChatColor.GOLD + "Preset: " + preset.name(),
                    ChatColor.GRAY + preset.description(), ChatColor.YELLOW + "Click to fill in its values"));
        }
        inventory.setItem(SAVE_SLOT, item(Material.EMERALD_BLOCK, ChatColor.GREEN + "Save and apply",
                ChatColor.GRAY + "The old file is kept as lifesteal-core.yml.bak"));
        inventory.setItem(CLOSE_SLOT, item(Material.BARRIER, ChatColor.RED + "Close without saving"));
    }

    private ItemStack optionItem(SetupOption option) {
        final Object value = draft.get(option);
        final List<String> lore = new ArrayList<>();
        Material material = Material.REDSTONE;
        String shown = String.valueOf(value);
        switch (option.kind()) {
            case TOGGLE -> {
                final boolean on = Boolean.parseBoolean(shown);
                material = on ? Material.LIME_DYE : Material.GRAY_DYE;
                shown = on ? "on" : "off";
                lore.add(ChatColor.GRAY + "Click to switch");
            }
            case DURATION -> {
                material = Material.CLOCK;
                shown = "0".equals(shown) ? "until revived" : shown;
                lore.add(ChatColor.GRAY + "Left click: longer, right click: shorter");
            }
            case NUMBER -> {
                if (value instanceof Number number) {
                    final double hearts = number.doubleValue();
                    shown = hearts % 1 == 0 ? Long.toString((long) hearts) : Double.toString(hearts);
                }
                lore.add(ChatColor.GRAY + "Left click: more, right click: less");
            }
        }
        return item(material, ChatColor.YELLOW + option.label() + ": " + ChatColor.WHITE + shown,
                lore.toArray(String[]::new));
    }

    private static ItemStack item(Material material, String name, String... lore) {
        final ItemStack item = new ItemStack(material);
        final ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(List.of(lore));
            item.setItemMeta(meta);
        }
        return item;
    }
}
