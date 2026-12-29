package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.listener.VoucherGuardListener;
import com.skyblockexp.ezlifesteal.EzLifestealPlugin;
import com.skyblockexp.ezlifesteal.gui.SetupGuiListener;
import com.skyblockexp.ezlifesteal.gui.ShopGuiListener;
import com.skyblockexp.ezlifesteal.gui.SmurfGuiListener;
import com.skyblockexp.ezlifesteal.listener.ExplosionCreditListener;
import com.skyblockexp.ezlifesteal.listener.MobListener;
import com.skyblockexp.ezlifesteal.listener.PlayerListener;
import com.skyblockexp.ezlifesteal.listener.PvpRulesListener;
import com.skyblockexp.ezlifesteal.runtime.DefaultPluginRuntimeServices;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import org.bukkit.Bukkit;
import org.bukkit.event.HandlerList;

public class ListenerService {
    private final DefaultPluginRuntimeServices runtime;

    private final EzLifestealPlugin plugin;

    private CombatTagService combatTagService;

    public ListenerService(DefaultPluginRuntimeServices runtime, EzLifestealPlugin plugin) {
        this.runtime = runtime;
        this.plugin = plugin;
    }

    public void setupCoreListeners(PluginAccessor pluginAccessor) {
        final BanEnforcementService banEnforcementService = new BanEnforcementService(pluginAccessor);
        combatTagService = new CombatTagService(pluginAccessor, banEnforcementService,
                runtime.getZeroHeartBanMessage(), runtime.getZeroHeartKickMessage(),
                runtime.isCombatLogoutProtectionEnabled(), runtime.getCombatLogoutTagDurationMillis());
        final PlayerDeathService playerDeathService = new PlayerDeathService(pluginAccessor, banEnforcementService);
        final ParticleEffectService particleEffectService = new ParticleEffectService(pluginAccessor);
        final KillCreditService killCreditService = new KillCreditService(runtime::getKillCreditWindowMillis,
                System::currentTimeMillis, Bukkit::getPlayer);
        final PlayerListener playerListener = new PlayerListener(pluginAccessor, banEnforcementService,
                combatTagService, playerDeathService, particleEffectService, null,
                killCreditService,
                runtime.getZeroHeartBanMessage(), runtime.getZeroHeartKickMessage(),
                runtime.isCombatLogoutProtectionEnabled(), runtime.getCombatLogoutTagDurationMillis());
        runtime.setPlayerListener(playerListener);
        Bukkit.getPluginManager().registerEvents(playerListener, plugin);
        Bukkit.getPluginManager().registerEvents(
                new ExplosionCreditListener(killCreditService, combatTagService, System::currentTimeMillis), plugin);
        Bukkit.getPluginManager().registerEvents(new MobListener(pluginAccessor), plugin);
        Bukkit.getPluginManager().registerEvents(new SmurfGuiListener(), plugin);
        Bukkit.getPluginManager().registerEvents(new ShopGuiListener(), plugin);
        Bukkit.getPluginManager().registerEvents(new SetupGuiListener(), plugin);
        Bukkit.getPluginManager().registerEvents(new PvpRulesListener(pluginAccessor), plugin);
        Bukkit.getPluginManager().registerEvents(
                new VoucherGuardListener(new VoucherService(pluginAccessor)), plugin);
    }

    /** The tag state the listeners feed, or {@code null} before they are registered. */
    public CombatTagService getCombatTagService() {
        return combatTagService;
    }

    public void shutdownListeners() {
        try {
            HandlerList.unregisterAll(plugin);
        }
        catch (Throwable ignored) {
        }
    }
}
