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
 * Acts as the level validator required by the concept.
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

    /**
     * Maximum depth of a dead-end branch in tiles. Deeper dead ends
     * (especially with an energy item at their end) are death traps in
     * a chase game: once an enemy follows the player in, there is no
     * way out.
     */
    static final int MAX_DEAD_END_DEPTH = 2;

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

    @Test
    void noLevelHasDeepDeadEnds() throws IOException {
        LevelParser parser = new LevelParser();
        for (Path file : levelFiles()) {
            Level level = parser.parse(readLevel(file));
            int depth = maxDeadEndDepth(level);
            assertTrue(depth <= MAX_DEAD_END_DEPTH,
                    file.getFileName() + ": dead end of depth " + depth
                            + " (maximum " + MAX_DEAD_END_DEPTH + ")");
        }
    }

    /**
     * Longest corridor from one junction (three or more exits) to the
     * next, in steps. Longer runs without a way out let a chaser that
     * cuts the player off spring the trap too early.
     */
    static final int MAX_CORRIDOR_STEPS = 7;

    @Test
    void noCorridorRunsLongWithoutAJunction() throws IOException {
        LevelParser parser = new LevelParser();
        for (Path file : levelFiles()) {
            Level level = parser.parse(readLevel(file));
            int longest = longestCorridor(level);
            assertTrue(longest <= MAX_CORRIDOR_STEPS,
                    file.getFileName() + ": corridor of " + longest + " steps without a junction");
        }
    }

    @Test
    void theMazesDoNotAllShareOneTemplate() throws IOException {
        LevelParser parser = new LevelParser();
        java.util.Set<GridPosition> gates = new java.util.HashSet<>();
        java.util.Set<Integer> tunnelRows = new java.util.HashSet<>();
        java.util.Set<GridPosition> playerStarts = new java.util.HashSet<>();
        java.util.Set<java.util.Set<GridPosition>> orbLayouts = new java.util.HashSet<>();
        for (Path file : levelFiles()) {
            Level level = parser.parse(readLevel(file));
            TileMap map = level.tileMap();
            for (int y = 0; y < map.height(); y++) {
                for (int x = 0; x < map.width(); x++) {
                    if (map.tileAt(x, y) == TileType.GATE) {
                        gates.add(new GridPosition(x, y));
                    }
                }
            }
            for (GridPosition end : level.teleportLinks().keySet()) {
                tunnelRows.add(end.y());
            }
            playerStarts.add(level.playerStart());
            orbLayouts.add(new java.util.HashSet<>(level.energyItems()));
        }
        assertTrue(gates.size() >= 4, "pen positions: " + gates);
        assertTrue(tunnelRows.size() >= 5, "tunnel rows: " + tunnelRows);
        assertTrue(playerStarts.size() >= 3, "player starts: " + playerStarts);
        assertTrue(orbLayouts.size() >= 8, "orb layouts: " + orbLayouts.size());
    }

    /** @return the most steps between two junctions along a corridor (tunnels included) */
    static int longestCorridor(Level level) {
        TileMap map = level.tileMap();
        int longest = 0;
        for (int y = 0; y < map.height(); y++) {
            for (int x = 0; x < map.width(); x++) {
                GridPosition start = new GridPosition(x, y);
                if (!map.isWalkable(x, y) || exits(level, start).size() < 3) {
                    continue;
                }
                for (GridPosition first : exits(level, start)) {
                    GridPosition previous = start;
                    GridPosition current = first;
                    int steps = 1;
                    while (exits(level, current).size() == 2 && !current.equals(start)
                            && steps < 100) {
                        List<GridPosition> next = exits(level, current);
                        GridPosition step = next.get(0).equals(previous) ? next.get(1) : next.get(0);
                        previous = current;
                        current = step;
                        steps++;
                    }
                    longest = Math.max(longest, steps);
                }
            }
        }
        return longest;
    }

    private static List<GridPosition> exits(Level level, GridPosition tile) {
        TileMap map = level.tileMap();
        List<GridPosition> result = new java.util.ArrayList<>(5);
        for (int[] offset : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            int x = tile.x() + offset[0];
            int y = tile.y() + offset[1];
            if (map.isWalkable(x, y)) {
                result.add(new GridPosition(x, y));
            }
        }
        GridPosition linked = level.teleportLinks().get(tile);
        if (linked != null) {
            result.add(linked);
        }
        return result;
    }

    /**
     * Repeatedly removes tiles with at most one remaining neighbor
     * (teleport links count as neighbors); the number of rounds until
     * nothing is removed anymore is the depth of the deepest dead end.
     */
    static int maxDeadEndDepth(Level level) {
        TileMap map = level.tileMap();
        java.util.Set<GridPosition> alive = new java.util.HashSet<>();
        // Only the player's maze counts; the chasers' pen is closed by its gate.
        int[][] reach = walkingDistances(map, level.playerStart());
        for (int y = 0; y < map.height(); y++) {
            for (int x = 0; x < map.width(); x++) {
                if (map.isWalkable(x, y) && reach[y][x] != Integer.MAX_VALUE) {
                    alive.add(new GridPosition(x, y));
                }
            }
        }
        int rounds = 0;
        while (true) {
            List<GridPosition> dead = new java.util.ArrayList<>();
            for (GridPosition tile : alive) {
                int neighbors = 0;
                for (int[] offset : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    if (alive.contains(new GridPosition(tile.x() + offset[0],
                            tile.y() + offset[1]))) {
                        neighbors++;
                    }
                }
                GridPosition linked = level.teleportLinks().get(tile);
                if (linked != null && alive.contains(linked)) {
                    neighbors++;
                }
                if (neighbors <= 1) {
                    dead.add(tile);
                }
            }
            if (dead.isEmpty()) {
                return rounds;
            }
            alive.removeAll(dead);
            rounds++;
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
