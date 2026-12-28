package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.config.MessageService;
import com.skyblockexp.ezlifesteal.config.BloodMoonSettings;
import com.skyblockexp.ezlifesteal.model.LifestealProfile;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.test.BukkitStubs;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.boss.BossBar;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BloodMoonEffectsTest {

    private final AtomicLong now = new AtomicLong(1_000L);

    private final BloodMoonService bloodMoon = new BloodMoonService(now::get);

    private final PluginAccessor plugin = mock(PluginAccessor.class);

    private final MessageService messages = BukkitStubs.messages();

    private final World world = BukkitStubs.world("world");

    private final Player alex = BukkitStubs.player("Alex", world);

    private final BossBar bossBar = mock(BossBar.class);

    private BukkitStubs stubs;

    @BeforeEach
    void setUp() {
        stubs = new BukkitStubs();
        when(plugin.getMessageService()).thenReturn(messages);
        when(plugin.getLogger()).thenReturn(Logger.getAnonymousLogger());
        stubs.bukkit.when(Bukkit::getOnlinePlayers).thenReturn(List.of(alex));
        stubs.bukkit.when(Bukkit::getWorlds).thenReturn(List.of(world));
        stubs.bukkit.when(() -> Bukkit.createBossBar(anyString(), any(), any())).thenReturn(bossBar);
    }

    @AfterEach
    void tearDown() {
        stubs.close();
    }

    private void configure(String... lines) throws Exception {
        final YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(String.join("\n", lines));
        bloodMoon.updateSettings(BloodMoonSettings.from(yaml));
    }

    @Test
    void presenterAnnouncesTheEventAndKeepsTheBossBarCurrent() {
        final BloodMoonPresenter presenter = new BloodMoonPresenter(plugin, bloodMoon);
        final List<BloodMoonScoreboard.Entry> ranking = ranking(2);

        presenter.warning();
        bloodMoon.start(5);
        presenter.started();
        presenter.kill(alex, BukkitStubs.player("Steve", world), 1, true);
        presenter.refreshBossBar();
        presenter.ended(ranking);
        presenter.sendRanking(alex, List.of(), 3);
        bloodMoon.stop();
        presenter.refreshBossBar();

        verify(messages).sendMessage(eq(alex), eq("bloodmoon-started"), any());
        verify(messages).sendMessage(eq(alex), eq("bloodmoon-first-blood"), any());
        verify(messages).sendMessage(eq(alex), eq("bloodmoon-top-entry"), any());
        verify(messages).sendMessage(alex, "bloodmoon-top-empty");
        verify(alex, atLeastOnce()).sendTitle(anyString(), anyString(), anyInt(), anyInt(), anyInt());
        verify(bossBar).addPlayer(alex);
        verify(bossBar).removeAll();
    }

    @Test
    void atmosphereDarkensAndRestoresTheWorld() throws Exception {
        configure("atmosphere:", "  storm: true");
        when(world.getTime()).thenReturn(1000L);
        final BloodMoonAtmosphere atmosphere = new BloodMoonAtmosphere(plugin);

        atmosphere.apply(bloodMoon.getSettings());
        atmosphere.restore();

        verify(world).setTime(18000L);
        verify(world).setTime(1000L);
        verify(world).setStorm(true);
        verify(alex).spawnParticle(any(), any(org.bukkit.Location.class), anyInt(), org.mockito.ArgumentMatchers
                .anyDouble(), org.mockito.ArgumentMatchers.anyDouble(), org.mockito.ArgumentMatchers.anyDouble());
    }

    @Test
    void atmosphereSkipsUnknownParticles() throws Exception {
        configure("atmosphere:", "  particles:", "    type: NOPE", "  force-night:", "    enabled: false");
        final BloodMoonAtmosphere atmosphere = new BloodMoonAtmosphere(plugin);

        atmosphere.apply(bloodMoon.getSettings());
        atmosphere.apply(bloodMoon.getSettings());

        verify(world, never()).setTime(anyLong());
    }

    @Test
    void winnersGetCommandsAndHearts() {
        final LifestealManager manager = mock(LifestealManager.class);
        final LifestealProfile profile = new LifestealProfile(alex.getUniqueId(), 10);
        when(plugin.getLifestealManager()).thenReturn(manager);
        when(manager.getMaxHearts()).thenReturn(20.0);
        when(manager.loadProfileAsync(any())).thenReturn(CompletableFuture.completedFuture(profile));
        when(manager.saveProfileAsync(profile)).thenReturn(CompletableFuture.completedFuture(null));
        stubs.bukkit.when(() -> Bukkit.getPlayer(alex.getUniqueId())).thenReturn(alex, (Player) null);
        final BloodMoonRewardService rewards = new BloodMoonRewardService(plugin);
        final List<BloodMoonScoreboard.Entry> ranking = ranking(1);

        rewards.reward(bloodMoon.getSettings().rewards(), ranking);
        rewards.reward(bloodMoon.getSettings().rewards(), ranking);
        rewards.runCommands(java.util.Arrays.asList("say %multiplier%", " ", null), java.util.Map.of(
                "multiplier", "2"));

        verify(manager).applyHearts(alex, profile);
        verify(manager).unload(alex.getUniqueId());
        verify(messages).sendMessage(eq(alex), eq("bloodmoon-reward"), any());
        stubs.bukkit.verify(() -> Bukkit.dispatchCommand(any(), eq("say 2")));
    }

    @Test
    void failedPrizePaymentIsNotApplied() {
        final LifestealManager manager = mock(LifestealManager.class);
        when(plugin.getLifestealManager()).thenReturn(manager);
        when(manager.loadProfileAsync(any()))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("down")));

        new BloodMoonRewardService(plugin).reward(bloodMoon.getSettings().rewards(), ranking(1));

        verify(manager, never()).applyHearts(any(), any());
    }

    @Test
    void eventServiceDrivesItsParts() {
        final BloodMoonPresenter presenter = mock(BloodMoonPresenter.class);
        final BloodMoonAtmosphere atmosphere = mock(BloodMoonAtmosphere.class);
        final BloodMoonRewardService rewards = mock(BloodMoonRewardService.class);
        final BloodMoonCountdownSync countdowns = mock(BloodMoonCountdownSync.class);
        final BloodMoonEventService events = new BloodMoonEventService(plugin, bloodMoon,
                new BloodMoonScoreboard(), presenter, atmosphere, rewards, countdowns);
        when(countdowns.sync()).thenReturn(false, true);

        events.tick();
        events.start(1);
        events.tick();
        now.addAndGet(120_000L);
        events.tick();
        events.start(1);
        events.stop();
        events.stop();
        events.sendRanking(mock(CommandSender.class));
        org.mockito.Mockito.doThrow(new IllegalStateException("closing")).when(atmosphere).restore();
        events.shutdown();

        verify(atmosphere).apply(any());
        verify(presenter, times(2)).ended(any());
        verify(presenter).sendRanking(any(), any(), anyInt());
        verify(countdowns).clear();
        verify(presenter, never()).kill(any(), any(), anyInt(), anyBoolean());
    }

    private List<BloodMoonScoreboard.Entry> ranking(int kills) {
        final BloodMoonScoreboard scoreboard = new BloodMoonScoreboard();
        final UUID id = alex.getUniqueId();
        for (int kill = 0; kill < kills; kill++) {
            scoreboard.record(id, "Alex", UUID.randomUUID(), 1.0, true);
        }
        return scoreboard.ranking();
    }
}
