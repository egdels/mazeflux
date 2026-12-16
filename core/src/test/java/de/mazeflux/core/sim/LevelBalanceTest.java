package de.mazeflux.core.sim;

import de.mazeflux.core.level.Level;
import de.mazeflux.core.level.LevelParser;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plays levels 1 to 20 (both loops through the ten mazes) with a strong
 * look-ahead player, {@link #RUNS} times each, and prints wins and lives
 * lost. Fails if a level is rarely cleared, costs too many lives, or if
 * the first levels are not clearly gentler than the last ones of the
 * loop. Run with {@code ./gradlew core:balanceTest}; the runs of a level
 * are played in parallel, it takes well under a minute.
 */
@Tag("balance")
class LevelBalanceTest {

    private static final int RUNS = 10;
    private static final int LEVELS = 20;
    /** Most lives the look-ahead player may lose per run on any level. */
    private static final double MAX_LIVES_LOST = 2.5;
    /** Most lives lost per run on average over the first three levels (one new chaser each). */
    private static final double MAX_INTRO_LIVES_LOST = 0.6;
    private static final int MIN_WINS = 8;

    @Test
    void everyLevelCanBeClearedWithoutLosingManyLives() throws Exception {
        StringBuilder failures = new StringBuilder();
        double[] perRun = new double[LEVELS + 1];
        for (int number = 1; number <= LEVELS; number++) {
            Level level = maze((number - 1) % 10 + 1);
            int levelNumber = number;
            List<int[]> results = LongStream.rangeClosed(1, RUNS).parallel()
                    .mapToObj(seed -> play(level, levelNumber, seed))
                    .collect(Collectors.toList());
            int wins = 0;
            int lost = 0;
            for (int[] result : results) {
                wins += result[0];
                lost += result[1];
            }
            perRun[number] = lost / (double) RUNS;
            System.out.printf("level %02d: cleared %d/%d, lives lost per run %.1f%n",
                    number, wins, RUNS, perRun[number]);
            if (perRun[number] > MAX_LIVES_LOST || wins < MIN_WINS) {
                failures.append(number).append(' ');
            }
        }
        double intro = (perRun[1] + perRun[2] + perRun[3]) / 3;
        double late = (perRun[8] + perRun[9] + perRun[10]) / 3;
        System.out.printf("levels 1-3: %.2f lives lost per run, levels 8-10: %.2f%n", intro, late);
        assertTrue(failures.length() == 0, "unbalanced levels: " + failures);
        assertTrue(intro <= MAX_INTRO_LIVES_LOST, "the first levels are too hard: " + intro);
        assertTrue(intro < late, "no rising difficulty: " + intro + " vs " + late);
    }

    /** @return {1 if cleared, lives lost} */
    private static int[] play(Level level, int number, long seed) {
        GameSimulation sim = new GameSimulation(level, seed,
                DifficultySettings.forLevel(number), 99, 0);
        LookaheadPlayer player = new LookaheadPlayer();
        for (int i = 0; i < 120 * 400 && !sim.state().isTerminal(); i++) {
            if (i % 12 == 0 && sim.state() == GameState.RUNNING) {
                Direction d = player.choose(sim);
                if (d != null) {
                    sim.requestDirection(d);
                }
            }
            sim.step();
        }
        return new int[] {sim.state() == GameState.LEVEL_CLEAR ? 1 : 0, 99 - sim.lives()};
    }

    private static Level maze(int number) throws Exception {
        String text = new String(Files.readAllBytes(Paths.get(
                String.format("../assets/levels/level%02d.txt", number))),
                StandardCharsets.UTF_8);
        return new LevelParser().parse(text);
    }
}
