package de.mazeflux.core.sim;

/** The phases of a level as the simulation runs through them. */
public enum GameState {

    /** Short countdown before play starts; a direction can already be chosen. */
    READY,

    /** Normal play. */
    RUNNING,

    /** The player was caught; the burst animation plays. */
    DYING,

    /** All dots are eaten; the maze flashes before the next level. */
    LEVEL_CLEAR,

    /** No lives left. */
    GAME_OVER,

    /** Halted by the player or because the app went to the background. */
    PAUSED;

    /** @return whether the level is still being played (including the short phases in between) */
    public boolean isActive() {
        return this == READY || this == RUNNING || this == DYING;
    }

    /** @return whether the level has ended */
    public boolean isTerminal() {
        return this == LEVEL_CLEAR || this == GAME_OVER;
    }
}
