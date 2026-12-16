package de.mazeflux.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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

    private static Level asset(int number) throws Exception {
        String text = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(
                String.format("../assets/levels/level%02d.txt", number))),
                java.nio.charset.StandardCharsets.UTF_8);
        return new LevelParser().parse(text);
    }

    private static void set(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    /** Ends the scatter waves, so the chasers hunt from now on. */
    private static void huntForGood(GameSimulation sim) throws Exception {
        set(sim, "wave", 9);
        set(sim, "scattering", false);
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
    void aLateSwipeStillTurnsAtTheJunctionJustPassed() {
        GameSimulation sim = sim(CROSS, 3);
        sim.requestDirection(Direction.RIGHT);
        skipReady(sim);
        // 0.65 tiles past the junction at x=5, already in the next tile.
        while (sim.player().x() < 5.65f) {
            sim.step();
        }
        sim.requestDirection(Direction.UP);
        run(sim, 0.25f);
        assertEquals(Direction.UP, sim.player().direction());
        assertEquals(5f, sim.player().x(), 0.001f);
        assertTrue(sim.player().y() < 3f);
    }

    @Test
    void aWishIsDroppedAtTheJunctionItCouldNotBeTakenAt() {
        GameSimulation sim = sim(CROSS, 3);
        sim.requestDirection(Direction.RIGHT);
        skipReady(sim);
        // Down is closed at the junction x=5 but open at x=7.
        run(sim, 0.1f);
        sim.requestDirection(Direction.DOWN);
        run(sim, 0.4f);
        assertEquals(null, sim.player().wish());
        run(sim, 0.4f);
        assertEquals(Direction.RIGHT, sim.player().direction());
        assertEquals(3f, sim.player().y(), 0.001f);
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
    void nobodyCanHideFromTheChasersInThePocketsOfTheFirstMaze() throws Exception {
        Level level = asset(1);
        // Tiles where a motionless player used to be safe forever.
        int[][] pockets = {{7, 23}, {1, 25}, {13, 25}, {2, 19}};
        for (int[] pocket : pockets) {
            GameSimulation sim = new GameSimulation(level, 1L, DifficultySettings.forLevel(1),
                    9, 0);
            Player player = sim.player();
            set(player, "x", (float) pocket[0]);
            set(player, "y", (float) pocket[1]);
            set(player, "previousX", (float) pocket[0]);
            set(player, "previousY", (float) pocket[1]);
            huntForGood(sim);
            boolean caught = false;
            for (int i = 0; i < 120 * 45 && !caught; i++) {
                // Without the stall breaker: the BRUTE's shortest path alone must do it.
                set(sim, "stillTime", 0f);
                sim.step();
                caught = sim.state() == GameState.DYING;
            }
            assertTrue(caught, "safe at " + pocket[0] + "," + pocket[1]);
        }
    }

    @Test
    void fewDotsLeftMakeTheBruteHunt() {
        String text = String.join("\n",
                "#########",
                "#P.....o#",
                "#.#####.#",
                "#...1...#",
                "#########");
        GameSimulation sim = sim(text, 3);
        int[] started = {0};
        sim.setEventListener(new GameEventListener() {
            @Override
            public void onHuntingStarted() {
                started[0]++;
            }
        });
        assertFalse(sim.isHunting());
        skipReady(sim);
        sim.step();
        assertTrue(sim.dotsLeft() <= GameSimulation.HUNTING_DOTS);
        assertTrue(sim.isHunting());
        assertEquals(1, started[0]);
        assertEquals(EnemyType.BRUTE, sim.enemies().get(0).type());
    }

    @Test
    void theNearestDotIsFoundByWalkingDistance() {
        String text = String.join("\n",
                "#######",
                "#P#.__#",
                "#_#_#_#",
                "#_____#",
                "#####1#",
                "#######");
        GameSimulation sim = sim(text, 3);
        // (3,1) is two tiles away as the crow flies but six on foot.
        assertEquals(new GridPosition(3, 1), sim.nearestDot());
        assertEquals(1, sim.dotsLeft());
    }

    @Test
    void losingTheFlowIsReported() {
        String text = String.join("\n",
                "#" + "#".repeat(40) + "#",
                "#P" + ".".repeat(34) + "o____#",
                "#.###=" + "#".repeat(35) + "#",
                "####_1_" + "#".repeat(34) + "#",
                "#" + "#".repeat(40) + "#");
        GameSimulation sim = sim(text, 3);
        List<Integer> broken = new ArrayList<>();
        sim.setEventListener(new GameEventListener() {
            @Override
            public void onFlowBroken(int previousLevel) {
                broken.add(previousLevel);
            }
        });
        sim.requestDirection(Direction.RIGHT);
        skipReady(sim);
        while (sim.orbs().size() == 1 && sim.state() == GameState.RUNNING) {
            sim.step();
        }
        // The orb was eaten at the top flow level: it lasts longer.
        assertEquals(GameSimulation.MAX_FLOW, sim.flowLevel());
        assertEquals(DifficultySettings.forLevel(1).scaredSeconds()
                + GameSimulation.MAX_FLOW_ORB_BONUS, sim.enemies().get(0).scaredLeft(), 0.05f);
        assertTrue(broken.isEmpty());
        run(sim, GameSimulation.FLOW_WINDOW + 0.1f);
        assertEquals(0, sim.flowLevel());
        assertEquals(List.of(GameSimulation.MAX_FLOW), broken);
    }

    @Test
    void aScaredChaserIsEatenFromFurtherAwayThanADangerousOneCatches() {
        assertTrue(GameSimulation.EAT_DISTANCE > GameSimulation.CATCH_DISTANCE + 0.2f);
    }

    /** Level 8 (fast chasers), chaser 4 is the drifter in the corridor, the others wait in the pen. */
    private static final String DRIFTER_CORRIDOR = String.join("\n",
            "#####################",
            "#.......P.......4...#",
            "##########=##########",
            "#########123#########",
            "#####################");

    @Test
    void theDrifterWindsUpAndChargesAtAPlayerAheadNoFasterThanTheCap() throws Exception {
        Level level = new LevelParser().parse(DRIFTER_CORRIDOR);
        GameSimulation sim = new GameSimulation(level, 1L, DifficultySettings.forLevel(8), 3, 0);
        Enemy drifter = sim.enemies().get(3);
        assertEquals(EnemyType.DRIFTER, drifter.type());
        huntForGood(sim);
        sim.requestDirection(Direction.LEFT);
        skipReady(sim);
        float windUpStart = -1f;
        float chargeStart = -1f;
        float chargeX = 0f;
        for (int i = 0; i < 120 * 2 && sim.state() == GameState.RUNNING; i++) {
            sim.step();
            if (windUpStart < 0f && drifter.isWindingUp()) {
                windUpStart = sim.clock();
            }
            if (chargeStart < 0f && drifter.isCharging()) {
                chargeStart = sim.clock();
                chargeX = drifter.x();
            }
            if (chargeStart > 0f && sim.clock() - chargeStart >= 0.2f - 1e-4f) {
                break;
            }
        }
        assertTrue(windUpStart > 0f, "no wind-up");
        assertTrue(chargeStart > windUpStart, "no charge");
        assertEquals(GameSimulation.CHARGE_WIND_UP, chargeStart - windUpStart, 0.02f);
        float speed = (chargeX - drifter.x()) / 0.2f;
        assertEquals(DifficultySettings.PLAYER_SPEED * GameSimulation.CHARGE_SPEED_CAP, speed, 0.1f);
    }

    @Test
    void theDrifterDoesNotChargeAtAPlayerBehindIt() throws Exception {
        Level level = new LevelParser().parse(DRIFTER_CORRIDOR.replace("P.......4", ".....4..P"));
        GameSimulation sim = new GameSimulation(level, 1L, DifficultySettings.forLevel(8), 3, 0);
        Enemy drifter = sim.enemies().get(3);
        huntForGood(sim);
        skipReady(sim);
        for (int i = 0; i < 120 && drifter.direction() == Direction.LEFT; i++) {
            sim.step();
            assertFalse(drifter.isCharging() || drifter.isWindingUp());
        }
    }

    @Test
    void theSecondLoopAlwaysBringsFourChasersAndTheFirstLevelADrifter() throws Exception {
        Level level = asset(1);
        assertEquals(2, level.enemyStarts().size());
        GameSimulation first = new GameSimulation(level, 1L, DifficultySettings.forLevel(1), 3, 0);
        assertEquals(EnemyType.BRUTE, first.enemies().get(0).type());
        assertEquals(EnemyType.DRIFTER, first.enemies().get(1).type());
        GameSimulation loop = new GameSimulation(level, 1L, DifficultySettings.forLevel(11), 3, 0);
        assertEquals(4, loop.enemies().size());
        Set<GridPosition> starts = new HashSet<>();
        for (Enemy enemy : loop.enemies()) {
            assertEquals(EnemyType.forIndex(enemy.index()), enemy.type());
            assertTrue(starts.add(enemy.start()), "shared start " + enemy.start());
        }
        assertTrue(loop.pen().contains(loop.enemies().get(2).start()));
        assertTrue(loop.pen().contains(loop.enemies().get(3).start()));
        assertEquals(Enemy.Mode.IN_PEN, loop.enemies().get(3).mode());
        assertTrue(loop.enemies().get(3).releaseIn() > 0f);
    }

    @Test
    void theDifficultyKeepsRisingSlowlyInTheSecondLoop() {
        DifficultySettings twelve = DifficultySettings.forLevel(12);
        DifficultySettings sixteen = DifficultySettings.forLevel(16);
        assertTrue(sixteen.enemySpeed() > twelve.enemySpeed());
        assertEquals(0.97f * DifficultySettings.PLAYER_SPEED, sixteen.enemySpeed(), 0.01f);
        assertTrue(sixteen.releaseInterval() < twelve.releaseInterval());
        assertEquals(sixteen.enemySpeed(), DifficultySettings.forLevel(30).enemySpeed(), 0f);
        assertTrue(DifficultySettings.forLevel(9).scaredSeconds() >= 3.5f);
        assertTrue(DifficultySettings.forLevel(30).scaredSeconds() >= 3.5f);
    }

    @Test
    void figuresHoldStillForRenderingWhileTheGameStands() {
        String text = String.join("\n",
                "#######",
                "#P...1#",
                "#.###.#",
                "#.....#",
                "#######");
        GameSimulation sim = sim(text, 3);
        sim.requestDirection(Direction.RIGHT);
        skipReady(sim);
        while (sim.state() == GameState.RUNNING) {
            sim.step();
        }
        assertEquals(GameState.DYING, sim.state());
        sim.step();
        assertEquals(sim.player().x(), sim.player().renderX(0f), 0f);
        Enemy enemy = sim.enemies().get(0);
        assertEquals(enemy.x(), enemy.renderX(0f), 0f);
        assertEquals(enemy.y(), enemy.renderY(0f), 0f);
    }

    @Test
    void aGemLostToADeathIsOfferedAgain() throws Exception {
        String text = String.join("\n",
                "#######",
                "#P...1#",
                "#.###.#",
                "#.....#",
                "#######");
        GameSimulation sim = sim(text, 3);
        int[] shown = {0};
        sim.setEventListener(new GameEventListener() {
            @Override
            public void onGemAppeared(float x, float y) {
                shown[0]++;
            }
        });
        sim.requestDirection(Direction.RIGHT);
        skipReady(sim);
        set(sim, "gem", new GridPosition(1, 3));
        set(sim, "gemLeft", 5f);
        run(sim, 1.5f + GameSimulation.DYING_SECONDS + 0.1f);
        assertEquals(GameState.READY, sim.state());
        assertNotNull(sim.gem());
        assertEquals(GameSimulation.GEM_SECONDS, sim.gemLeft(), 0f);
        assertEquals(1, shown[0]);
    }

    @Test
    void theGemAppearsAwayFromTheChasersAndNotAlwaysOnTheStart() throws Exception {
        Level level = asset(2);
        Set<GridPosition> tiles = new HashSet<>();
        for (long seed = 1; seed <= 6; seed++) {
            GameSimulation sim = new GameSimulation(level, seed, DifficultySettings.forLevel(2),
                    99, 0);
            AutoPlayer bot = new AutoPlayer(2);
            for (int i = 0; i < 120 * 200 && sim.gem() == null && !sim.state().isTerminal(); i++) {
                Direction direction = bot.decide(sim);
                if (direction != null) {
                    sim.requestDirection(direction);
                }
                sim.step();
            }
            GridPosition gem = sim.gem();
            assertNotNull(gem);
            assertTrue(level.tileMap().isWalkable(gem.x(), gem.y()));
            for (Enemy enemy : sim.enemies()) {
                if (enemy.isDangerous()) {
                    int d = Math.abs(enemy.tile().x() - gem.x()) + Math.abs(enemy.tile().y() - gem.y());
                    assertTrue(d >= GameSimulation.GEM_SAFE_DISTANCE, "gem next to a chaser");
                }
            }
            tiles.add(gem);
        }
        assertTrue(tiles.size() >= 3, "gem tiles " + tiles);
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
