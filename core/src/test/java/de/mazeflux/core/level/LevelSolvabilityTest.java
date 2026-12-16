package de.mazeflux.core.level;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * Session 5: automated playthrough check for the shipped content.
 * Exactly ten levels must exist and every level must be solvable: all
 * collectibles and energy items are reachable from the player start
 * (teleport links included), every enemy can reach the player start,
 * and each level fits the difficulty progression (1 to 4 enemies).
 */
class LevelSolvabilityTest {

    /** Shared assets directory, relative to the core module working directory. */
    private static final Path LEVELS_DIR = Paths.get("..", "assets", "levels");

    private static final int LEVEL_COUNT = 10;

    @Test
    void exactlyTenSequentiallyNumberedLevelsAreShipped() {
        for (int number = 1; number <= LEVEL_COUNT; number++) {
            Path file = LEVELS_DIR.resolve(String.format("level%02d.txt", number));
            assertTrue(Files.isRegularFile(file),
                    "missing level file: " + file.getFileName());
        }
        Path next = LEVELS_DIR.resolve(String.format("level%02d.txt", LEVEL_COUNT + 1));
        assertFalse(Files.exists(next),
                "unexpected extra level file: " + next.getFileName());
    }

    @Test
    void everyShippedLevelIsSolvable() throws IOException {
        LevelParser parser = new LevelParser();
        for (int number = 1; number <= LEVEL_COUNT; number++) {
            Path file = LEVELS_DIR.resolve(String.format("level%02d.txt", number));
            String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            Level level = parser.parse(text);
            String name = file.getFileName().toString();

            Set<GridPosition> reachable = reachableFrom(level, level.playerStart(), false);
            for (GridPosition collectible : level.collectibles()) {
                assertTrue(reachable.contains(collectible),
                        name + ": collectible not reachable at " + collectible);
            }
            for (GridPosition energy : level.energyItems()) {
                assertTrue(reachable.contains(energy),
                        name + ": energy item not reachable at " + energy);
            }
            // Chasers may pass their pen's gate, the player may not.
            Set<GridPosition> forChasers = reachableFrom(level, level.playerStart(), true);
            for (GridPosition enemyStart : level.enemyStarts()) {
                assertTrue(forChasers.contains(enemyStart),
                        name + ": enemy start not connected at " + enemyStart);
            }

            int enemies = level.enemyStarts().size();
            assertTrue(enemies >= 1 && enemies <= 4,
                    name + ": enemy count out of range: " + enemies);
            assertFalse(level.energyItems().isEmpty(),
                    name + ": level has no energy items");
            int teleports = level.teleportLinks().size();
            assertTrue(teleports == 0 || teleports == 2,
                    name + ": teleports must come as one pair");
        }
    }

    @Test
    void laterLevelsDoNotHaveFewerEnemies() throws IOException {
        LevelParser parser = new LevelParser();
        int previous = 0;
        for (int number = 1; number <= LEVEL_COUNT; number++) {
            Path file = LEVELS_DIR.resolve(String.format("level%02d.txt", number));
            String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            int enemies = parser.parse(text).enemyStarts().size();
            assertTrue(enemies >= previous,
                    file.getFileName() + ": enemy count dropped from "
                            + previous + " to " + enemies);
            previous = enemies;
        }
        assertEquals(4, previous, "the final level must use all four enemy types");
    }

    /** Flood fill over walkable tiles, following teleport links. */
    private static Set<GridPosition> reachableFrom(Level level, GridPosition start,
                                                  boolean chaser) {
        Set<GridPosition> visited = new HashSet<>();
        Deque<GridPosition> queue = new ArrayDeque<>();
        queue.add(start);
        visited.add(start);
        int[][] steps = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            GridPosition current = queue.remove();
            GridPosition linked = level.teleportLinks().get(current);
            if (linked != null && visited.add(linked)) {
                queue.add(linked);
            }
            for (int[] step : steps) {
                int nx = current.x() + step[0];
                int ny = current.y() + step[1];
                GridPosition next = new GridPosition(nx, ny);
                boolean open = chaser ? level.tileMap().isPassableForEnemy(nx, ny)
                        : level.tileMap().isWalkable(nx, ny);
                if (open && visited.add(next)) {
                    queue.add(next);
                }
            }
        }
        return visited;
    }
}
