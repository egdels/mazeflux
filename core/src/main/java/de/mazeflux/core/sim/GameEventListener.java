package de.mazeflux.core.sim;

/**
 * Session 6: notifications about gameplay events, emitted by
 * {@link GameSimulation}. Used by the platform layer to play sound
 * effects and to persist highscores and level progress. All methods
 * have empty default implementations so listeners only override what
 * they need; the simulation itself never depends on a listener.
 */
public interface GameEventListener {

    /** A normal collectible was picked up. */
    default void onCollectiblePicked() {
    }

    /** An energy item was picked up (enemies became vulnerable). */
    default void onEnergyPicked() {
    }

    /** A vulnerable enemy was defeated by the player. */
    default void onEnemyDefeated() {
    }

    /** The player was hit by a dangerous enemy and lost a life. */
    default void onPlayerHit() {
    }

    /** All normal collectibles were collected; the level is complete. */
    default void onLevelComplete() {
    }

    /** The last life was lost; the game is over. */
    default void onGameOver() {
    }
}
