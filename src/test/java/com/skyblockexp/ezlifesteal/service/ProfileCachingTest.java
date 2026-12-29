package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.EzLifestealPlugin;
import com.skyblockexp.ezlifesteal.model.LifestealProfile;
import com.skyblockexp.ezlifesteal.storage.StorageException;
import com.skyblockexp.ezlifesteal.storage.repository.ProfileRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProfileCachingTest {

    private final UUID playerId = UUID.randomUUID();

    private final ProfileRepository repository = mock(ProfileRepository.class);

    private final LifestealManager manager = new LifestealManager(mock(EzLifestealPlugin.class), repository,
            mock(HealthAttributeResolver.class), 10.0D, 1.0D, 40.0D, false, 0.0D);

    @Test
    void aCacheMissReadsTheStoredHeartsInsteadOfTheDefault() throws StorageException {
        when(repository.loadProfile(playerId)).thenReturn(Optional.of(new LifestealProfile(playerId, 23.0D)));

        assertEquals(23.0D, manager.getOrCreateProfile(playerId).getHearts());
    }

    @Test
    void unreadableStorageCreatesNoProfileThatCouldBeSavedOverIt() throws StorageException {
        when(repository.loadProfile(playerId)).thenThrow(new StorageException("down"));

        assertThrows(IllegalStateException.class, () -> manager.getOrCreateProfile(playerId));
        assertTrue(manager.getLoadedProfile(playerId).isEmpty());
    }

    @Test
    void onlyProfilesWithNothingToWriteAreDropped() {
        final LifestealProfile profile = manager.getOrCreateProfile(playerId);
        profile.setHearts(5.0D);

        manager.unloadIfClean(playerId);
        assertTrue(manager.getLoadedProfile(playerId).isPresent());

        profile.markPersisted();
        manager.unloadIfClean(playerId);
        assertTrue(manager.getLoadedProfile(playerId).isEmpty());
    }
}
