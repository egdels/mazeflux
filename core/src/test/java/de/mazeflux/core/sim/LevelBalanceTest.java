package de.mazeflux.core.sim;

import de.mazeflux.core.level.Level;
import de.mazeflux.core.level.LevelParser;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plays every shipped maze with a strong look-ahead player and prints wins
 * and lives lost. Run with {@code ./gradlew core:balanceTest}; it takes
 * about half a minute.
 */
@Tag("balance")
class LevelBalanceTest {

    private static final int RUNS = 6;

    @Test
    void everyMazeCanBeClearedWithoutLosingManyLives() throws Exception {
        StringBuilder failures = new StringBuilder();
        for (int number = 1; number <= 10; number++) {
            String text = new String(Files.readAllBytes(Paths.get(
                    String.format("../assets/levels/level%02d.txt", number))),
                    StandardCharsets.UTF_8);
            Level level = new LevelParser().parse(text);
            int wins = 0;
            int lost = 0;
            for (long seed = 1; seed <= RUNS; seed++) {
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
                if (sim.state() == GameState.LEVEL_CLEAR) {
                    wins++;
                }
                lost += 99 - sim.lives();
            }
            double perRun = lost / (double) RUNS;
            System.out.printf("level %02d: cleared %d/%d, lives lost per run %.1f%n",
                    number, wins, RUNS, perRun);
            // The look-ahead player sometimes wanders without finding the
            // last dots; losing many lives is what would mean a bad maze.
            if (perRun > 4.0 || wins < 2) {
                failures.append(number).append(' ');
            }
        }
        assertTrue(failures.length() == 0, "unbalanced mazes: " + failures);
    }
}
