package de.mazeflux.core.sim;

/**
 * Tuning values of one level. Later levels get faster chasers, a
 * shorter scared time and quicker releases from the pen; the player's
 * own speed stays the same, so the controls never feel different.
 *
 * <p>The ten mazes repeat from level 11 on. The second loop keeps
 * getting a little harder until level {@link #LAST_SCALED_LEVEL}; from
 * there on the speeds and times stay the same. Each loop through the
 * mazes adds something new instead: from the second loop on the
 * {@link EnemyType#DRIFTER} sees farther and the chasers scatter only
 * twice, from the third loop on the {@link EnemyType#DART} looks farther
 * ahead. (The mazes themselves change per loop as well, see
 * {@code de.mazeflux.core.level.LevelVariants}.)
 */
public final class DifficultySettings {

    /** Player speed in tiles per second, without flow bonus. */
    public static final float PLAYER_SPEED = 5.0f;
    /** From this level on the values no longer change. */
    public static final int LAST_SCALED_LEVEL = 16;
    /** Number of mazes in one loop. */
    public static final int LOOP_LENGTH = 10;
    /** No dangerous chaser is ever faster than this times the player's base speed. */
    public static final float ENEMY_SPEED_CAP = 0.98f;
    /** The hunting BRUTE runs this much faster than the other chasers (tiles per second). */
    public static final float HUNTING_SPEED_BONUS = 0.15f;
    /** The chasers of levels 1, 2 and 3 and later: one new chaser per level. */
    private static final EnemyType[][] ROSTERS = {
        {EnemyType.BRUTE, EnemyType.DRIFTER},
        {EnemyType.BRUTE, EnemyType.DART, EnemyType.DRIFTER},
        {EnemyType.BRUTE, EnemyType.DART, EnemyType.PINCER, EnemyType.DRIFTER},
    };

    private final int level;
    private final float enemySpeed;
    private final float scaredSpeed;
    private final float scaredSeconds;
    private final float releaseInterval;
    private final float[] scatterSeconds;
    private final float chaseSeconds;
    private final float chargeFactor;
    private final float chargeWindUp;
    private final int chargeSight;
    private final int dartLookAhead;

    private DifficultySettings(int level) {
        int step = Math.min(Math.max(level, 1), LAST_SCALED_LEVEL) - 1;
        this.level = level;
        // Levels 1-10: +0.1 per level; the second loop creeps on towards
        // 0.97 times the player's speed at level 16.
        this.enemySpeed = step <= 9 ? 3.75f + 0.1f * step : 4.65f + 0.035f * (step - 9);
        // Scared chasers stay slow and long enough to be caught.
        this.scaredSpeed = Math.min(2.6f, 2.5f + 0.05f * step);
        this.scaredSeconds = Math.max(4.5f, 7.0f - 0.35f * step);
        this.releaseInterval = step <= 9 ? Math.max(1.3f, 4.0f - 0.3f * step)
                : Math.max(0.8f, 1.3f - 0.1f * (step - 9));
        float scatter = Math.max(3.0f, 7.0f - 0.4f * step);
        int loop = loopOf(level);
        // Fewer scatter phases in later loops: four, then two.
        this.scatterSeconds = loop >= 2 ? new float[] {scatter, scatter * 0.5f}
                : new float[] {scatter, scatter, scatter * 0.7f, scatter * 0.5f};
        this.chaseSeconds = 18f + step;
        // The DRIFTER's charge builds up over the first six levels.
        this.chargeFactor = 1.1f + 0.04f * Math.min(step, 5);
        this.chargeWindUp = level <= 3 ? 0.4f : 0.25f;
        this.chargeSight = loop >= 2 ? 12 : 9;
        this.dartLookAhead = loop >= 3 ? 6 : 4;
    }

    /** @return the 1-based loop through the mazes of the given level: 1 for levels 1-10, ... */
    public static int loopOf(int level) {
        return (Math.max(level, 1) - 1) / LOOP_LENGTH + 1;
    }

    /**
     * The order of the mazes in every second loop, where they are flipped:
     * flipped, they play differently, so this order is sorted by their
     * measured difficulty there (look-ahead test player, 40 runs each).
     */
    private static final int[] FLIPPED_ORDER = {1, 8, 7, 6, 3, 4, 5, 2, 10, 9};

    /** @return the 1-based maze (level file) played in the given level */
    public static int mazeOf(int level) {
        int index = (Math.max(level, 1) - 1) % LOOP_LENGTH;
        return loopOf(level) % 2 == 0 ? FLIPPED_ORDER[index] : index + 1;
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

    /** @return the 1-based loop through the mazes */
    public int loop() {
        return loopOf(level);
    }

    /**
     * @return speed of the BRUTE while it hunts in the endgame:
     *         {@link #HUNTING_SPEED_BONUS} faster than the others, but never
     *         faster than {@link #ENEMY_SPEED_CAP} times the player's base speed
     */
    public float huntingSpeed() {
        return Math.max(enemySpeed,
                Math.min(enemySpeed + HUNTING_SPEED_BONUS, PLAYER_SPEED * ENEMY_SPEED_CAP));
    }

    /** @return speed factor of a charging DRIFTER (capped like every chaser) */
    public float chargeFactor() {
        return chargeFactor;
    }

    /** @return seconds the DRIFTER winds up before its charge speeds it up */
    public float chargeWindUp() {
        return chargeWindUp;
    }

    /** @return how far (tiles, straight and open) the DRIFTER sees the player */
    public int chargeSight() {
        return chargeSight;
    }

    /** @return how far ahead of the player the DART looks for a junction to cut off */
    public int dartLookAhead() {
        return dartLookAhead;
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
     * numbers: one new chaser per level. Level 1 has the
     * {@link EnemyType#BRUTE} and the roaming {@link EnemyType#DRIFTER},
     * level 2 adds the {@link EnemyType#DART}, and from level 3 on the
     * {@link EnemyType#PINCER} completes the four. Start 1 always gets
     * the BRUTE. If the maze has fewer starts than chasers, the
     * simulation places the extra ones in the pen; extra starts stay
     * empty.
     */
    public EnemyType[] roster() {
        int index = Math.min(Math.max(level, 1), ROSTERS.length) - 1;
        return ROSTERS[index].clone();
    }
}
