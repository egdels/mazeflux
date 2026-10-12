package de.mazeflux.core.level;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Session 1: acts as the level validator required by the concept.
 * Parses every level file shipped in the shared assets directory and
 * fails with the parser's error message if any file is invalid.
 */
class AssetLevelValidationTest {

    /** Shared assets directory, relative to the core module working directory. */
    private static final Path LEVELS_DIR = Paths.get("..", "assets", "levels");

    /**
     * Minimum walking distance in tiles between the player start and
     * every enemy start. Closer spawns let an enemy reach the player
     * right after the READY countdown, before the player can react.
     */
    static final int MIN_ENEMY_START_DISTANCE = 6;

    @Test
    void allShippedLevelsAreValid() throws IOException {
        LevelParser parser = new LevelParser();
        for (Path file : levelFiles()) {
            String text = readLevel(file);
            assertDoesNotThrow(() -> parser.parse(text),
                    "invalid level file: " + file.getFileName());
        }
    }

    @Test
    void enemiesStartFarEnoughFromThePlayer() throws IOException {
        LevelParser parser = new LevelParser();
        for (Path file : levelFiles()) {
            Level level = parser.parse(readLevel(file));
            int[][] distances = walkingDistances(level.tileMap(), level.playerStart());
            List<GridPosition> starts = level.enemyStarts();
            for (int i = 0; i < starts.size(); i++) {
                GridPosition start = starts.get(i);
                int distance = distances[start.y()][start.x()];
                assertTrue(distance >= MIN_ENEMY_START_DISTANCE,
                        file.getFileName() + ": enemy " + (i + 1) + " starts only "
                                + distance + " tiles from the player (minimum "
                                + MIN_ENEMY_START_DISTANCE + ")");
            }
        }
    }

    private static List<Path> levelFiles() throws IOException {
        assertTrue(Files.isDirectory(LEVELS_DIR),
                "levels directory not found: " + LEVELS_DIR.toAbsolutePath());
        List<Path> levelFiles;
        try (Stream<Path> files = Files.list(LEVELS_DIR)) {
            levelFiles = files
                    .filter(path -> path.getFileName().toString().endsWith(".txt"))
                    .sorted()
                    .collect(Collectors.toList());
        }
        assertFalse(levelFiles.isEmpty(), "no level files found in " + LEVELS_DIR);
        return levelFiles;
    }

    private static String readLevel(Path file) throws IOException {
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }

    /**
     * Breadth-first walking distances from the given tile. Teleports
     * are ignored because enemies never use them.
     */
    private static int[][] walkingDistances(TileMap map, GridPosition from) {
        int[][] distances = new int[map.height()][map.width()];
        for (int[] row : distances) {
            Arrays.fill(row, Integer.MAX_VALUE);
        }
        distances[from.y()][from.x()] = 0;
        Deque<GridPosition> queue = new ArrayDeque<>();
        queue.add(from);
        int[][] offsets = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            GridPosition tile = queue.poll();
            for (int[] offset : offsets) {
                int nx = tile.x() + offset[0];
                int ny = tile.y() + offset[1];
                if (map.isWalkable(nx, ny) && distances[ny][nx] == Integer.MAX_VALUE) {
                    distances[ny][nx] = distances[tile.y()][tile.x()] + 1;
                    queue.add(new GridPosition(nx, ny));
                }
            }
        }
        return distances;
    }
}
