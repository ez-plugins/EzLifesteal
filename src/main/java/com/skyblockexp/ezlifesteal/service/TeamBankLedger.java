package com.skyblockexp.ezlifesteal.service;

import com.skyblockexp.ezlifesteal.integration.TeamsApiTeamResolver;
import com.skyblockexp.ezlifesteal.model.LifestealProfile;
import com.skyblockexp.ezlifesteal.model.TeamBankAccount;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.storage.StorageException;
import com.skyblockexp.ezlifesteal.storage.repository.ProfileRepository;
import com.skyblockexp.ezlifesteal.storage.repository.TeamBankRepository;
import java.util.concurrent.CompletionException;

/**
 * Moves hearts between one player and one team bank on the storage thread.
 *
 * <p>The player's hearts can change on the server thread at any moment (kills, deaths, commands), so they are only
 * ever changed relatively and atomically, never overwritten with a value computed earlier. The side that gives hearts
 * up is persisted first, so that a failure part way through cannot duplicate them.
 */
final class TeamBankLedger {

    /** Settings and logging. */
    private final PluginAccessor plugin;

    /** Team balances. */
    private final TeamBankRepository bank;

    /** Stored player hearts. */
    private final ProfileRepository profiles;

    /** Live hearts and limits. */
    private final LifestealManager manager;

    TeamBankLedger(PluginAccessor plugin, TeamBankRepository bank, ProfileRepository profiles,
                   LifestealManager manager) {
        this.plugin = plugin;
        this.bank = bank;
        this.profiles = profiles;
        this.manager = manager;
    }

    TeamBankService.Result deposit(LifestealProfile profile, TeamsApiTeamResolver.TeamContext team, double amount)
            throws StorageException {
        final double bankBefore = balanceOf(team);
        if (bankBefore + amount > plugin.getTeamBankMaxHeartsForTeam(team.teamId())) {
            return result(TeamBankService.Status.BANK_CAP_EXCEEDED, profile, bankBefore, team);
        }
        if (!profile.tryRemoveHearts(amount, manager.getMinHearts())) {
            return result(TeamBankService.Status.INSUFFICIENT_PLAYER_HEARTS, profile, bankBefore, team);
        }
        try {
            persist(profile);
        }
        catch (StorageException exception) {
            profile.addHearts(amount, manager.getMaxHearts());
            throw exception;
        }
        try {
            bank.saveAccount(new TeamBankAccount(team.teamId(), bankBefore + amount));
        }
        catch (StorageException exception) {
            profile.addHearts(amount, manager.getMaxHearts());
            rollbackProfile(profile);
            throw exception;
        }
        persistLatest(profile);
        return result(TeamBankService.Status.SUCCESS, profile, bankBefore + amount, team);
    }

    TeamBankService.Result withdraw(LifestealProfile profile, TeamsApiTeamResolver.TeamContext team, double amount)
            throws StorageException {
        final double bankBefore = balanceOf(team);
        if (bankBefore < amount) {
            return result(TeamBankService.Status.INSUFFICIENT_BANK_HEARTS, profile, bankBefore, team);
        }
        if (profile.getHearts() + amount > manager.getMaxHearts()) {
            return result(TeamBankService.Status.PLAYER_CAP_EXCEEDED, profile, bankBefore, team);
        }
        bank.saveAccount(new TeamBankAccount(team.teamId(), bankBefore - amount));
        if (!profile.tryAddHearts(amount, manager.getMaxHearts())) {
            bank.saveAccount(new TeamBankAccount(team.teamId(), bankBefore));
            return result(TeamBankService.Status.PLAYER_CAP_EXCEEDED, profile, bankBefore, team);
        }
        try {
            persist(profile);
        }
        catch (StorageException exception) {
            // Hearts the player has already spent again stay withdrawn from the bank.
            if (profile.tryRemoveHearts(amount, manager.getMinHearts())) {
                bank.saveAccount(new TeamBankAccount(team.teamId(), bankBefore));
            }
            throw exception;
        }
        persistLatest(profile);
        return result(TeamBankService.Status.SUCCESS, profile, bankBefore - amount, team);
    }

    private double balanceOf(TeamsApiTeamResolver.TeamContext team) throws StorageException {
        return bank.loadAccount(team.teamId()).map(TeamBankAccount::getHearts).orElse(0.0D);
    }

    private void persist(LifestealProfile profile) throws StorageException {
        profiles.saveProfile(new LifestealProfile(profile.getUniqueId(), profile.getHearts()));
    }

    private void rollbackProfile(LifestealProfile profile) {
        try {
            persist(profile);
        }
        catch (StorageException exception) {
            plugin.getLogger().severe("Failed to rollback profile after team bank save failure: "
                    + exception.getMessage());
            throw new CompletionException(exception);
        }
    }

    /**
     * A save queued before this transfer still holds the old hearts, so the current value is saved once more.
     *
     * @param profile player whose hearts just moved
     */
    private void persistLatest(LifestealProfile profile) {
        manager.saveProfileAsync(profile).whenComplete((unused, throwable) -> {
            if (throwable != null) {
                plugin.getLogger().severe("Failed to save hearts after a team bank transfer: "
                        + throwable.getMessage());
            }
        });
    }

    private static TeamBankService.Result result(TeamBankService.Status status, LifestealProfile profile,
                                                 double bankHearts, TeamsApiTeamResolver.TeamContext team) {
        return new TeamBankService.Result(status, profile.getHearts(), bankHearts, team.teamName());
    }
}
