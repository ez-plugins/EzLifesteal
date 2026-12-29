package com.skyblockexp.ezlifesteal.command.subcommand;

import com.skyblockexp.ezlifesteal.command.LifestealCommand;
import com.skyblockexp.ezlifesteal.config.MessageService;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TransferSubcommandTest {

    @Test
    void reportsThatTransfersAreOffByDefault() {
        final PluginAccessor plugin = mock(PluginAccessor.class);
        final MessageService messages = mock(MessageService.class);
        final LifestealCommand context = mock(LifestealCommand.class);
        final Player sender = mock(Player.class);
        when(sender.getUniqueId()).thenReturn(UUID.randomUUID());
        when(plugin.getMessageService()).thenReturn(messages);
        when(context.requirePermissionPublic(any(), anyString(), any())).thenReturn(true);
        when(context.getPluginAccessorPublic()).thenReturn(plugin);

        new TransferSubcommand(name -> null).execute(sender, null, "lifesteal",
                new String[]{"transfer", "target", "1"}, context);

        verify(messages).sendMessage(eq(sender), eq("transfer-disabled"), anyMap());
        verify(plugin, org.mockito.Mockito.never()).getLifestealManager();
    }
}
