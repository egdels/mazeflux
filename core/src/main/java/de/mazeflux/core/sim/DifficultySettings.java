package de.mazeflux.core.sim;

/**
 * Tuning values of one level. Later levels get faster chasers, a
 * shorter scared time and quicker releases from the pen; the player's
 * own speed stays the same, so the controls never feel different.
 */
public final class DifficultySettings {

    /** Player speed in tiles per second, without flow bonus. */
    public static final float PLAYER_SPEED = 5.0f;

    private final int level;
    private final float enemySpeed;
    private final float scaredSpeed;
    private final float scaredSeconds;
    private final float releaseInterval;
    private final float[] scatterSeconds;
    private final float chaseSeconds;

    private DifficultySettings(int level) {
        int step = Math.min(Math.max(level, 1), 12) - 1;
        this.level = level;
        this.enemySpeed = 3.75f + 0.1f * step;
        this.scaredSpeed = 2.5f + 0.05f * step;
        this.scaredSeconds = Math.max(2.0f, 7.0f - 0.55f * step);
        this.releaseInterval = Math.max(1.2f, 4.0f - 0.3f * step);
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

    /** @return how long chasers stay scared after an energy orb */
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
}
