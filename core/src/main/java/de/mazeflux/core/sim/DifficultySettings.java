package de.mazeflux.core.sim;

/**
 * Tuning values of one level. Later levels get faster chasers, a
 * shorter scared time and quicker releases from the pen; the player's
 * own speed stays the same, so the controls never feel different.
 *
 * <p>The ten mazes repeat from level 11 on. The second loop always has
 * all four chasers and keeps getting a little harder until level
 * {@link #LAST_SCALED_LEVEL}; from there on the values stay the same.
 */
public final class DifficultySettings {

    /** Player speed in tiles per second, without flow bonus. */
    public static final float PLAYER_SPEED = 5.0f;
    /** From this level on the values no longer change. */
    public static final int LAST_SCALED_LEVEL = 16;
    /** First level of the second loop through the mazes, always with four chasers. */
    public static final int FULL_ROSTER_LEVEL = 11;

    private static final EnemyType[] FIRST_LEVEL_ROSTER = {EnemyType.BRUTE, EnemyType.DRIFTER};

    private final int level;
    private final float enemySpeed;
    private final float scaredSpeed;
    private final float scaredSeconds;
    private final float releaseInterval;
    private final float[] scatterSeconds;
    private final float chaseSeconds;

    private DifficultySettings(int level) {
        int step = Math.min(Math.max(level, 1), LAST_SCALED_LEVEL) - 1;
        this.level = level;
        // Levels 1-10: +0.1 per level; the second loop creeps on towards
        // 0.97 times the player's speed at level 16.
        this.enemySpeed = step <= 9 ? 3.75f + 0.1f * step : 4.65f + 0.035f * (step - 9);
        this.scaredSpeed = 2.5f + 0.05f * Math.min(step, 11);
        this.scaredSeconds = Math.max(3.5f, 7.0f - 0.35f * step);
        this.releaseInterval = step <= 9 ? Math.max(1.3f, 4.0f - 0.3f * step)
                : Math.max(0.8f, 1.3f - 0.1f * (step - 9));
        float scatter = Math.max(3.0f, 7.0f - 0.4f * step);
        this.scatterSeconds = new float[] {scatter, scatter, scatter * 0.7f, scatter * 0.5f};
        this.chaseSeconds = 18f + step;
    }

    /** @return the settings of the given 1-based level */
    public static DifficultySettings forLevel(int level) {
        return new DifficultySettings(level);
    }

    public int level() {
        return level;
    }

    /** @return chaser speed in tiles per second while hunting */
    public float enemySpeed() {
        return enemySpeed;
    }

    /** @return chaser speed while scared */
    public float scaredSpeed() {
        return scaredSpeed;
    }

    /** @return how long chasers stay scared after an energy orb (without the flow bonus) */
    public float scaredSeconds() {
        return scaredSeconds;
    }

    /** @return seconds between two releases from the pen */
    public float releaseInterval() {
        return releaseInterval;
    }

    /**
     * @param wave 0-based number of the scatter/chase wave
     * @return length of the scatter phase that opens the wave, 0 once the chasers hunt for good
     */
    public float scatterSeconds(int wave) {
        return wave < scatterSeconds.length ? scatterSeconds[wave] : 0f;
    }

    /** @return length of each chase phase */
    public float chaseSeconds() {
        return chaseSeconds;
    }

    /**
     * The chasers of this level, in the order of the maze's start
     * numbers. Mazes define up to four starts ('1'..'4'); usually start
     * n gets the n-th type of {@link EnemyType}. Level 1 swaps the
     * second chaser for the roaming {@link EnemyType#DRIFTER}, and the
     * second loop always brings all four, even in mazes with fewer
     * starts (the simulation places the extra ones in the pen).
     *
     * @param startsInMaze number of chaser starts in the maze file
     */
    public EnemyType[] roster(int startsInMaze) {
        if (level == 1 && startsInMaze == FIRST_LEVEL_ROSTER.length) {
            return FIRST_LEVEL_ROSTER.clone();
        }
        int count = level >= FULL_ROSTER_LEVEL ? EnemyType.values().length : startsInMaze;
        EnemyType[] roster = new EnemyType[count];
        for (int i = 0; i < count; i++) {
            roster[i] = EnemyType.forIndex(i);
        }
        return roster;
    }
}
