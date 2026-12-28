package com.skyblockexp.ezlifesteal.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Kills made during the current Blood Moon.
 */
public class BloodMoonScoreboard {

    /** One hunter's tally. */
    public record Entry(UUID playerId, String name, int kills, double hearts) {
    }

    private static final class Tally {
        private final Set<UUID> victims = new HashSet<>();

        private String name;

        private int kills;

        private double hearts;
    }

    private final Map<UUID, Tally> tallies = new HashMap<>();

    private boolean bloodDrawn;

    public synchronized void reset() {
        tallies.clear();
        bloodDrawn = false;
    }

    /**
     * Counts a kill. With {@code uniqueVictimsOnly}, killing the same player again earns nothing, which stops
     * friends trading kills for a prize.
     *
     * @return whether this was the first kill of the event
     */
    public synchronized boolean record(UUID killer, String name, UUID victim, double hearts,
            boolean uniqueVictimsOnly) {
        final boolean first = !bloodDrawn;
        bloodDrawn = true;
        final Tally tally = tallies.computeIfAbsent(killer, id -> new Tally());
        tally.name = name;
        if (tally.victims.add(victim) || !uniqueVictimsOnly) {
            tally.kills++;
            tally.hearts += hearts;
        }
        return first;
    }

    public synchronized int kills(UUID killer) {
        final Tally tally = tallies.get(killer);
        return tally == null ? 0 : tally.kills;
    }

    /** Most kills first; hearts taken break ties. */
    public synchronized List<Entry> ranking() {
        final List<Entry> entries = new ArrayList<>();
        tallies.forEach((id, tally) -> entries.add(new Entry(id, tally.name, tally.kills, tally.hearts)));
        entries.sort(Comparator.comparingInt(Entry::kills).thenComparingDouble(Entry::hearts).reversed()
                .thenComparing(Entry::name));
        return entries;
    }
}
