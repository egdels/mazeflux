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

    /**
     * The flow ended because no dot was eaten in time (called right after
     * {@link #onFlowLevelChanged(int)} with 0). Not called when the flow
     * resets because a life was lost or a new round starts.
     *
     * @param previousLevel the flow level that was lost (1..{@link GameSimulation#MAX_FLOW})
     */
    default void onFlowBroken(int previousLevel) {
    }

    /**
     * Few dots are left: the {@link EnemyType#BRUTE} stops scattering and
     * hunts a little faster until the level is cleared or a life is lost.
     */
    default void onHuntingStarted() {
    }

    default void onOrbEaten(float x, float y) {
    }

    default void onEnemyEaten(float x, float y, EnemyType type, int points) {
    }

    /** A gem appeared, also when a gem lost to a death is offered again. */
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
