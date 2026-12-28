package com.skyblockexp.ezlifesteal.integration;

import com.skyblockexp.ezcountdown.api.EzCountdownApi;
import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezlifesteal.config.BloodMoonCountdownSettings;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.ServicesManager;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EzCountdownBloodMoonHookTest {

    @Test
    @SuppressWarnings("unchecked")
    void createsAndStartsTheCountdown() {
        final EzCountdownApi api = mock(EzCountdownApi.class);
        final RegisteredServiceProvider<EzCountdownApi> registration = mock(RegisteredServiceProvider.class);
        final ServicesManager services = mock(ServicesManager.class);
        when(registration.getProvider()).thenReturn(api);
        when(services.getRegistration(EzCountdownApi.class)).thenReturn(registration);
        when(api.startCountdown("moon")).thenReturn(true);

        try (var bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getServicesManager).thenReturn(services);

            assertTrue(new EzCountdownBloodMoonHook(Logger.getAnonymousLogger())
                    .start("moon", 60, "{formatted}", BloodMoonCountdownSettings.defaults().active()));
        }

        verify(api).createCountdown(any(Countdown.class));
    }
}
