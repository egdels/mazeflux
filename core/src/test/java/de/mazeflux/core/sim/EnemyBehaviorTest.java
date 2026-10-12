package de.mazeflux.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

import de.mazeflux.core.level.GridPosition;
import de.mazeflux.core.level.Level;
import de.mazeflux.core.level.LevelParser;
import de.mazeflux.core.level.TileMap;
import de.mazeflux.core.level.TileType;

/**
 * Session 4 tests for the enemy system: the four distinguishable enemy
 * types, the SCATTER/CHASE schedule, vulnerability, defeat with return
 * and respawn, collision rules and determinism of complete runs.
 */
class EnemyBehaviorTest {

    private static final float POSITION_TOLERANCE = 1e-3f;

    /**
     * Ring-shaped map (top-left origin) used for targeting tests:
     *
     * <pre>
     * #######
     * #.....#
     * #.###.#
     * #.....#
     * #######
     * </pre>
     */
    private static TileMap ringMap() {
        return mapOf(
                "#######",
                "#.....#",
                "#.###.#",
                "#.....#",
                "#######");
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

    private static EnemyActor enemy(EnemyType type, GridPosition start, EnemyState state) {
        return new EnemyActor(type, start, new GridPosition(1, 1), new Random(0), state);
    }

    private static void step(EnemyActor enemy, TileMap map, GridPosition playerTile,
                             Direction playerDirection, GridPosition referenceTile) {
        enemy.step(map, GameSimulation.STEP_SECONDS, EnemyState.CHASE,
                playerTile, playerDirection, referenceTile);
    }

    private static void advanceSteps(GameSimulation simulation, int steps) {
        for (int i = 0; i < steps; i++) {
            simulation.step();
        }
    }

    // --- enemy type targeting -------------------------------------------

    @Test
    void hunterHeadsDirectlyForThePlayer() {
        EnemyActor hunter = enemy(EnemyType.HUNTER, new GridPosition(3, 3), EnemyState.CHASE);

        step(hunter, ringMap(), new GridPosition(1, 1), null, new GridPosition(1, 1));

        assertEquals(Direction.LEFT, hunter.currentDirection());
    }

    @Test
    void predictorHeadsForTileAheadOfThePlayer() {
        EnemyActor predictor = enemy(EnemyType.PREDICTOR, new GridPosition(3, 3), EnemyState.CHASE);

        // Player at (1,1) moving right: prediction target is (5,1), so
        // the right way around the ring is shorter (unlike the hunter).
        step(predictor, ringMap(), new GridPosition(1, 1), Direction.RIGHT, new GridPosition(1, 1));

        assertEquals(Direction.RIGHT, predictor.currentDirection());
    }

    @Test
    void interceptorMirrorsPlayerAtReferenceEnemy() {
        EnemyActor interceptor = enemy(EnemyType.INTERCEPTOR, new GridPosition(3, 3), EnemyState.CHASE);
        EnemyActor hunter = enemy(EnemyType.HUNTER, new GridPosition(3, 3), EnemyState.CHASE);

        // Player at (3,1), reference enemy at (1,1): the interceptor
        // targets (5,1) and behaves differently from the hunter.
        step(interceptor, ringMap(), new GridPosition(3, 1), null, new GridPosition(1, 1));
        step(hunter, ringMap(), new GridPosition(3, 1), null, new GridPosition(1, 1));

        assertEquals(Direction.RIGHT, interceptor.currentDirection());
        assertEquals(Direction.LEFT, hunter.currentDirection());
    }

    @Test
    void wandererIsDeterministicForEqualSeeds() {
        TileMap map = ringMap();
        EnemyActor first = new EnemyActor(EnemyType.WANDERER, new GridPosition(3, 3),
                new GridPosition(1, 1), new Random(7), EnemyState.CHASE);
        EnemyActor second = new EnemyActor(EnemyType.WANDERER, new GridPosition(3, 3),
                new GridPosition(1, 1), new Random(7), EnemyState.CHASE);

        for (int i = 0; i < 600; i++) {
            step(first, map, new GridPosition(1, 1), null, new GridPosition(1, 1));
            step(second, map, new GridPosition(1, 1), null, new GridPosition(1, 1));
        }

        assertEquals(first.x(), second.x(), 0f);
        assertEquals(first.y(), second.y(), 0f);
    }

    // --- movement rules --------------------------------------------------

    @Test
    void enemyDoesNotReverseInsideACorridor() {
        TileMap map = corridorMap();
        EnemyActor hunter = enemy(EnemyType.HUNTER, new GridPosition(2, 1), EnemyState.CHASE);
        step(hunter, map, new GridPosition(5, 1), null, new GridPosition(5, 1));
        assertEquals(Direction.RIGHT, hunter.currentDirection());

        // The player is suddenly behind the enemy: no immediate reversal.
        for (int i = 0; i < 15; i++) {
            step(hunter, map, new GridPosition(1, 1), null, new GridPosition(1, 1));
        }

        assertEquals(Direction.RIGHT, hunter.currentDirection());
    }

    @Test
    void vulnerableEnemyFleesAndMovesSlower() {
        TileMap map = ringMap();
        EnemyActor hunter = enemy(EnemyType.HUNTER, new GridPosition(3, 1), EnemyState.CHASE);
        hunter.makeVulnerable();

        step(hunter, map, new GridPosition(1, 1), null, new GridPosition(1, 1));

        assertEquals(EnemyState.VULNERABLE, hunter.state());
        assertEquals(Direction.RIGHT, hunter.currentDirection());
        assertEquals(3f + EnemyActor.VULNERABLE_SPEED * GameSimulation.STEP_SECONDS,
                hunter.x(), POSITION_TOLERANCE);
    }

    @Test
    void vulnerabilityExpiresBackToGlobalMode() {
        TileMap map = ringMap();
        EnemyActor hunter = enemy(EnemyType.HUNTER, new GridPosition(3, 3), EnemyState.CHASE);
        hunter.makeVulnerable();

        int steps = (int) (EnemyActor.VULNERABLE_SECONDS / GameSimulation.STEP_SECONDS) + 2;
        for (int i = 0; i < steps; i++) {
            step(hunter, map, new GridPosition(1, 1), null, new GridPosition(1, 1));
        }

        assertEquals(EnemyState.CHASE, hunter.state());
    }

    @Test
    void defeatedEnemyReturnsToStartAndRespawns() {
        TileMap map = ringMap();
        GridPosition start = new GridPosition(3, 3);
        EnemyActor hunter = enemy(EnemyType.HUNTER, start, EnemyState.CHASE);
        for (int i = 0; i < 60; i++) {
            step(hunter, map, new GridPosition(1, 1), null, new GridPosition(1, 1));
        }
        assertNotEquals(start, hunter.tile());

        hunter.defeat();
        assertEquals(EnemyState.RETURNING, hunter.state());
        int i = 0;
        while (hunter.state() == EnemyState.RETURNING && i++ < 600) {
            step(hunter, map, new GridPosition(1, 1), null, new GridPosition(1, 1));
        }

        assertEquals(EnemyState.RESPAWNING, hunter.state());
        assertEquals(start, hunter.tile());

        int respawnSteps = (int) (EnemyActor.RESPAWN_SECONDS / GameSimulation.STEP_SECONDS) + 2;
        for (int j = 0; j < respawnSteps; j++) {
            step(hunter, map, new GridPosition(1, 1), null, new GridPosition(1, 1));
        }
        assertEquals(EnemyState.CHASE, hunter.state());
    }

    // --- global mode schedule ---------------------------------------------

    @Test
    void globalModeAlternatesBetweenScatterAndChase() {
        GameSimulation simulation = new GameSimulation(corridorMap(), new GridPosition(1, 1));
        ReadyPhase.skip(simulation);
        assertEquals(EnemyState.SCATTER, simulation.globalMode());

        advanceSteps(simulation, (int) (GameSimulation.SCATTER_SECONDS
                / GameSimulation.STEP_SECONDS) + 2);
        assertEquals(EnemyState.CHASE, simulation.globalMode());

        advanceSteps(simulation, (int) (GameSimulation.CHASE_SECONDS
                / GameSimulation.STEP_SECONDS) + 2);
        assertEquals(EnemyState.SCATTER, simulation.globalMode());
    }

    @Test
    void lostLifeRestartsWithAScatterPhase() {
        GameSimulation simulation = new GameSimulation(corridorMap(), new GridPosition(1, 1));
        ReadyPhase.skip(simulation);
        advanceSteps(simulation, (int) (GameSimulation.SCATTER_SECONDS
                / GameSimulation.STEP_SECONDS) + 2);
        assertEquals(EnemyState.CHASE, simulation.globalMode());

        simulation.loseLife();
        ReadyPhase.skip(simulation);

        // The respawned player is not hunted right away: a full
        // SCATTER phase passes before the enemies chase again.
        assertEquals(EnemyState.SCATTER, simulation.globalMode());
        advanceSteps(simulation, (int) (GameSimulation.SCATTER_SECONDS
                / GameSimulation.STEP_SECONDS) - 2);
        assertEquals(EnemyState.SCATTER, simulation.globalMode());
    }

    // --- full simulation --------------------------------------------------

    private static Level parse(String... rows) {
        return new LevelParser().parse(String.join("\n", rows));
    }

    @Test
    void enemyTypesAreAssignedByStartDigit() {
        Level level = parse(
                "#########",
                "#P..____#",
                "#_##_##_#",
                "#_1_2_3_#",
                "#_##4##_#",
                "#___.___#",
                "#########");
        GameSimulation simulation = new GameSimulation(level, 1L);
        ReadyPhase.skip(simulation);

        assertEquals(4, simulation.enemies().size());
        assertEquals(EnemyType.HUNTER, simulation.enemies().get(0).type());
        assertEquals(EnemyType.PREDICTOR, simulation.enemies().get(1).type());
        assertEquals(EnemyType.INTERCEPTOR, simulation.enemies().get(2).type());
        assertEquals(EnemyType.WANDERER, simulation.enemies().get(3).type());
    }

    @Test
    void touchingADangerousEnemyCostsALifeAndResetsActors() {
        // The dot at (1,2) stays uncollected so the level cannot be
        // completed before the enemy reaches the player.
        Level level = parse(
                "#######",
                "#P.._1#",
                "#.#___#",
                "#######");
        GameSimulation simulation = new GameSimulation(level, 1L);
        ReadyPhase.skip(simulation);
        simulation.requestDirection(Direction.RIGHT);

        int i = 0;
        while (simulation.lives() == GameSimulation.STARTING_LIVES && i++ < 600) {
            simulation.step();
        }

        assertEquals(GameSimulation.STARTING_LIVES - 1, simulation.lives());
        assertEquals(GameState.READY, simulation.state());
        assertEquals(1f, simulation.player().x(), POSITION_TOLERANCE);
        EnemyActor enemy = simulation.enemies().get(0);
        assertEquals(enemy.start(), enemy.tile());
    }

    @Test
    void defeatingVulnerableEnemyScoresWithoutLosingALife() {
        Level level = parse(
                "#######",
                "#.Po_1#",
                "#######");
        GameSimulation simulation = new GameSimulation(level, 1L);
        ReadyPhase.skip(simulation);
        simulation.requestDirection(Direction.RIGHT);

        int i = 0;
        while (simulation.score() < GameSimulation.ENEMY_POINTS && i++ < 600) {
            simulation.step();
        }

        assertTrue(simulation.score() >= GameSimulation.ENEMY_POINTS
                + GameSimulation.ENERGY_POINTS);
        assertEquals(GameSimulation.STARTING_LIVES, simulation.lives());
        assertEquals(GameState.RUNNING, simulation.state());
        EnemyState state = simulation.enemies().get(0).state();
        assertTrue(state == EnemyState.RETURNING || state == EnemyState.RESPAWNING);
    }

    @Test
    void equalSeedsProduceIdenticalRuns() {
        Level level = parse(
                "#########",
                "#P..____#",
                "#_##_##_#",
                "#_1_2_3_#",
                "#_##4##_#",
                "#___.___#",
                "#########");
        GameSimulation first = new GameSimulation(level, 42L);
        ReadyPhase.skip(first);
        GameSimulation second = new GameSimulation(level, 42L);
        ReadyPhase.skip(second);
        first.requestDirection(Direction.RIGHT);
        second.requestDirection(Direction.RIGHT);

        for (int i = 0; i < 600; i++) {
            first.step();
            second.step();
        }

        assertEquals(first.state(), second.state());
        assertEquals(first.score(), second.score());
        assertEquals(first.player().x(), second.player().x(), 0f);
        assertEquals(first.player().y(), second.player().y(), 0f);
        for (int i = 0; i < first.enemies().size(); i++) {
            assertEquals(first.enemies().get(i).x(), second.enemies().get(i).x(), 0f);
            assertEquals(first.enemies().get(i).y(), second.enemies().get(i).y(), 0f);
            assertEquals(first.enemies().get(i).state(), second.enemies().get(i).state());
        }
    }
}
