package de.mazeflux.core.save;

/**
 * Locally stored level progress. Tracks the highest level
 * (1-based) the player has unlocked; level 1 is always available.
 */
public final class ProgressRepository {

    static final String KEY_UNLOCKED = "unlockedLevel";
    static final String KEY_CLEARED = "clearedLevels";
    static final String KEY_BEST_PREFIX = "levelBest";

    private final KeyValueStore store;
    private final int levelCount;
    private final boolean unlockAllForTesting;

    /** @param levelCount total number of levels shipped with the game */
    public ProgressRepository(KeyValueStore store, int levelCount) {
        this(store, levelCount, false);
    }

    /**
     * @param levelCount total number of levels shipped with the game
     * @param unlockAllForTesting when true, all levels are reported as
     *        unlocked without touching the persisted progress
     */
    public ProgressRepository(KeyValueStore store, int levelCount,
            boolean unlockAllForTesting) {
        this.store = store;
        this.levelCount = levelCount;
        this.unlockAllForTesting = unlockAllForTesting;
    }

    /** @return the highest unlocked level, between 1 and the level count */
    public int unlockedLevel() {
        if (unlockAllForTesting) {
            return levelCount;
        }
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

    /**
     * Records a cleared maze: marks it, unlocks the next one and keeps
     * the best points scored in it.
     *
     * @param level  maze number 1..levelCount
     * @param points points scored within this level
     */
    public void levelCleared(int level, int points) {
        int clamped = Math.max(1, Math.min(levelCount, level));
        int mask = store.getInt(KEY_CLEARED, 0) | (1 << (clamped - 1));
        store.putInt(KEY_CLEARED, mask);
        if (points > bestPoints(clamped)) {
            store.putInt(KEY_BEST_PREFIX + clamped, points);
        }
        int next = Math.min(levelCount, clamped + 1);
        if (next > unlockedLevel()) {
            store.putInt(KEY_UNLOCKED, next);
        }
        store.flush();
    }

    /** @return whether the given maze (1..levelCount) was ever cleared */
    public boolean isCleared(int level) {
        if (level < 1 || level > levelCount) {
            return false;
        }
        return (store.getInt(KEY_CLEARED, 0) & (1 << (level - 1))) != 0;
    }

    /** @return the best points scored within the given maze, 0 if none */
    public int bestPoints(int level) {
        return Math.max(0, store.getInt(KEY_BEST_PREFIX + level, 0));
    }
}
