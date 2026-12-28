package com.skyblockexp.ezlifesteal.command;

import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CommandRegistryParityTest {

    @Test
    void newAndTeamBankSubcommandsAreListed() {
        final Player player = mock(Player.class);
        when(player.hasPermission(anyString())).thenReturn(true);

        final var allowed = LifestealCommand.listAllowedSubcommands(player);

        for (String name : new String[] {"bounty", "bloodmoon", "protection", "teambank", "teambank-admin"}) {
            assertTrue(allowed.contains(name), name);
        }
    }
}
