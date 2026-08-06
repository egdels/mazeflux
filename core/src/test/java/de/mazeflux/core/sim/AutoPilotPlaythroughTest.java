package de.mazeflux.core.sim;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.jupiter.api.Test;

import de.mazeflux.core.level.Level;
import de.mazeflux.core.level.LevelParser;

/**
 * Headless counterpart of the desktop solver run: the {@link AutoPilot}
 * must actually play every shipped level to completion under the real
 * game rules (enemies, lives, difficulty curve), proving the levels
 * are not just topologically connected but genuinely winnable. Runs
 * are deterministic; a failed attempt is retried with the next enemy
 * seed, exactly like the watchable desktop solver does.
 */
class AutoPilotPlaythroughTest {

    /** Shared assets directory, relative to the core module working directory. */
    private static final Path LEVELS_DIR = Paths.get("..", "assets", "levels");

    private static final int LEVEL_COUNT = 10;

    /** Attempts (seed and caution variants) per level before failing. */
    private static final int MAX_ATTEMPTS = 500;

    /** Simulated time budget per attempt, in fixed steps (10 minutes). */
    private static final int MAX_STEPS = 10 * 60 * 60;

    @Test
    void autoPilotBeatsEveryShippedLevel() throws IOException {
        LevelParser parser = new LevelParser();
        for (int number = 1; number <= LEVEL_COUNT; number++) {
            Path file = LEVELS_DIR.resolve(String.format("level%02d.txt", number));
            String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            Level level = parser.parse(text);
            long solvedWithSeed = -1;
            for (long seed = 0; seed < MAX_ATTEMPTS; seed++) {
                if (playThrough(level, number, seed)) {
                    solvedWithSeed = seed;
                    break;
                }
            }
            assertTrue(solvedWithSeed >= 0,
                    file.getFileName() + ": auto pilot could not beat the level in "
                            + MAX_ATTEMPTS + " attempts");
        }
    }

    /** @return whether the auto pilot completes the level for the given seed */
    private static boolean playThrough(Level level, int number, long seed) {
        GameSimulation simulation = new GameSimulation(level, seed,
                DifficultySettings.forLevel(number), GameSimulation.MAX_LIVES, 0);
        AutoPilot autoPilot = new AutoPilot(level, seed);
        for (int step = 0; step < MAX_STEPS; step++) {
            if (simulation.state() != GameState.RUNNING) {
                break;
            }
            autoPilot.steer(simulation);
            simulation.step();
        }
        return simulation.state() == GameState.LEVEL_COMPLETE;
    }
}
