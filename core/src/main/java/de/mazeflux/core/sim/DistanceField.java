package de.mazeflux.core.sim;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

import de.mazeflux.core.level.GridPosition;
import de.mazeflux.core.level.TileMap;

/**
 * Breadth-first search distance field over the walkable tiles of a
 * {@link TileMap}. Enemies use it to pick, at each intersection, the
 * neighbor tile closest to (or farthest from) their current target.
 */
final class DistanceField {

    /** Distance value for tiles that cannot be reached from the target. */
    static final int UNREACHABLE = Integer.MAX_VALUE;

    private DistanceField() {
    }

    /**
     * Computes the walking distance in tiles from every walkable tile
     * to the given target. If the target is outside the map or not
     * walkable, all distances are {@link #UNREACHABLE}.
     *
     * @return distances indexed as {@code [y][x]}
     */
    static int[][] fromTarget(TileMap map, GridPosition target) {
        int[][] distances = new int[map.height()][map.width()];
        for (int[] row : distances) {
            Arrays.fill(row, UNREACHABLE);
        }
        if (!map.isWalkable(target.x(), target.y())) {
            return distances;
        }
        Deque<GridPosition> queue = new ArrayDeque<>();
        distances[target.y()][target.x()] = 0;
        queue.add(target);
        while (!queue.isEmpty()) {
            GridPosition tile = queue.poll();
            int next = distances[tile.y()][tile.x()] + 1;
            for (Direction direction : Direction.values()) {
                int nx = tile.x() + direction.dx();
                int ny = tile.y() + direction.dy();
                if (map.isWalkable(nx, ny) && distances[ny][nx] == UNREACHABLE) {
                    distances[ny][nx] = next;
                    queue.add(new GridPosition(nx, ny));
                }
            }
        }
        return distances;
    }
}
