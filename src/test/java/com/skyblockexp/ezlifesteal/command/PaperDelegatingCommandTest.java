package com.skyblockexp.ezlifesteal.command;

import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PaperDelegatingCommandTest {
    @Test
    void delegatesToUpdatedExecutorAfterReload() {
        Plugin plugin = mock(Plugin.class);
        CommandExecutor initial = mock(CommandExecutor.class);
        CommandExecutor updated = mock(CommandExecutor.class);
        CommandSender sender = mock(CommandSender.class);
        when(sender.hasPermission("lifesteal.command.base")).thenReturn(true);
        PaperDelegatingCommand command = new PaperDelegatingCommand(plugin, "hearts", initial, null);
        String[] args = new String[0];
        when(updated.onCommand(sender, command, "hearts", args)).thenReturn(true);

        command.setDelegates(updated, null);

        assertTrue(command.execute(sender, "hearts", args));
        verify(updated).onCommand(sender, command, "hearts", args);
    }
}
