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
     * A flow level was lost because no dot was eaten within
     * {@link GameSimulation#FLOW_WINDOW}. Each missed window costs one
     * level, so a fading flow calls this once per level (e.g. 4, 3, 2, 1),
     * each time right after {@link #onFlowLevelChanged(int)} with
     * {@code previousLevel - 1}. Not called when a streak below the first
     * level ends, nor when the flow resets because a life was lost or a
     * new round starts.
     *
     * @param previousLevel the flow level before the loss (1..{@link GameSimulation#MAX_FLOW})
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
