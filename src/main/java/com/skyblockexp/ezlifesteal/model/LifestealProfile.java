package com.skyblockexp.ezlifesteal.model;

import java.util.UUID;

public class LifestealProfile {
    private final UUID uniqueId;

    private double hearts;

    private boolean dirty;

    private long revision;

    public LifestealProfile(UUID uniqueId, double hearts) {
        this.uniqueId = uniqueId;
        this.hearts = hearts;
    }

    public UUID getUniqueId() {
        return uniqueId;
    }

    public synchronized double getHearts() {
        return hearts;
    }

    public synchronized void setHearts(double hearts) {
        this.hearts = hearts;
        this.dirty = true;
        this.revision++;
    }

    public synchronized void addHearts(double amount, double max) {
        hearts = Math.min(max, hearts + amount);
        this.dirty = true;
        this.revision++;
    }

    public synchronized void removeHearts(double amount, double min) {
        hearts = Math.max(min, hearts - amount);
        this.dirty = true;
        this.revision++;
    }

    /**
     * Spends hearts in one step, only when at least {@code min} would remain.
     *
     * @param amount hearts to spend
     * @param min    hearts that have to remain
     * @return whether the hearts were spent
     */
    public synchronized boolean tryRemoveHearts(double amount, double min) {
        if (hearts - amount < min) {
            return false;
        }
        removeHearts(amount, min);
        return true;
    }

    /**
     * Adds hearts in one step, only when all of them fit below {@code max}.
     *
     * @param amount hearts to add
     * @param max    heart limit
     * @return whether the hearts were added
     */
    public synchronized boolean tryAddHearts(double amount, double max) {
        if (hearts + amount > max) {
            return false;
        }
        addHearts(amount, max);
        return true;
    }

    public synchronized boolean isDirty() {
        return dirty;
    }

    public synchronized long getRevision() {
        return revision;
    }

    public synchronized void overwriteHeartsFromStorage(double hearts) {
        this.hearts = hearts;
        this.revision++;
        markPersisted();
    }

    public synchronized void markPersisted() {
        this.dirty = false;
    }

    public synchronized void markPersisted(long expectedRevision) {
        if (this.revision == expectedRevision) {
            markPersisted();
        }
    }
}
