package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.config.BountySettings;
import com.skyblockexp.ezlifesteal.config.SoundCue;
import com.skyblockexp.ezlifesteal.model.LifestealProfile;
import com.skyblockexp.ezlifesteal.storage.yaml.YamlBountyRepository;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BountyServiceTest {

    @TempDir
    Path directory;

    private final UUID target = UUID.randomUUID();

    private File file;

    private BountyService service;

    @BeforeEach
    void setUp() {
        file = directory.resolve("bounties.yml").toFile();
        service = newService();
    }

    private BountyService newService() {
        final BountyService created = new BountyService(new YamlBountyRepository(file), () -> Runnable::run,
                Logger.getAnonymousLogger());
        created.updateSettings(settings(true, 0));
        created.load();
        return created;
    }

    private static BountySettings settings(boolean enabled, int cooldownSeconds) {
        return new BountySettings(enabled, 1.0, 8.0, 1.0, cooldownSeconds, 10, true, true, true, false,
                SoundCue.NONE, SoundCue.NONE);
    }

    private static LifestealProfile profile(double hearts) {
        return new LifestealProfile(UUID.randomUUID(), hearts);
    }

    @Test
    void placingMovesHeartsAndSurvivesARestart() {
        final LifestealProfile placer = profile(10);

        assertEquals(BountyService.PlaceStatus.SUCCESS, service.place(placer, target, "Alex", 3, 1).status());

        assertEquals(7.0, placer.getHearts());
        assertEquals(3.0, newService().getBounty(target).orElseThrow().hearts());
    }

    @Test
    void refusalsLeaveHeartsUntouched() {
        final LifestealProfile placer = profile(3);

        assertEquals(BountyService.PlaceStatus.SELF,
                service.place(placer, placer.getUniqueId(), "me", 1, 1).status());
        assertEquals(BountyService.PlaceStatus.BELOW_MINIMUM,
                service.place(placer, target, "Alex", Double.NaN, 1).status());
        assertEquals(BountyService.PlaceStatus.ABOVE_MAXIMUM,
                service.place(placer, target, "Alex", 9, 1).status());
        assertEquals(BountyService.PlaceStatus.INSUFFICIENT_HEARTS,
                service.place(placer, target, "Alex", 3, 1).status());
        assertEquals(3.0, placer.getHearts());
    }

    @Test
    void claimPaysUpToTheCapAndKeepsTheRest() {
        service.place(profile(10), target, "Alex", 5, 1);
        final LifestealProfile killer = profile(18);

        assertEquals(2.0, service.claim(killer, target, 20));

        assertEquals(20.0, killer.getHearts());
        assertEquals(3.0, service.getBounty(target).orElseThrow().hearts());
        assertEquals(3.0, service.claim(profile(10), target, 20));
        assertTrue(service.getBounty(target).isEmpty());
    }

    @Test
    void openBountiesStayClaimableAfterDisabling() {
        service.place(profile(10), target, "Alex", 2, 1);
        service.updateSettings(BountySettings.disabled());

        assertEquals(BountyService.PlaceStatus.DISABLED, service.place(profile(10), target, "Alex", 2, 1).status());
        assertEquals(2.0, service.claim(profile(10), target, 20));
    }

    @Test
    void cooldownLimitsRepeatPlacements() {
        service.updateSettings(settings(true, 60));
        final LifestealProfile placer = profile(10);
        service.place(placer, target, "Alex", 1, 1);

        assertEquals(BountyService.PlaceStatus.ON_COOLDOWN,
                service.place(placer, target, "Alex", 1, 1).status());
        assertTrue(service.cooldownSeconds(placer.getUniqueId()) > 0);
    }

    @Test
    void unreadableFileIsNotOverwritten() throws IOException {
        Files.writeString(file.toPath(), "bounties: [broken");
        final BountyService broken = newService();

        assertEquals(BountyService.PlaceStatus.UNAVAILABLE,
                broken.place(profile(10), target, "Alex", 2, 1).status());
        broken.clearAll();
        assertEquals("bounties: [broken", Files.readString(file.toPath()));
    }
}
