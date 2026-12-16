package de.mazeflux.core.sim;

/**
 * Receives what happens in the simulation, for sound, effects,
 * haptics and persistence. Positions are in tile units.
 */
public interface GameEventListener {

    /** The countdown before play started (level start or after a lost life). */
    default void onReady() {
    }

    /** @param flowLevel the flow level after this dot (0..{@link GameSimulation#MAX_FLOW}) */
    default void onDotEaten(float x, float y, int flowLevel, int points) {
    }

    default void onFlowLevelChanged(int flowLevel) {
    }

    default void onOrbEaten(float x, float y) {
    }

    default void onEnemyEaten(float x, float y, EnemyType type, int points) {
    }

    default void onGemAppeared(float x, float y) {
    }

    default void onGemEaten(float x, float y, int points) {
    }

    default void onPlayerCaught(float x, float y) {
    }

    default void onExtraLife() {
    }

    default void onLevelCleared() {
    }

    default void onGameOver() {
    }
}
