package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.heart.Heart;
import com.skyblockexp.ezlifesteal.heart.HeartRegistry;
import com.skyblockexp.ezlifesteal.model.LifestealProfile;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HeartWithdrawAmountTest {

    private final UUID playerId = UUID.randomUUID();

    private final Player player = mock(Player.class);

    private final LifestealManager manager = mock(LifestealManager.class);

    private final HeartRegistry registry = mock(HeartRegistry.class);

    private final ItemStack voucher = mock(ItemStack.class);

    private final LifestealProfile profile = new LifestealProfile(playerId, 10.0D);

    private HeartWithdrawService.WithdrawResult withdraw(int count) {
        final Heart heart = mock(Heart.class);
        when(heart.getHearts()).thenReturn(1.0D);
        when(heart.getId()).thenReturn("basic");
        when(heart.createItemStack()).thenReturn(voucher);
        when(voucher.getMaxStackSize()).thenReturn(64);
        final PlayerInventory inventory = mock(PlayerInventory.class);
        when(inventory.addItem(any(ItemStack.class))).thenReturn(new java.util.HashMap<>(Map.of()));
        when(player.getInventory()).thenReturn(inventory);
        when(player.getUniqueId()).thenReturn(playerId);
        when(manager.getLoadedProfile(playerId)).thenReturn(Optional.of(profile));
        when(manager.getMinHearts()).thenReturn(1.0D);
        when(registry.getById("basic")).thenReturn(heart);
        return new HeartWithdrawService().withdraw(player, manager, registry, count);
    }

    @Test
    void takesEveryRequestedHeartAsOneStack() {
        assertEquals(HeartWithdrawService.Status.SUCCESS, withdraw(3).status());
        assertEquals(7.0D, profile.getHearts());
        verify(voucher).setAmount(3);
    }

    @Test
    void takesNothingWhenTheWholeAmountIsNotAffordable() {
        assertEquals(HeartWithdrawService.Status.INSUFFICIENT_HEARTS, withdraw(10).status());
        assertEquals(10.0D, profile.getHearts());
    }
}
