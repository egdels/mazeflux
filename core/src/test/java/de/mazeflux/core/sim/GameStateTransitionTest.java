package de.mazeflux.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import de.mazeflux.core.level.GridPosition;
import de.mazeflux.core.level.TileMap;
import de.mazeflux.core.level.TileType;

/**
 * Central tests for the session 3 game state machine: collecting,
 * scoring, lives, level completion, game over and the pause that must
 * fully halt the simulation.
 */
class GameStateTransitionTest {

    private static final float POSITION_TOLERANCE = 1e-3f;

    /**
     * Simple corridor (top-left origin), player start at (1,1):
     *
     * <pre>
     * #######
     * #P....#
     * #######
     * </pre>
     */
    private static TileMap corridorMap() {
        return mapOf(
                "#######",
                "#.....#",
                "#######");
    }

    private static TileMap mapOf(String... rows) {
        TileType[][] tiles = new TileType[rows.length][rows[0].length()];
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[0].length(); x++) {
                tiles[y][x] = rows[y].charAt(x) == '#' ? TileType.WALL : TileType.FLOOR;
            }
        }
        return new TileMap(tiles);
    }

    private static Set<GridPosition> positions(GridPosition... positions) {
        return new HashSet<>(Arrays.asList(positions));
    }

    private static void advanceSteps(GameSimulation simulation, int steps) {
        for (int i = 0; i < steps; i++) {
            simulation.step();
        }
    }

    private static GameSimulation corridorSimulation(Set<GridPosition> collectibles,
                                                     Set<GridPosition> energyItems) {
        return ReadyPhase.skip(new GameSimulation(corridorMap(), new GridPosition(1, 1),
                collectibles, energyItems));
    }

    @Test
    void collectingItemIncreasesScoreAndRemovesIt() {
        GameSimulation simulation = corridorSimulation(
                positions(new GridPosition(2, 1), new GridPosition(5, 1)),
                Collections.emptySet());

        simulation.requestDirection(Direction.RIGHT);
        advanceSteps(simulation, 30);

        assertEquals(GameSimulation.COLLECTIBLE_POINTS, simulation.score());
        assertFalse(simulation.remainingCollectibles().contains(new GridPosition(2, 1)));
        assertTrue(simulation.remainingCollectibles().contains(new GridPosition(5, 1)));
        assertEquals(GameState.RUNNING, simulation.state());
    }

    @Test
    void energyItemGivesPointsButDoesNotCompleteLevel() {
        GameSimulation simulation = corridorSimulation(
                positions(new GridPosition(5, 1)),
                positions(new GridPosition(2, 1)));

        simulation.requestDirection(Direction.RIGHT);
        advanceSteps(simulation, 30);

        assertEquals(GameSimulation.ENERGY_POINTS, simulation.score());
        assertTrue(simulation.remainingEnergyItems().isEmpty());
        assertEquals(GameState.RUNNING, simulation.state());
    }

    @Test
    void collectingLastCollectibleCompletesLevel() {
        GameSimulation simulation = corridorSimulation(
                positions(new GridPosition(2, 1)),
                Collections.emptySet());

        simulation.requestDirection(Direction.RIGHT);
        advanceSteps(simulation, 60);

        assertEquals(GameState.LEVEL_COMPLETE, simulation.state());
        assertTrue(simulation.remainingCollectibles().isEmpty());
    }

    @Test
    void terminalStateHaltsSimulationAndIgnoresPause() {
        GameSimulation simulation = corridorSimulation(
                positions(new GridPosition(2, 1)),
                Collections.emptySet());
        simulation.requestDirection(Direction.RIGHT);
        advanceSteps(simulation, 60);
        assertEquals(GameState.LEVEL_COMPLETE, simulation.state());

        float x = simulation.player().x();
        simulation.advance(1f);
        simulation.step();
        simulation.pause();
        simulation.togglePause();

        assertEquals(GameState.LEVEL_COMPLETE, simulation.state());
        assertEquals(x, simulation.player().x(), POSITION_TOLERANCE);
    }

    @Test
    void pauseFullyStopsSimulation() {
        GameSimulation simulation = corridorSimulation(
                positions(new GridPosition(5, 1)),
                Collections.emptySet());
        simulation.requestDirection(Direction.RIGHT);
        advanceSteps(simulation, 15);
        float x = simulation.player().x();

        simulation.pause();
        assertEquals(GameState.PAUSED, simulation.state());
        simulation.advance(5f);
        simulation.step();

        assertEquals(x, simulation.player().x(), POSITION_TOLERANCE);
        assertEquals(0, simulation.score());
    }

    @Test
    void resumeDoesNotReplayTimeAccumulatedWhilePaused() {
        GameSimulation simulation = corridorSimulation(
                positions(new GridPosition(5, 1)),
                Collections.emptySet());
        simulation.requestDirection(Direction.RIGHT);
        advanceSteps(simulation, 15);
        float x = simulation.player().x();

        simulation.pause();
        simulation.advance(5f);
        simulation.resume();
        assertEquals(GameState.RUNNING, simulation.state());
        simulation.advance(GameSimulation.STEP_SECONDS / 2f);

        assertEquals(x, simulation.player().x(), POSITION_TOLERANCE);
    }

    @Test
    void directionWishesAreIgnoredWhilePaused() {
        GameSimulation simulation = corridorSimulation(
                positions(new GridPosition(5, 1)),
                Collections.emptySet());

        simulation.pause();
        simulation.requestDirection(Direction.RIGHT);

        assertNull(simulation.player().bufferedDirection());
    }

    @Test
    void togglePauseSwitchesBetweenRunningAndPaused() {
        GameSimulation simulation = corridorSimulation(
                positions(new GridPosition(5, 1)),
                Collections.emptySet());

        simulation.togglePause();
        assertEquals(GameState.PAUSED, simulation.state());
        simulation.togglePause();
        assertEquals(GameState.RUNNING, simulation.state());
    }

    @Test
    void losingLifeResetsPlayerToStart() {
        GameSimulation simulation = corridorSimulation(
                positions(new GridPosition(5, 1)),
                Collections.emptySet());
        simulation.requestDirection(Direction.RIGHT);
        advanceSteps(simulation, 30);

        simulation.loseLife();

        assertEquals(GameSimulation.STARTING_LIVES - 1, simulation.lives());
        assertEquals(GameState.READY, simulation.state());
        assertEquals(1f, simulation.player().x(), POSITION_TOLERANCE);
        assertEquals(1f, simulation.player().y(), POSITION_TOLERANCE);
    }

    @Test
    void newSimulationHoldsActorsDuringReadyCountdown() {
        GameSimulation simulation = new GameSimulation(corridorMap(), new GridPosition(1, 1),
                positions(new GridPosition(5, 1)), Collections.emptySet());
        assertEquals(GameState.READY, simulation.state());

        // A direction chosen during the countdown is kept ...
        simulation.requestDirection(Direction.RIGHT);
        for (int i = 0; i < 19; i++) {
            simulation.advance(0.1f);
        }
        assertEquals(GameState.READY, simulation.state());
        assertEquals(1f, simulation.player().x(), POSITION_TOLERANCE);

        // ... and applied as soon as the countdown is over.
        simulation.advance(0.2f);
        assertEquals(GameState.RUNNING, simulation.state());
        assertTrue(simulation.player().x() > 1f);
    }

    @Test
    void losingLifeRestartsReadyCountdown() {
        GameSimulation simulation = corridorSimulation(
                positions(new GridPosition(5, 1)),
                Collections.emptySet());

        simulation.loseLife();

        assertEquals(GameState.READY, simulation.state());
        assertEquals(GameSimulation.READY_SECONDS, simulation.readySecondsLeft(),
                POSITION_TOLERANCE);
        simulation.advance(0.2f);
        simulation.advance(0.2f);
        assertEquals(GameSimulation.READY_SECONDS - 0.4f, simulation.readySecondsLeft(),
                GameSimulation.STEP_SECONDS);
    }

    @Test
    void pauseDuringReadyResumesIntoReady() {
        GameSimulation simulation = new GameSimulation(corridorMap(), new GridPosition(1, 1),
                positions(new GridPosition(5, 1)), Collections.emptySet());
        simulation.advance(0.5f);
        float left = simulation.readySecondsLeft();

        simulation.togglePause();
        assertEquals(GameState.PAUSED, simulation.state());
        simulation.advance(5f);

        simulation.togglePause();
        assertEquals(GameState.READY, simulation.state());
        assertEquals(left, simulation.readySecondsLeft(), POSITION_TOLERANCE);
    }

    @Test
    void losingLastLifeEndsGame() {
        GameSimulation simulation = corridorSimulation(
                positions(new GridPosition(5, 1)),
                Collections.emptySet());

        for (int i = 0; i < GameSimulation.STARTING_LIVES; i++) {
            simulation.loseLife();
        }

        assertEquals(0, simulation.lives());
        assertEquals(GameState.GAME_OVER, simulation.state());

        simulation.loseLife();
        assertEquals(0, simulation.lives());
        assertEquals(GameState.GAME_OVER, simulation.state());
    }

    @Test
    void terminalStatesAreMarkedTerminal() {
        assertTrue(GameState.LEVEL_COMPLETE.isTerminal());
        assertTrue(GameState.GAME_OVER.isTerminal());
        assertFalse(GameState.RUNNING.isTerminal());
        assertFalse(GameState.PAUSED.isTerminal());
    }
}
