package de.mazeflux.core.level;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The variants of a maze in the later loops through the ten mazes, so a
 * maze played again does not look and play exactly the same:
 *
 * <ul>
 * <li>in every second loop (levels 11-20, 31-40, ...) the maze is
 *     flipped top to bottom ({@link #flippedVertically(Level)}); the pen
 *     keeps its gate at the top;</li>
 * <li>from the third loop on (level 21 and later) only two of the energy
 *     orbs are left, the nearest to the start and the farthest ({@link #withTwoOrbs(Level)}).</li>
 * </ul>
 *
 * <p>The chasers change per loop as well, see
 * {@code de.mazeflux.core.sim.DifficultySettings}.
 */
public final class LevelVariants {

    /** Number of mazes in one loop. */
    public static final int LOOP_LENGTH = 10;
    /** Walking distance the player's start keeps from the first chaser start in a flipped maze. */
    static final int MIN_START_DISTANCE = 8;

    private LevelVariants() {
    }

    /**
     * @param maze        the maze as parsed from its file
     * @param levelNumber the 1-based level it is played in
     * @return the maze as played in that level
     */
    public static Level forLevel(Level maze, int levelNumber) {
        int loop = (Math.max(levelNumber, 1) - 1) / LOOP_LENGTH + 1;
        Level result = maze;
        if (loop % 2 == 0) {
            result = flippedVertically(result);
        }
        if (loop >= 3) {
            result = withTwoOrbs(result);
        }
        return result;
    }

    /**
     * Flips the maze top to bottom. The chasers' pen is moved to its
     * mirrored place but not turned over, so its gate stays at the top;
     * a chaser start right above the gate stays right above it. The
     * player keeps its start row as far as the flipped corridors allow
     * (same column, the nearest open tile at least
     * {@link #MIN_START_DISTANCE} steps from the first chaser start), so
     * it does not start right next to the pen. Whatever lay on a moved
     * start swaps places with it.
     */
    public static Level flippedVertically(Level level) {
        TileMap map = level.tileMap();
        int width = map.width();
        int height = map.height();
        int[] box = penBox(map);
        TileType[][] tiles = new TileType[height][width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                GridPosition to = flip(new GridPosition(x, y), height, box);
                tiles[to.y()][to.x()] = map.tileAt(x, y);
            }
        }
        Map<GridPosition, GridPosition> moved = new HashMap<>();
        if (box != null) {
            // The start above the gate would end up below the pen: swap it
            // with the tile above the gate in the new place.
            int gateX = box[4];
            int newTop = height - 1 - box[3];
            int newBottom = height - 1 - box[1];
            GridPosition below = new GridPosition(gateX, newBottom + 1);
            GridPosition above = new GridPosition(gateX, newTop - 1);
            if (map.contains(below.x(), below.y()) && map.contains(above.x(), above.y())
                    && tiles[below.y()][below.x()].isWalkable()
                    && tiles[above.y()][above.x()].isWalkable()) {
                moved.put(below, above);
                moved.put(above, below);
            }
        }
        GridPosition flippedPlayer = place(level.playerStart(), height, box, moved);
        GridPosition firstEnemy = level.enemyStarts().isEmpty() ? null
                : place(level.enemyStarts().get(0), height, box, moved);
        Set<GridPosition> orbSpots = new HashSet<>();
        for (GridPosition orb : level.energyItems()) {
            orbSpots.add(place(orb, height, box, moved));
        }
        GridPosition playerStart = playerStartNear(tiles, level.playerStart(), firstEnemy, box,
                moved, orbSpots);
        if (playerStart != null && !playerStart.equals(flippedPlayer)) {
            moved.put(flippedPlayer, playerStart);
            moved.put(playerStart, flippedPlayer);
        }
        playerStart = place(level.playerStart(), height, box, moved);
        List<GridPosition> enemyStarts = new ArrayList<>();
        for (GridPosition start : level.enemyStarts()) {
            enemyStarts.add(place(start, height, box, moved));
        }
        Set<GridPosition> collectibles = new HashSet<>();
        for (GridPosition dot : level.collectibles()) {
            collectibles.add(place(dot, height, box, moved));
        }
        Set<GridPosition> energyItems = new HashSet<>();
        for (GridPosition orb : level.energyItems()) {
            energyItems.add(place(orb, height, box, moved));
        }
        Map<GridPosition, GridPosition> links = new HashMap<>();
        for (Map.Entry<GridPosition, GridPosition> link : level.teleportLinks().entrySet()) {
            links.put(flip(link.getKey(), height, box), flip(link.getValue(), height, box));
        }
        return new Level(new TileMap(tiles), playerStart, enemyStarts,
                collectibles, energyItems, links);
    }

    /**
     * Keeps two energy orbs of a maze with more: the one nearest to the
     * player's start, so there is a way to fight back where the round
     * begins, and the one farthest from it. The other orbs' tiles hold
     * normal dots instead.
     */
    public static Level withTwoOrbs(Level level) {
        if (level.energyItems().size() <= 2) {
            return level;
        }
        GridPosition start = level.playerStart();
        List<GridPosition> orbs = new ArrayList<>(level.energyItems());
        orbs.sort((a, b) -> {
            int da = Math.abs(a.x() - start.x()) + Math.abs(a.y() - start.y());
            int db = Math.abs(b.x() - start.x()) + Math.abs(b.y() - start.y());
            if (da != db) {
                return Integer.compare(da, db);
            }
            return a.y() != b.y() ? Integer.compare(a.y(), b.y()) : Integer.compare(a.x(), b.x());
        });
        Set<GridPosition> kept = new HashSet<>();
        kept.add(orbs.get(0));
        kept.add(orbs.get(orbs.size() - 1));
        Set<GridPosition> dots = new HashSet<>(level.collectibles());
        for (GridPosition orb : orbs) {
            if (!kept.contains(orb)) {
                dots.add(orb);
            }
        }
        return new Level(level.tileMap(), level.playerStart(),
                new ArrayList<>(level.enemyStarts()), dots,
                kept, new HashMap<>(level.teleportLinks()));
    }

    /**
     * @return the open tile in the wanted start's column nearest to its row
     *         that lies outside the pen box, is no teleport, holds no orb,
     *         is not moved already and is at least {@link #MIN_START_DISTANCE} steps
     *         from the first chaser start; null if there is none
     */
    private static GridPosition playerStartNear(TileType[][] tiles, GridPosition wanted,
                                                GridPosition firstEnemy, int[] box,
                                                Map<GridPosition, GridPosition> moved,
                                                Set<GridPosition> orbs) {
        int height = tiles.length;
        int width = tiles[0].length;
        int[][] distance = new int[height][width];
        for (int[] row : distance) {
            Arrays.fill(row, Integer.MAX_VALUE);
        }
        if (firstEnemy != null) {
            ArrayDeque<GridPosition> queue = new ArrayDeque<>();
            distance[firstEnemy.y()][firstEnemy.x()] = 0;
            queue.add(firstEnemy);
            int[][] steps = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            while (!queue.isEmpty()) {
                GridPosition tile = queue.remove();
                for (int[] step : steps) {
                    int nx = Math.floorMod(tile.x() + step[0], width);
                    int ny = tile.y() + step[1];
                    if (ny >= 0 && ny < height && tiles[ny][nx].isWalkable()
                            && distance[ny][nx] == Integer.MAX_VALUE) {
                        distance[ny][nx] = distance[tile.y()][tile.x()] + 1;
                        queue.add(new GridPosition(nx, ny));
                    }
                }
            }
        }
        int x = wanted.x();
        for (int offset = 0; offset < height; offset++) {
            for (int y : new int[] {wanted.y() + offset, wanted.y() - offset}) {
                if (y < 0 || y >= height || tiles[y][x] != TileType.FLOOR) {
                    continue;
                }
                GridPosition tile = new GridPosition(x, y);
                boolean inBox = box != null && x >= box[0] && x <= box[2]
                        && y >= box[1] && y <= box[3];
                if (inBox || moved.containsKey(tile) || orbs.contains(tile)
                        || (firstEnemy != null && distance[y][x] < MIN_START_DISTANCE)) {
                    continue;
                }
                return tile;
            }
        }
        return null;
    }

    private static GridPosition place(GridPosition original, int height, int[] box,
                                      Map<GridPosition, GridPosition> moved) {
        GridPosition flipped = flip(original, height, box);
        GridPosition swapped = moved.get(flipped);
        return swapped != null ? swapped : flipped;
    }

    /** Mirrors a tile top to bottom; tiles of the pen box keep their order inside the box. */
    private static GridPosition flip(GridPosition p, int height, int[] box) {
        if (box != null && p.x() >= box[0] && p.x() <= box[2]
                && p.y() >= box[1] && p.y() <= box[3]) {
            int newTop = height - 1 - box[3];
            return new GridPosition(p.x(), newTop + (p.y() - box[1]));
        }
        return new GridPosition(p.x(), height - 1 - p.y());
    }

    /**
     * @return the pen's box including its walls as {left, top, right,
     *         bottom, gateX}, or null without a closed pen below a gate
     */
    private static int[] penBox(TileMap map) {
        for (int y = 0; y < map.height(); y++) {
            for (int x = 0; x < map.width(); x++) {
                if (map.tileAt(x, y) == TileType.GATE) {
                    return penBelow(map, x, y);
                }
            }
        }
        return null;
    }

    private static int[] penBelow(TileMap map, int gateX, int gateY) {
        if (!map.isWalkable(gateX, gateY + 1)) {
            return null;
        }
        int left = gateX;
        int right = gateX;
        int bottom = gateY + 1;
        Set<GridPosition> seen = new HashSet<>();
        ArrayDeque<GridPosition> queue = new ArrayDeque<>();
        GridPosition first = new GridPosition(gateX, gateY + 1);
        seen.add(first);
        queue.add(first);
        int[][] steps = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            GridPosition tile = queue.remove();
            left = Math.min(left, tile.x());
            right = Math.max(right, tile.x());
            bottom = Math.max(bottom, tile.y());
            for (int[] step : steps) {
                GridPosition next = new GridPosition(tile.x() + step[0], tile.y() + step[1]);
                if (map.isWalkable(next.x(), next.y()) && seen.add(next)) {
                    queue.add(next);
                }
            }
            if (seen.size() > 40 || tile.y() < gateY) {
                // Not a closed pen: the gate leads into the open maze.
                return null;
            }
        }
        return new int[] {left - 1, gateY, right + 1, bottom + 1, gateX};
    }
}
