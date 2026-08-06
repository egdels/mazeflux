package de.mazeflux.core.sim;

/**
 * The four enemy behaviors of version 1.0. Types differ in how they
 * pick their chase target; the actual movement rules are shared and
 * implemented in {@link EnemyActor}.
 */
public enum EnemyType {

    /** Targets the player's current tile directly. */
    HUNTER,

    /** Targets a tile several tiles ahead of the player. */
    PREDICTOR,

    /**
     * Targets the player's position mirrored at a reference enemy
     * (the first enemy of the level), trying to cut the player off.
     */
    INTERCEPTOR,

    /**
     * Picks seeded pseudo-random targets, preferring distant
     * intersections, and wanders towards them.
     */
    WANDERER
}
