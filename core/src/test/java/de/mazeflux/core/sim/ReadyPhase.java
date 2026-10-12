package de.mazeflux.core.sim;

/**
 * Test helper: runs a simulation through its READY countdown so tests
 * that are not about the countdown can start in {@link GameState#RUNNING}.
 */
final class ReadyPhase {

    private ReadyPhase() {
    }

    /** Steps the simulation until the READY countdown is over. */
    static GameSimulation skip(GameSimulation simulation) {
        while (simulation.state() == GameState.READY) {
            simulation.step();
        }
        return simulation;
    }
}
