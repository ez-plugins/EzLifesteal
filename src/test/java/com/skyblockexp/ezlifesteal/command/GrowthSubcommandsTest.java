package com.skyblockexp.ezlifesteal.command;

import com.skyblockexp.ezlifesteal.command.subcommand.Subcommand;
import com.skyblockexp.ezlifesteal.config.MessageService;
import com.skyblockexp.ezlifesteal.command.subcommand.BloodMoonSubcommand;
import com.skyblockexp.ezlifesteal.command.subcommand.BountySubcommand;
import com.skyblockexp.ezlifesteal.command.subcommand.ProtectionSubcommand;
import com.skyblockexp.ezlifesteal.config.BountySettings;
import com.skyblockexp.ezlifesteal.config.NewcomerProtectionSettings;
import com.skyblockexp.ezlifesteal.config.SoundCue;
import com.skyblockexp.ezlifesteal.model.Bounty;
import com.skyblockexp.ezlifesteal.model.LifestealProfile;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.service.BloodMoonEventService;
import com.skyblockexp.ezlifesteal.service.BloodMoonService;
import com.skyblockexp.ezlifesteal.service.BountyService;
import com.skyblockexp.ezlifesteal.service.LifestealManager;
import com.skyblockexp.ezlifesteal.service.NewcomerProtectionService;
import com.skyblockexp.ezlifesteal.test.BukkitStubs;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GrowthSubcommandsTest {

    private final PluginAccessor plugin = mock(PluginAccessor.class);

    private final LifestealCommand context = mock(LifestealCommand.class);

    private final MessageService messages = BukkitStubs.messages();

    private final World world = BukkitStubs.world("world");

    private final Player alex = BukkitStubs.player("Alex", world);

    private final Player steve = BukkitStubs.player("Steve", world);

    private final java.util.UUID alexId = alex.getUniqueId();

    private final java.util.UUID steveId = steve.getUniqueId();

    private BukkitStubs stubs;

    @BeforeEach
    void setUp() {
        stubs = new BukkitStubs();
        when(context.getPluginAccessorPublic()).thenReturn(plugin);
        when(context.requirePermissionPublic(any(), anyString(), anyString())).thenReturn(true);
        when(plugin.getMessageService()).thenReturn(messages);
        when(plugin.getLogger()).thenReturn(Logger.getAnonymousLogger());
        stubs.bukkit.when(() -> Bukkit.getPlayerExact("Steve")).thenReturn(steve);
        stubs.bukkit.when(Bukkit::getOnlinePlayers).thenReturn(List.of(alex));
    }

    @AfterEach
    void tearDown() {
        stubs.close();
    }

    private void run(Subcommand subcommand, CommandSender sender, String... args) {
        subcommand.execute(sender, mock(Command.class), "lifesteal", args, context);
    }

    @Test
    void featuresThatAreNotRunningSaySo() {
        run(new BountySubcommand(), alex, "bounty");
        run(new BloodMoonSubcommand(), alex, "bloodmoon");
        run(new ProtectionSubcommand(), alex, "protection");

        verify(messages).sendMessage(alex, "bounty-disabled");
        verify(messages).sendMessage(alex, "bloodmoon-none");
        verify(messages).sendMessage(alex, "protection-none");
    }

    @Test
    void bountyListViewAndPlacement() {
        final BountyService bounties = mock(BountyService.class);
        final LifestealManager manager = mock(LifestealManager.class);
        final LifestealProfile profile = new LifestealProfile(alexId, 10);
        when(plugin.getBountyService()).thenReturn(bounties);
        when(plugin.getLifestealManager()).thenReturn(manager);
        when(plugin.isGlobalLifestealEnabled()).thenReturn(true);
        when(plugin.isLifestealEnabledInWorld("world")).thenReturn(true);
        when(manager.getLoadedProfile(alexId)).thenReturn(Optional.of(profile));
        when(manager.saveProfileAsync(profile))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("down")));
        when(bounties.getSettings()).thenReturn(new BountySettings(true, 1.0, 8.0, 1.0, 0, 10, true, false, true,
                false, SoundCue.NONE, SoundCue.NONE));
        when(bounties.getBounty(steveId)).thenReturn(Optional.empty());
        when(bounties.top(10)).thenReturn(List.of(), List.of(new Bounty(steveId, "Steve", 2)));
        final BountySubcommand command = new BountySubcommand();

        run(command, alex, "bounty");
        run(command, alex, "bounty", "list");
        run(command, alex, "bounty", "Nobody");
        run(command, alex, "bounty", "Steve");
        run(command, mock(CommandSender.class), "bounty", "Steve", "2");
        run(command, alex, "bounty", "Steve", "lots");
        for (BountyService.PlaceStatus status : BountyService.PlaceStatus.values()) {
            when(bounties.place(any(), any(), anyString(), anyDouble(), anyDouble()))
                    .thenReturn(new BountyService.PlaceResult(status, 2));
            run(command, alex, "bounty", "Steve", "2");
        }

        verify(messages).sendMessage(alex, "bounty-list-empty");
        verify(messages).sendMessage(eq(alex), eq("bounty-list-entry"), any());
        verify(messages).sendMessage(eq(alex), eq("player-not-found"), any());
        verify(messages).sendMessage(eq(alex), eq("bounty-view"), any());
        verify(messages).sendMessage(alex, "modify-invalid-amount");
        verify(messages).sendMessage(eq(alex), eq("bounty-cooldown"), any());
        verify(manager).applyHearts(alex, profile);

        final NewcomerProtectionService protection = mock(NewcomerProtectionService.class);
        when(plugin.getNewcomerProtectionService()).thenReturn(protection);
        when(protection.isProtected(steve)).thenReturn(true);
        run(command, alex, "bounty", "Steve", "2");
        verify(messages).sendMessage(eq(alex), eq("protection-target"), any());

        when(protection.isProtected(steve)).thenReturn(false);
        when(plugin.isGlobalLifestealEnabled()).thenReturn(false);
        run(command, alex, "bounty", "Steve", "2");
        verify(messages).sendMessage(alex, "bounty-unavailable");
    }

    @Test
    void bloodMoonStatusStartStopAndRanking() {
        final BloodMoonService bloodMoon = new BloodMoonService(() -> 1_000L);
        final BloodMoonEventService events = mock(BloodMoonEventService.class);
        when(plugin.getBloodMoonService()).thenReturn(bloodMoon);
        when(plugin.getBloodMoonEventService()).thenReturn(events);
        when(events.start(anyInt())).thenReturn(true, false);
        final BloodMoonSubcommand command = new BloodMoonSubcommand();

        run(command, alex, "bloodmoon");
        run(command, alex, "bloodmoon", "start");
        run(command, alex, "bloodmoon", "start", "5");
        run(command, alex, "bloodmoon", "start", "soon");
        run(command, alex, "bloodmoon", "stop");
        run(command, alex, "bloodmoon", "top");
        bloodMoon.start(5);
        run(command, alex, "bloodmoon");

        verify(events).start(5);
        verify(events).stop();
        verify(events).sendRanking(alex);
        verify(messages).sendMessage(alex, "bloodmoon-already-active");
        verify(messages).sendMessage(alex, "modify-invalid-amount");
        verify(messages).sendMessage(eq(alex), eq("bloodmoon-active"), any());

        when(context.requirePermissionPublic(any(), anyString(), anyString())).thenReturn(false);
        run(command, steve, "bloodmoon", "start");
        verify(messages, never()).sendMessage(steve, "bloodmoon-already-active");
    }

    @Test
    void protectionStatusAndOptOut() {
        final NewcomerProtectionService protection = mock(NewcomerProtectionService.class);
        final NewcomerProtectionSettings settings = mock(NewcomerProtectionSettings.class);
        when(plugin.getNewcomerProtectionService()).thenReturn(protection);
        when(protection.getSettings()).thenReturn(settings);
        when(protection.remainingSeconds(alex)).thenReturn(0L, 60L);
        when(settings.allowOptOut()).thenReturn(false, true);
        final ProtectionSubcommand command = new ProtectionSubcommand();

        run(command, alex, "protection");
        run(command, alex, "protection");
        run(command, alex, "protection", "off");
        run(command, alex, "protection", "off");

        verify(messages).sendMessage(alex, "protection-none");
        verify(messages).sendMessage(eq(alex), eq("protection-status"), any());
        verify(messages).sendMessage(alex, "protection-opt-out-disabled");
        verify(protection).endProtection(alex);
    }
}
