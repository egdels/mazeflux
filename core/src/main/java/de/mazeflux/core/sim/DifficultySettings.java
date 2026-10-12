package de.mazeflux.core.sim;

/**
 * Immutable per-level balancing parameters. The difficulty of the ten
 * shipped levels rises through faster enemies, shorter vulnerability,
 * shorter scatter breaks, longer chase phases and quicker respawns,
 * while the player speed stays constant so the controls remain
 * predictable. Level 1 matches the defaults used before per-level
 * balancing existed.
 *
 * The concrete curve is documented in {@code docs/GAMEPLAY_RULES.md}.
 */
public final class DifficultySettings {

    /** Number of levels the difficulty curve is defined for. */
    public static final int MAX_LEVEL = 10;

    /**
     * Vulnerability lost per level, in seconds (6.0 s in level 1 down
     * to 1.5 s in level 10). Measured with simulated test players,
     * this is the lever that raises the difficulty of the later,
     * larger levels most reliably without making them unfair.
     */
    static final float VULNERABLE_SECONDS_PER_LEVEL = 0.5f;

    private final float enemySpeed;
    private final float vulnerableEnemySpeed;
    private final float vulnerableSeconds;
    private final float scatterSeconds;
    private final float chaseSeconds;
    private final float respawnSeconds;

    private DifficultySettings(float enemySpeed, float vulnerableEnemySpeed,
                               float vulnerableSeconds, float scatterSeconds,
                               float chaseSeconds, float respawnSeconds) {
        this.enemySpeed = enemySpeed;
        this.vulnerableEnemySpeed = vulnerableEnemySpeed;
        this.vulnerableSeconds = vulnerableSeconds;
        this.scatterSeconds = scatterSeconds;
        this.chaseSeconds = chaseSeconds;
        this.respawnSeconds = respawnSeconds;
    }

    /**
     * Returns the settings of the given 1-based level number. Numbers
     * outside the defined range are clamped, so a hypothetical level 11
     * plays like level {@value #MAX_LEVEL}.
     */
    public static DifficultySettings forLevel(int levelNumber) {
        int step = Math.max(1, Math.min(MAX_LEVEL, levelNumber)) - 1;
        return new DifficultySettings(
                EnemyActor.NORMAL_SPEED + 0.05f * step,
                EnemyActor.VULNERABLE_SPEED + 0.05f * step,
                EnemyActor.VULNERABLE_SECONDS - VULNERABLE_SECONDS_PER_LEVEL * step,
                GameSimulation.SCATTER_SECONDS - 0.3f * step,
                GameSimulation.CHASE_SECONDS + 1.0f * step,
                EnemyActor.RESPAWN_SECONDS - 0.05f * step);
    }

    /** Settings of the easiest level, used as the default. */
    public static DifficultySettings defaults() {
        return forLevel(1);
    }

    /** @return enemy speed while scattering or chasing, in tiles per second */
    public float enemySpeed() {
        return enemySpeed;
    }

    /** @return enemy speed while vulnerable, in tiles per second */
    public float vulnerableEnemySpeed() {
        return vulnerableEnemySpeed;
    }

    /** @return vulnerability duration after an energy item, in seconds */
    public float vulnerableSeconds() {
        return vulnerableSeconds;
    }

    /** @return duration of a SCATTER phase, in seconds */
    public float scatterSeconds() {
        return scatterSeconds;
    }

    /** @return duration of a CHASE phase, in seconds */
    public float chaseSeconds() {
        return chaseSeconds;
    }

    /** @return waiting time on the start tile after a defeat, in seconds */
    public float respawnSeconds() {
        return respawnSeconds;
    }
}
