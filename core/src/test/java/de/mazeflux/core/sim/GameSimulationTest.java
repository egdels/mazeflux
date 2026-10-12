package de.mazeflux.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import de.mazeflux.core.level.GridPosition;
import de.mazeflux.core.level.TileMap;
import de.mazeflux.core.level.TileType;

/**
 * Tests for the fixed-step player simulation: wall collisions, turns
 * at intersections, input buffering and framerate independence.
 */
class GameSimulationTest {

    private static final float POSITION_TOLERANCE = 1e-3f;

    /**
     * Simple test maze (top-left origin):
     *
     * <pre>
     * #####
     * #...#
     * #.#.#
     * #...#
     * #####
     * </pre>
     */
    private static TileMap ringMap() {
        return mapOf(
                "#####",
                "#...#",
                "#.#.#",
                "#...#",
                "#####");
    }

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

    private static void advanceSteps(GameSimulation simulation, int steps) {
        for (int i = 0; i < steps; i++) {
            simulation.step();
        }
    }

    /** Fixed steps needed to cross exactly one tile (4 tiles/s at 60 steps/s). */
    private static final int STEPS_PER_TILE = 15;

    /** @return number of fixed steps needed to cross the given number of whole tiles */
    private static int stepsForTiles(int tiles) {
        return tiles * STEPS_PER_TILE;
    }

    @Test
    void playerDoesNotMoveWithoutInput() {
        GameSimulation simulation = new GameSimulation(ringMap(), new GridPosition(1, 1));
        ReadyPhase.skip(simulation);
        advanceSteps(simulation, 120);
        assertEquals(1f, simulation.player().x(), POSITION_TOLERANCE);
        assertEquals(1f, simulation.player().y(), POSITION_TOLERANCE);
    }

    @Test
    void playerMovesInRequestedDirection() {
        GameSimulation simulation = new GameSimulation(ringMap(), new GridPosition(1, 1));
        ReadyPhase.skip(simulation);
        simulation.requestDirection(Direction.RIGHT);
        advanceSteps(simulation, stepsForTiles(1));
        assertEquals(2f, simulation.player().x(), POSITION_TOLERANCE);
        assertEquals(1f, simulation.player().y(), POSITION_TOLERANCE);
    }

    @Test
    void playerCannotMoveIntoWall() {
        GameSimulation simulation = new GameSimulation(ringMap(), new GridPosition(1, 1));
        ReadyPhase.skip(simulation);
        simulation.requestDirection(Direction.UP);
        advanceSteps(simulation, 120);
        assertEquals(1f, simulation.player().x(), POSITION_TOLERANCE);
        assertEquals(1f, simulation.player().y(), POSITION_TOLERANCE);
        assertNull(simulation.player().currentDirection());
    }

    @Test
    void playerStopsAtWallAfterCorridor() {
        GameSimulation simulation = new GameSimulation(corridorMap(), new GridPosition(1, 1));
        ReadyPhase.skip(simulation);
        simulation.requestDirection(Direction.RIGHT);
        advanceSteps(simulation, 600);
        assertEquals(5f, simulation.player().x(), POSITION_TOLERANCE);
        assertEquals(1f, simulation.player().y(), POSITION_TOLERANCE);
        assertNull(simulation.player().currentDirection());
    }

    @Test
    void earlyDirectionWishIsBufferedAndAppliedAtIntersection() {
        GameSimulation simulation = new GameSimulation(ringMap(), new GridPosition(1, 1));
        ReadyPhase.skip(simulation);
        simulation.requestDirection(Direction.RIGHT);
        // Wish DOWN long before the intersection at (3,1) is reached.
        advanceSteps(simulation, 7);
        simulation.requestDirection(Direction.DOWN);
        assertEquals(Direction.DOWN, simulation.player().bufferedDirection());
        // Continue: player must keep going right, then turn down at (3,1).
        advanceSteps(simulation, stepsForTiles(3) - 7);
        assertEquals(3f, simulation.player().x(), POSITION_TOLERANCE);
        assertEquals(2f, simulation.player().y(), POSITION_TOLERANCE);
        assertEquals(Direction.DOWN, simulation.player().currentDirection());
        assertNull(simulation.player().bufferedDirection());
    }

    @Test
    void blockedDirectionWishDoesNotInterruptMovement() {
        GameSimulation simulation = new GameSimulation(ringMap(), new GridPosition(1, 1));
        ReadyPhase.skip(simulation);
        simulation.requestDirection(Direction.RIGHT);
        advanceSteps(simulation, 7);
        // DOWN is blocked at (2,1) by the inner wall; the player must
        // pass it going right and only turn at the next intersection.
        simulation.requestDirection(Direction.DOWN);
        advanceSteps(simulation, stepsForTiles(1) - 7);
        assertEquals(2f, simulation.player().x(), POSITION_TOLERANCE);
        assertEquals(1f, simulation.player().y(), POSITION_TOLERANCE);
        assertEquals(Direction.RIGHT, simulation.player().currentDirection());
        assertEquals(Direction.DOWN, simulation.player().bufferedDirection());
    }

    @Test
    void reversalIsAppliedImmediatelyBetweenTileCenters() {
        GameSimulation simulation = new GameSimulation(corridorMap(), new GridPosition(1, 1));
        ReadyPhase.skip(simulation);
        simulation.requestDirection(Direction.RIGHT);
        advanceSteps(simulation, 7);
        float positionBeforeReversal = simulation.player().x();
        assertTrue(positionBeforeReversal > 1f && positionBeforeReversal < 2f);
        simulation.requestDirection(Direction.LEFT);
        advanceSteps(simulation, 1);
        assertTrue(simulation.player().x() < positionBeforeReversal);
        assertEquals(Direction.LEFT, simulation.player().currentDirection());
    }

    @Test
    void movementIsIdenticalForDifferentRenderFrameTimings() {
        GameSimulation steady = new GameSimulation(ringMap(), new GridPosition(1, 1));
        ReadyPhase.skip(steady);
        GameSimulation jittery = new GameSimulation(ringMap(), new GridPosition(1, 1));
        ReadyPhase.skip(jittery);
        steady.requestDirection(Direction.RIGHT);
        jittery.requestDirection(Direction.RIGHT);

        // Total simulated time: 1.2 s in both cases.
        for (int i = 0; i < 72; i++) {
            steady.advance(1f / 60f);
        }
        float[] jitteryDeltas = {0.1f, 0.016f, 0.033f, 0.25f, 0.005f, 0.2f,
                0.05f, 0.016f, 0.25f, 0.15f, 0.13f};
        float total = 0f;
        for (float delta : jitteryDeltas) {
            jittery.advance(delta);
            total += delta;
        }
        assertEquals(1.2f, total, 1e-6f);

        assertEquals(steady.player().x(), jittery.player().x(), POSITION_TOLERANCE);
        assertEquals(steady.player().y(), jittery.player().y(), POSITION_TOLERANCE);
    }

    @Test
    void advanceOnlyExecutesWholeFixedSteps() {
        GameSimulation simulation = new GameSimulation(ringMap(), new GridPosition(1, 1));
        ReadyPhase.skip(simulation);
        simulation.requestDirection(Direction.RIGHT);
        // Half a step must not move the player at all.
        simulation.advance(GameSimulation.STEP_SECONDS / 2f);
        assertEquals(1f, simulation.player().x(), POSITION_TOLERANCE);
        // The second half completes one full fixed step.
        simulation.advance(GameSimulation.STEP_SECONDS / 2f);
        assertEquals(1f + PlayerActor.SPEED_TILES_PER_SECOND * GameSimulation.STEP_SECONDS,
                simulation.player().x(), POSITION_TOLERANCE);
    }

    @Test
    void renderPositionIsInterpolatedBetweenFixedSteps() {
        GameSimulation simulation = new GameSimulation(ringMap(), new GridPosition(1, 1));
        ReadyPhase.skip(simulation);
        simulation.requestDirection(Direction.RIGHT);
        simulation.advance(GameSimulation.STEP_SECONDS * 1.5f);

        float stepDistance = PlayerActor.SPEED_TILES_PER_SECOND * GameSimulation.STEP_SECONDS;
        PlayerActor player = simulation.player();
        assertEquals(1f + stepDistance, player.x(), POSITION_TOLERANCE);
        assertEquals(0.5f, simulation.interpolationAlpha(), 1e-3f);
        assertEquals(1f, player.renderX(0f), POSITION_TOLERANCE);
        assertEquals(1f + stepDistance / 2f,
                player.renderX(simulation.interpolationAlpha()), 1e-3f);
        assertEquals(player.x(), player.renderX(1f), POSITION_TOLERANCE);
    }

    @Test
    void pauseFreezesInterpolatedRenderPosition() {
        GameSimulation simulation = new GameSimulation(ringMap(), new GridPosition(1, 1));
        ReadyPhase.skip(simulation);
        simulation.requestDirection(Direction.RIGHT);
        simulation.advance(GameSimulation.STEP_SECONDS * 3.4f);
        float before = simulation.player().renderX(simulation.interpolationAlpha());

        simulation.pause();
        simulation.advance(1f);
        simulation.resume();

        assertEquals(before, simulation.player().renderX(simulation.interpolationAlpha()),
                POSITION_TOLERANCE);
    }

    /**
     * Corridor with two branches leading down at x=1 and x=5:
     *
     * <pre>
     * #########
     * #.......#
     * #.###.###
     * #.###.###
     * #########
     * </pre>
     */
    private static TileMap branchMap() {
        return mapOf(
                "#########",
                "#.......#",
                "#.###.###",
                "#.###.###",
                "#########");
    }

    @Test
    void lateTurnWishIsAppliedAtThePassedCenter() {
        GameSimulation simulation = new GameSimulation(branchMap(), new GridPosition(3, 1));
        ReadyPhase.skip(simulation);
        simulation.requestDirection(Direction.RIGHT);
        // 2 tiles + 3 steps: the player is 0.2 tiles past the branch at x=5.
        advanceSteps(simulation, stepsForTiles(2) + 3);
        assertEquals(5.2f, simulation.player().x(), POSITION_TOLERANCE);

        simulation.requestDirection(Direction.DOWN);
        advanceSteps(simulation, 1);

        assertEquals(Direction.DOWN, simulation.player().currentDirection());
        assertEquals(5f, simulation.player().x(), POSITION_TOLERANCE);
        // The overshoot continues downward: 0.2 + one step.
        assertEquals(1f + 0.2f + 1f / STEPS_PER_TILE, simulation.player().y(),
                POSITION_TOLERANCE);
    }

    @Test
    void turnWishTooLatePastTheCenterIsNotApplied() {
        GameSimulation simulation = new GameSimulation(branchMap(), new GridPosition(3, 1));
        ReadyPhase.skip(simulation);
        simulation.requestDirection(Direction.RIGHT);
        // 0.4 tiles past the branch: beyond the late turn tolerance.
        advanceSteps(simulation, stepsForTiles(2) + 6);

        simulation.requestDirection(Direction.DOWN);
        advanceSteps(simulation, 1);

        assertEquals(Direction.RIGHT, simulation.player().currentDirection());
        assertEquals(1f, simulation.player().y(), POSITION_TOLERANCE);
    }

    @Test
    void missedTurnWishExpiresBeforeALaterIntersection() {
        GameSimulation simulation = new GameSimulation(branchMap(), new GridPosition(1, 1));
        ReadyPhase.skip(simulation);
        simulation.requestDirection(Direction.RIGHT);
        // Wish DOWN about half a tile after passing the branch at x=1.
        advanceSteps(simulation, 8);
        simulation.requestDirection(Direction.DOWN);

        // Without expiry the player would turn at the branch at x=5.
        advanceSteps(simulation, stepsForTiles(8));

        assertEquals(7f, simulation.player().x(), POSITION_TOLERANCE);
        assertEquals(1f, simulation.player().y(), POSITION_TOLERANCE);
        assertNull(simulation.player().bufferedDirection());
    }

    @Test
    void wishTwoTilesBeforeTheIntersectionIsStillApplied() {
        GameSimulation simulation = new GameSimulation(branchMap(), new GridPosition(1, 1));
        ReadyPhase.skip(simulation);
        simulation.requestDirection(Direction.RIGHT);
        advanceSteps(simulation, stepsForTiles(2));
        assertEquals(3f, simulation.player().x(), POSITION_TOLERANCE);

        simulation.requestDirection(Direction.DOWN);
        advanceSteps(simulation, stepsForTiles(3));

        assertEquals(5f, simulation.player().x(), POSITION_TOLERANCE);
        assertEquals(2f, simulation.player().y(), POSITION_TOLERANCE);
        assertEquals(Direction.DOWN, simulation.player().currentDirection());
    }
}
