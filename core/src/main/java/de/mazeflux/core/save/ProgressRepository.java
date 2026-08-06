package de.mazeflux.core.save;

/**
 * Session 6: locally stored level progress. Tracks the highest level
 * (1-based) the player has unlocked; level 1 is always available.
 */
public final class ProgressRepository {

    static final String KEY_UNLOCKED = "unlockedLevel";

    private final KeyValueStore store;
    private final int levelCount;

    /** @param levelCount total number of levels shipped with the game */
    public ProgressRepository(KeyValueStore store, int levelCount) {
        this.store = store;
        this.levelCount = levelCount;
    }

    /** @return the highest unlocked level, between 1 and the level count */
    public int unlockedLevel() {
        int stored = store.getInt(KEY_UNLOCKED, 1);
        return Math.max(1, Math.min(levelCount, stored));
    }

    /**
     * Unlocks the given level if it is higher than the current
     * progress. Values outside the shipped level range are clamped.
     */
    public void unlockLevel(int level) {
        int clamped = Math.max(1, Math.min(levelCount, level));
        if (clamped > unlockedLevel()) {
            store.putInt(KEY_UNLOCKED, clamped);
            store.flush();
        }
    }
}
