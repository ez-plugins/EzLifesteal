package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.model.LifestealProfile;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReloadedProfilesTest {
    @Test
    void retainsProfilesAndAppliesNewBoundsOnReload() {
        LifestealManager previous = new LifestealManager(null, null, null, 10, 1, 40, false, 20);
        UUID playerId = UUID.randomUUID();
        LifestealProfile profile = previous.getOrCreateProfile(playerId);
        profile.setHearts(30);
        LifestealManager reloaded = new LifestealManager(null, null, null, 10, 1, 20, false, 20);

        reloaded.inheritLoadedProfiles(previous);

        assertSame(profile, reloaded.getLoadedProfile(playerId).orElseThrow());
        assertEquals(20, profile.getHearts());
        assertTrue(profile.isDirty());
    }
}
