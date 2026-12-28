package com.skyblockexp.ezlifesteal.test;

import com.skyblockexp.ezlifesteal.config.MessageService;
import com.skyblockexp.ezlifesteal.util.PlayerTasks;
import com.skyblockexp.ezlifesteal.util.SchedulerAdapter;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.mockito.MockedStatic;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * Static Bukkit stubs that run scheduled work immediately.
 */
public final class BukkitStubs implements AutoCloseable {

    public final MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class);

    private final MockedStatic<PlayerTasks> playerTasks = mockStatic(PlayerTasks.class);

    private final MockedStatic<SchedulerAdapter> scheduler = mockStatic(SchedulerAdapter.class);

    public BukkitStubs() {
        playerTasks.when(() -> PlayerTasks.run(any(), any(), any())).thenAnswer(call -> {
            call.getArgument(2, Runnable.class).run();
            return null;
        });
        scheduler.when(() -> SchedulerAdapter.run(any(), any(Runnable.class))).thenAnswer(call -> {
            call.getArgument(1, Runnable.class).run();
            return null;
        });
    }

    public static World world(String name) {
        final World world = mock(World.class);
        when(world.getName()).thenReturn(name);
        when(world.getUID()).thenReturn(UUID.randomUUID());
        when(world.getEnvironment()).thenReturn(World.Environment.NORMAL);
        return world;
    }

    public static Player player(String name, World world) {
        final Player player = mock(Player.class);
        when(player.getName()).thenReturn(name);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getWorld()).thenReturn(world);
        when(player.getLocation()).thenAnswer(call -> new Location(world, 0, 64, 0));
        return player;
    }

    public static MessageService messages() {
        final MessageService messages = mock(MessageService.class);
        when(messages.render(anyString(), any())).thenReturn("text");
        return messages;
    }

    @Override
    public void close() {
        scheduler.close();
        playerTasks.close();
        bukkit.close();
    }
}
