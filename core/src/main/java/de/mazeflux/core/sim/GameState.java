package de.mazeflux.core.sim;

/**
 * Central game state of a running {@link GameSimulation}. All state
 * transitions are performed by the simulation itself so they can be
 * tested in one place:
 *
 * <pre>
 * RUNNING  -> PAUSED          (pause)
 * PAUSED   -> RUNNING         (resume)
 * RUNNING  -> LEVEL_COMPLETE  (last normal collectible collected)
 * RUNNING  -> GAME_OVER       (last life lost)
 * </pre>
 *
 * {@code LEVEL_COMPLETE} and {@code GAME_OVER} are terminal; the
 * platform layer starts a new simulation to play again.
 */
public enum GameState {

    /** Simulation is advancing; input is processed. */
    RUNNING,

    /** Simulation is fully halted; can be resumed. */
    PAUSED,

    /** All normal collectibles were collected. Terminal. */
    LEVEL_COMPLETE,

    /** The player lost the last life. Terminal. */
    GAME_OVER;

    /** @return whether this state can never be left again */
    public boolean isTerminal() {
        return this == LEVEL_COMPLETE || this == GAME_OVER;
    }
}
