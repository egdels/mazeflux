package de.mazeflux.core.sim;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import de.mazeflux.core.level.Level;
import de.mazeflux.core.level.LevelParser;

/**
 * Balance check of the shipped levels under the real game rules
 * (three lives, per-level difficulty), played by the
 * {@link LookaheadPlayer}:
 *
 * <ul>
 * <li>playable: a skilled player (1 s lookahead) wins every level in
 * the large majority of runs;</li>
 * <li>rising difficulty: the lives a weaker player (0.5 s lookahead)
 * loses grow with the level number. Single neighboring levels may
 * swap places within the measurement noise, so the trend is checked
 * with a rank correlation and between the first and the second half.</li>
 * </ul>
 *
 * Takes several minutes and is therefore excluded from the regular
 * test run; run it with {@code ./gradlew :core:balanceTest}.
 */
@Tag("balance")
class LevelBalanceTest {

    private static final Path LEVELS_DIR = Paths.get("..", "assets", "levels");
    private static final int LEVEL_COUNT = 10;

    /** Lookahead of the skilled player: one second. */
    static final int SKILLED_HORIZON = 60;
    /** Lookahead of the weaker player: half a second. */
    static final int WEAK_HORIZON = 30;
    static final int ROLLOUTS = 8;

    static final int SKILLED_RUNS = 20;
    static final int WEAK_RUNS = 40;

    /** Minimum win rate of the skilled player on every level. */
    static final double MIN_SKILLED_WIN_RATE = 0.8;
    /** Minimum Spearman rank correlation between level number and lives lost. */
    static final double MIN_RANK_CORRELATION = 0.7;

    /** Simulated time budget per run in fixed steps (10 minutes). */
    private static final int MAX_STEPS = 10 * 60 * 60;

    @Test
    void everyLevelIsPlayableAndDifficultyRises() throws Exception {
        List<Level> levels = loadLevels();
        int threads = Math.max(1, Runtime.getRuntime().availableProcessors());
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            double[] skilledWins = new double[LEVEL_COUNT];
            double[] weakLivesLost = new double[LEVEL_COUNT];
            for (int i = 0; i < LEVEL_COUNT; i++) {
                skilledWins[i] = average(pool, levels.get(i), i + 1,
                        SKILLED_HORIZON, SKILLED_RUNS, true);
                weakLivesLost[i] = average(pool, levels.get(i), i + 1,
                        WEAK_HORIZON, WEAK_RUNS, false);
            }
            StringBuilder report = new StringBuilder("level  skilled win%  weak lives lost\n");
            for (int i = 0; i < LEVEL_COUNT; i++) {
                report.append(String.format("%5d  %12.0f  %15.2f%n", i + 1,
                        100 * skilledWins[i], weakLivesLost[i]));
            }
            double correlation = spearman(weakLivesLost);
            report.append(String.format("rank correlation: %.2f%n", correlation));
            System.out.print(report);

            for (int i = 0; i < LEVEL_COUNT; i++) {
                assertTrue(skilledWins[i] >= MIN_SKILLED_WIN_RATE,
                        "level " + (i + 1) + " is too hard for a skilled player\n" + report);
            }
            assertTrue(correlation >= MIN_RANK_CORRELATION,
                    "difficulty does not rise with the level number\n" + report);
            assertTrue(mean(weakLivesLost, 5, 10) > mean(weakLivesLost, 0, 5),
                    "the second half is not harder than the first\n" + report);
        } finally {
            pool.shutdownNow();
        }
    }

    /** @return win rate (wins) or average lives lost (!wins) over the given runs */
    private static double average(ExecutorService pool, Level level, int number, int horizon,
            int runs, boolean wins) throws Exception {
        List<Future<int[]>> results = new ArrayList<>();
        for (int run = 0; run < runs; run++) {
            long seed = run;
            results.add(pool.submit(() -> play(level, number, horizon, seed)));
        }
        double sum = 0;
        for (Future<int[]> result : results) {
            sum += wins ? result.get()[0] : result.get()[1];
        }
        return sum / runs;
    }

    /** @return {1 if won else 0, lives lost} */
    private static int[] play(Level level, int number, int horizon, long seed) {
        GameSimulation simulation = new GameSimulation(level, seed,
                DifficultySettings.forLevel(number), GameSimulation.STARTING_LIVES, 0);
        LookaheadPlayer player = new LookaheadPlayer(level, horizon, ROLLOUTS, seed * 31 + 7);
        int livesLost = 0;
        for (int step = 0; step < MAX_STEPS && simulation.state().isActive(); step++) {
            player.steer(simulation);
            int lives = simulation.lives();
            simulation.step();
            if (simulation.lives() < lives) {
                livesLost++;
            }
        }
        boolean won = simulation.state() == GameState.LEVEL_COMPLETE;
        return new int[] {won ? 1 : 0, Math.min(GameSimulation.STARTING_LIVES, livesLost)};
    }

    /** Spearman rank correlation between the level number and the given values. */
    static double spearman(double[] values) {
        int n = values.length;
        double[] ranks = new double[n];
        for (int i = 0; i < n; i++) {
            int less = 0;
            int equal = 0;
            for (int j = 0; j < n; j++) {
                if (values[j] < values[i]) {
                    less++;
                } else if (values[j] == values[i]) {
                    equal++;
                }
            }
            ranks[i] = less + (equal + 1) / 2.0;
        }
        double meanRank = (n + 1) / 2.0;
        double covariance = 0;
        double varianceLevels = 0;
        double varianceValues = 0;
        for (int i = 0; i < n; i++) {
            double a = i + 1 - meanRank;
            double b = ranks[i] - meanRank;
            covariance += a * b;
            varianceLevels += a * a;
            varianceValues += b * b;
        }
        return varianceValues == 0 ? 0 : covariance / Math.sqrt(varianceLevels * varianceValues);
    }

    private static double mean(double[] values, int from, int to) {
        double sum = 0;
        for (int i = from; i < to; i++) {
            sum += values[i];
        }
        return sum / (to - from);
    }

    private static List<Level> loadLevels() throws IOException {
        LevelParser parser = new LevelParser();
        List<Level> levels = new ArrayList<>();
        for (int number = 1; number <= LEVEL_COUNT; number++) {
            Path file = LEVELS_DIR.resolve(String.format("level%02d.txt", number));
            levels.add(parser.parse(new String(Files.readAllBytes(file), StandardCharsets.UTF_8)));
        }
        return levels;
    }
}
