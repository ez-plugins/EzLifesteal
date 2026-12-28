package com.skyblockexp.ezlifesteal.storage.repository;

import com.skyblockexp.ezlifesteal.model.Bounty;
import com.skyblockexp.ezlifesteal.storage.StorageException;
import java.util.Collection;
import java.util.List;

/**
 * Persistence for open bounties.
 */
public interface BountyRepository {

    List<Bounty> loadAll() throws StorageException;

    void saveAll(Collection<Bounty> bounties) throws StorageException;
}
