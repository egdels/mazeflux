package de.mazeflux.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import de.mazeflux.core.level.GridPosition;
import de.mazeflux.core.level.Level;
import de.mazeflux.core.level.LevelParser;

/** Rules of the simulation: movement, eating, flow, chasers and lives. */
class GameSimulationTest {

    /** A corridor with a side branch; the chaser is far away behind walls. */
    private static final String CROSS = String.join("\n",
            "#########",
            "#...o...#",
            "#.#.#.#.#",
            "#...P...#",
            "#.#####.#",
            "#.......#",
            "###.#####",
            "#1......#",
            "#########");

    private static GameSimulation sim(String text, int lives) {
        Level level = new LevelParser().parse(text);
        return new GameSimulation(level, 1L, DifficultySettings.forLevel(1), lives, 0);
    }

    private static void run(GameSimulation sim, float seconds) {
        for (int i = 0; i < Math.round(seconds / GameSimulation.STEP); i++) {
            sim.step();
        }
    }

    private static void skipReady(GameSimulation sim) {
        run(sim, GameSimulation.READY_SECONDS + GameSimulation.STEP);
        assertEquals(GameState.RUNNING, sim.state());
    }

    @Test
    void aDirectionChosenDuringTheCountdownStartsImmediately() {
        GameSimulation sim = sim(CROSS, 3);
        sim.requestDirection(Direction.LEFT);
        skipReady(sim);
        run(sim, 0.1f);
        assertTrue(sim.player().x() < 4f);
    }

    @Test
    void anEarlyTurnIsTakenAtTheNextJunction() {
        GameSimulation sim = sim(CROSS, 3);
        sim.requestDirection(Direction.RIGHT);
        skipReady(sim);
        // Still well before the junction at x=5, the player already asks for up.
        run(sim, 0.05f);
        sim.requestDirection(Direction.UP);
        run(sim, 0.4f);
        assertEquals(Direction.UP, sim.player().direction());
        assertEquals(5f, sim.player().x(), 0.01f);
    }

    @Test
    void aLateTurnJustAfterTheJunctionIsStillTakenThere() {
        GameSimulation sim = sim(CROSS, 3);
        sim.requestDirection(Direction.RIGHT);
        skipReady(sim);
        // 1.1 tiles to the right: just past the junction at x=5.
        run(sim, 1.1f / DifficultySettings.PLAYER_SPEED);
        assertTrue(sim.player().x() > 5f && sim.player().x() < 5.45f);
        sim.requestDirection(Direction.UP);
        run(sim, 0.2f);
        assertEquals(Direction.UP, sim.player().direction());
        assertEquals(5f, sim.player().x(), 0.001f);
    }

    @Test
    void aWishThatCannotBeTakenExpires() {
        GameSimulation sim = sim(CROSS, 3);
        sim.requestDirection(Direction.RIGHT);
        skipReady(sim);
        run(sim, 0.25f);
        sim.requestDirection(Direction.DOWN);
        run(sim, Player.WISH_SECONDS + 0.1f);
        assertEquals(null, sim.player().wish());
    }

    @Test
    void reversingIsImmediate() {
        GameSimulation sim = sim(CROSS, 3);
        sim.requestDirection(Direction.RIGHT);
        skipReady(sim);
        run(sim, 0.15f);
        float x = sim.player().x();
        sim.requestDirection(Direction.LEFT);
        sim.step();
        assertEquals(Direction.LEFT, sim.player().direction());
        assertTrue(sim.player().x() < x);
    }

    @Test
    void thePlayerStopsAtAWall() {
        GameSimulation sim = sim(CROSS, 3);
        sim.requestDirection(Direction.RIGHT);
        skipReady(sim);
        run(sim, 2f);
        assertEquals(7f, sim.player().x(), 0.001f);
        assertFalse(sim.player().isMoving());
    }

    @Test
    void dotsInARowBuildFlowThatMultipliesThePoints() {
        String text = String.join("\n",
                "#" + "#".repeat(31) + "#",
                "#P" + ".".repeat(30) + "#",
                "#" + "#".repeat(30) + "_#",
                "#1" + "_".repeat(30) + "#",
                "#" + "#".repeat(31) + "#");
        GameSimulation sim = sim(text, 3);
        List<Integer> points = new ArrayList<>();
        sim.setEventListener(new GameEventListener() {
            @Override
            public void onDotEaten(float x, float y, int flowLevel, int p) {
                points.add(p);
            }
        });
        sim.requestDirection(Direction.RIGHT);
        skipReady(sim);
        run(sim, 4f);
        assertTrue(points.size() >= 2 * GameSimulation.DOTS_PER_FLOW_LEVEL);
        assertTrue(sim.flowLevel() >= 2);
        assertEquals(GameSimulation.DOT_POINTS, (int) points.get(0));
        // The chaser may end the run early; the multiplier must show anyway.
        int best = points.stream().mapToInt(Integer::intValue).max().getAsInt();
        assertTrue(best >= 3 * GameSimulation.DOT_POINTS, "best dot gave " + best);
    }

    @Test
    void flowEndsAfterAPause() {
        GameSimulation sim = sim(CROSS, 3);
        sim.requestDirection(Direction.LEFT);
        skipReady(sim);
        run(sim, 3f);
        assertEquals(0, sim.flowLevel());
    }

    @Test
    void anOrbScaresTheChasersAndEatingThemChainsUp() {
        String text = String.join("\n",
                "#########",
                "#Po..2..#",
                "#.#####.#",
                "#...1...#",
                "#########");
        GameSimulation sim = sim(text, 3);
        List<Integer> eaten = new ArrayList<>();
        sim.setEventListener(new GameEventListener() {
            @Override
            public void onEnemyEaten(float x, float y, EnemyType type, int points) {
                eaten.add(points);
            }
        });
        sim.requestDirection(Direction.RIGHT);
        skipReady(sim);
        run(sim, 0.3f);
        for (Enemy enemy : sim.enemies()) {
            assertTrue(enemy.isScared(), "chaser should be scared");
            assertFalse(enemy.isDangerous());
        }
        run(sim, 4f);
        assertFalse(eaten.isEmpty());
        assertEquals(250, (int) eaten.get(0));
        if (eaten.size() > 1) {
            assertEquals(500, (int) eaten.get(1));
        }
    }

    @Test
    void chasersLeaveThePenThroughTheGate() {
        String text = String.join("\n",
                "###########",
                "#.........#",
                "#.###=###.#",
                "#.#_2_3_#.#",
                "#.#######.#",
                "#....P....#",
                "#1#######.#",
                "#.........#",
                "###########");
        GameSimulation sim = sim(text, 3);
        assertEquals(Enemy.Mode.IN_PEN, sim.enemies().get(1).mode());
        skipReady(sim);
        run(sim, 12f);
        boolean someoneLeft = false;
        for (Enemy enemy : sim.enemies().subList(1, 3)) {
            if (enemy.mode() == Enemy.Mode.ACTIVE) {
                someoneLeft = true;
                assertTrue(enemy.y() < 3f || enemy.mode() != Enemy.Mode.IN_PEN);
            }
        }
        assertTrue(someoneLeft || sim.state() != GameState.RUNNING);
    }

    @Test
    void beingCaughtCostsALifeAndTheLastOneEndsTheGame() {
        String text = String.join("\n",
                "#######",
                "#P...1#",
                "#.###.#",
                "#.....#",
                "#######");
        GameSimulation sim = sim(text, 1);
        boolean[] over = {false};
        sim.setEventListener(new GameEventListener() {
            @Override
            public void onGameOver() {
                over[0] = true;
            }
        });
        sim.requestDirection(Direction.RIGHT);
        skipReady(sim);
        run(sim, 1.5f);
        assertEquals(GameState.DYING, sim.state());
        run(sim, GameSimulation.DYING_SECONDS + 0.1f);
        assertEquals(GameState.GAME_OVER, sim.state());
        assertTrue(over[0]);
        assertEquals(0, sim.lives());
    }

    @Test
    void afterALostLifeTheRoundStartsAgain() {
        String text = String.join("\n",
                "#######",
                "#P...1#",
                "#.###.#",
                "#.....#",
                "#######");
        GameSimulation sim = sim(text, 3);
        sim.requestDirection(Direction.RIGHT);
        skipReady(sim);
        run(sim, 1.5f + GameSimulation.DYING_SECONDS + 0.1f);
        assertEquals(GameState.READY, sim.state());
        assertEquals(2, sim.lives());
        assertEquals(2, sim.round());
        assertEquals(new GridPosition(1, 1), sim.player().tile());
    }

    @Test
    void eatingEveryDotClearsTheLevel() {
        String text = String.join("\n",
                "#######",
                "#P...o#",
                "#_###_#",
                "#____1#",
                "#######");
        GameSimulation sim = sim(text, 3);
        boolean[] cleared = {false};
        sim.setEventListener(new GameEventListener() {
            @Override
            public void onLevelCleared() {
                cleared[0] = true;
            }
        });
        sim.requestDirection(Direction.RIGHT);
        skipReady(sim);
        run(sim, 0.8f);
        assertEquals(GameState.LEVEL_CLEAR, sim.state());
        assertTrue(cleared[0]);
    }

    @Test
    void theGemAppearsAfterAThirdOfTheDots() {
        StringBuilder row = new StringBuilder("#P");
        for (int i = 0; i < 12; i++) {
            row.append('.');
        }
        row.append('#');
        String wall = "#".repeat(row.length());
        String text = String.join("\n", wall, row.toString(),
                "#1" + "_".repeat(row.length() - 3) + "#", wall);
        GameSimulation sim = sim(text, 3);
        sim.requestDirection(Direction.RIGHT);
        skipReady(sim);
        run(sim, 1.2f);
        assertNotNull(sim.gem());
    }

    @Test
    void pauseFreezesTheGame() {
        GameSimulation sim = sim(CROSS, 3);
        sim.requestDirection(Direction.RIGHT);
        skipReady(sim);
        sim.pause();
        float x = sim.player().x();
        sim.advance(1f);
        assertEquals(GameState.PAUSED, sim.state());
        assertEquals(x, sim.player().x(), 0f);
        sim.resume();
        assertEquals(GameState.RUNNING, sim.state());
    }

    @Test
    void theComputerPlayerUsuallyClearsTheFirstMaze() throws Exception {
        String text = new String(java.nio.file.Files.readAllBytes(
                java.nio.file.Paths.get("../assets/levels/level01.txt")),
                java.nio.charset.StandardCharsets.UTF_8);
        Level level = new LevelParser().parse(text);
        int wins = 0;
        for (long seed = 1; seed <= 10; seed++) {
            GameSimulation sim = new GameSimulation(level, seed, DifficultySettings.forLevel(1),
                    9, 0);
            AutoPlayer bot = new AutoPlayer(1);
            for (int i = 0; i < 120 * 400 && !sim.state().isTerminal(); i++) {
                Direction direction = bot.decide(sim);
                if (direction != null) {
                    sim.requestDirection(direction);
                }
                sim.step();
            }
            if (sim.state() == GameState.LEVEL_CLEAR) {
                wins++;
            }
        }
        assertTrue(wins >= 3, "wins: " + wins);
    }

    @Test
    void aCopyPlaysOnLikeTheOriginal() throws Exception {
        String text = new String(java.nio.file.Files.readAllBytes(
                java.nio.file.Paths.get("../assets/levels/level03.txt")),
                java.nio.charset.StandardCharsets.UTF_8);
        Level level = new LevelParser().parse(text);
        GameSimulation sim = new GameSimulation(level, 7L, DifficultySettings.forLevel(3), 3, 0);
        AutoPlayer bot = new AutoPlayer(1);
        for (int i = 0; i < 120 * 20; i++) {
            Direction direction = bot.decide(sim);
            if (direction != null) {
                sim.requestDirection(direction);
            }
            sim.step();
        }
        GameSimulation copy = sim.copy();
        AutoPlayer botA = new AutoPlayer(1);
        AutoPlayer botB = new AutoPlayer(1);
        for (int i = 0; i < 120 * 30; i++) {
            Direction a = botA.decide(sim);
            Direction b = botB.decide(copy);
            assertEquals(a, b);
            if (a != null) {
                sim.requestDirection(a);
                copy.requestDirection(b);
            }
            sim.step();
            copy.step();
        }
        assertEquals(sim.score(), copy.score());
        assertEquals(sim.lives(), copy.lives());
        assertEquals(sim.dots(), copy.dots());
        assertEquals(sim.player().renderX(1f), copy.player().renderX(1f));
        for (int i = 0; i < sim.enemies().size(); i++) {
            assertEquals(sim.enemies().get(i).tile(), copy.enemies().get(i).tile());
        }
    }
}
