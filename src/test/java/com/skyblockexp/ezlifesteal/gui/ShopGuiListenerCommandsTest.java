package com.skyblockexp.ezlifesteal.gui;

import com.skyblockexp.ezlifesteal.EzLifestealPlugin;
import com.skyblockexp.ezlifesteal.config.MessageService;
import com.skyblockexp.ezlifesteal.heart.Heart;
import com.skyblockexp.ezlifesteal.heart.HeartRegistry;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockito.MockedStatic;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class ShopGuiListenerCommandsTest {

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void successfulPurchaseExecutesConfiguredCommands() {
        EzLifestealPlugin plugin = mock(EzLifestealPlugin.class);
        MessageService messageService = mock(MessageService.class);
        when(messageService.getPrefix()).thenReturn("[EZ] ");
        when(plugin.getMessageService()).thenReturn(messageService);

        Heart heart = mock(Heart.class);
        when(heart.createItemStack()).thenReturn(new ItemStack(Material.NETHER_STAR));
        HeartRegistry registry = mock(HeartRegistry.class);
        when(registry.getById("basic")).thenReturn(heart);
        when(plugin.getHeartRegistry()).thenReturn(registry);

        Economy economy = mock(Economy.class);
        when(economy.has(any(org.bukkit.OfflinePlayer.class), anyDouble())).thenReturn(true);
        when(economy.withdrawPlayer(any(org.bukkit.OfflinePlayer.class), anyDouble()))
                .thenReturn(new EconomyResponse(1.0, 0.0, EconomyResponse.ResponseType.SUCCESS, null));
        when(plugin.getEconomy()).thenReturn(Optional.of(economy));

        Player player = mock(Player.class);
        when(player.getName()).thenReturn("Tester");
        PlayerInventory inventory = mock(PlayerInventory.class);
        when(player.getInventory()).thenReturn(inventory);
        when(inventory.addItem(any(ItemStack[].class))).thenReturn(new HashMap<>());

        YamlConfiguration shopConfig = new YamlConfiguration();
        shopConfig.set("size", 9);
        shopConfig.set("items", List.of(Map.of("slot", 3, "heart", "basic", "price", 5.0,
                "commands", List.of("say hi {player}", "say there"))));
        when(plugin.getShopConfig()).thenReturn(shopConfig);

        ShopMenu menu = new ShopMenu(plugin, player);
        InventoryClickEvent event = mock(InventoryClickEvent.class);
        when(event.getInventory()).thenReturn(menu.getInventory());
        when(event.getRawSlot()).thenReturn(3);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class, CALLS_REAL_METHODS)) {
            bukkit.when(() -> Bukkit.dispatchCommand(any(), anyString())).thenReturn(true);

            new ShopGuiListener().onInventoryClick(event);

            bukkit.verify(() -> Bukkit.dispatchCommand(any(), eq("say hi Tester")));
            bukkit.verify(() -> Bukkit.dispatchCommand(any(), eq("say there")));
        }
    }
}
