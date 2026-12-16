package de.mazeflux.core.sim;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Map;

import de.mazeflux.core.level.GridPosition;
import de.mazeflux.core.level.TileMap;

/**
 * A simple computer player, used for the balance check and to drive the
 * game in automated trial runs. At each tile it weighs every direction:
 * how close the nearest thing worth eating is when only tiles it can
 * reach before any chaser count, and how far the nearest dangerous
 * chaser is. {@code margin} sets how careful it is: higher values keep
 * more distance and make it a better player.
 */
public final class AutoPlayer {

    private static final int FAR = 1_000;

    private final int margin;
    private GridPosition lastDecisionTile;

    /** @param margin extra tiles of distance the player wants to keep from chasers (0..3) */
    public AutoPlayer(int margin) {
        this.margin = margin;
    }

    /**
     * @return the direction to request now, or null to keep going; meant
     *         to be called once per simulation step
     */
    public Direction decide(GameSimulation sim) {
        if (sim.state() != GameState.RUNNING && sim.state() != GameState.READY) {
            lastDecisionTile = null;
            return null;
        }
        Player player = sim.player();
        GridPosition tile = player.tile();
        float offset = Math.abs(player.x() - tile.x()) + Math.abs(player.y() - tile.y());
        boolean standing = !player.isMoving() && sim.state() == GameState.RUNNING;
        if (!standing && (tile.equals(lastDecisionTile) || offset > 0.3f)) {
            return null;
        }
        lastDecisionTile = tile;
        TileMap map = sim.level().tileMap();
        int[][] danger = dangerField(sim, map);
        Direction current = player.direction();
        if (!standing && current != null && exits(map, tile) <= 2
                && map.isWalkable(tile.x() + current.dx(), tile.y() + current.dy())
                && danger[tile.y()][tile.x()] > 3 + margin) {
            // In a plain corridor: keep going unless a chaser is close.
            return null;
        }
        Direction best = null;
        float bestScore = -Float.MAX_VALUE;
        for (Direction direction : Direction.values()) {
            int nx = tile.x() + direction.dx();
            int ny = tile.y() + direction.dy();
            if (!map.isWalkable(nx, ny)) {
                continue;
            }
            float score = evaluate(sim, map, danger, tile, new GridPosition(nx, ny));
            if (player.direction() != null && direction == player.direction().opposite()) {
                score -= danger[tile.y()][tile.x()] > 4 + margin ? 8f : 0.5f;
            }
            if (score > bestScore) {
                bestScore = score;
                best = direction;
            }
        }
        return best;
    }

    private float evaluate(GameSimulation sim, TileMap map, int[][] danger,
                           GridPosition from, GridPosition first) {
        float careful = search(sim, map, danger, from, first, margin);
        if (careful > -FAR / 2f) {
            return careful;
        }
        // Nothing reachable safely: accept closer chasers rather than wander off.
        return search(sim, map, danger, from, first, -FAR) - 40f;
    }

    private float search(GameSimulation sim, TileMap map, int[][] danger,
                         GridPosition from, GridPosition first, int keep) {
        int[][] own = new int[map.height()][map.width()];
        for (int[] row : own) {
            Arrays.fill(row, FAR);
        }
        ArrayDeque<GridPosition> queue = new ArrayDeque<>();
        own[first.y()][first.x()] = 1;
        queue.add(first);
        int goal = FAR;
        int space = 0;
        Map<GridPosition, GridPosition> teleports = sim.level().teleportLinks();
        while (!queue.isEmpty()) {
            GridPosition tile = queue.remove();
            int d = own[tile.y()][tile.x()];
            if (danger[tile.y()][tile.x()] <= d + keep) {
                continue;
            }
            space++;
            if (goal == FAR && isGoal(sim, tile, d)) {
                goal = d;
            }
            if (space > 60 && goal != FAR) {
                break;
            }
            for (Direction direction : Direction.values()) {
                visit(map, own, queue, tile, tile.x() + direction.dx(),
                        tile.y() + direction.dy(), d, from);
            }
            GridPosition linked = teleports.get(tile);
            if (linked != null) {
                visit(map, own, queue, tile, linked.x(), linked.y(), d, from);
            }
        }
        if (goal == FAR) {
            return -FAR;
        }
        int threat = Math.min(danger[first.y()][first.x()], 10);
        float score = -goal + threat * 1.5f;
        if (danger[first.y()][first.x()] <= 1 + margin) {
            score -= 200f;
        }
        if (space < 8) {
            score -= 60f;
        }
        return score;
    }

    private static void visit(TileMap map, int[][] own, ArrayDeque<GridPosition> queue,
                              GridPosition tile, int x, int y, int d, GridPosition from) {
        if (!map.isWalkable(x, y) || (x == from.x() && y == from.y())) {
            return;
        }
        if (own[y][x] > d + 1) {
            own[y][x] = d + 1;
            queue.add(new GridPosition(x, y));
        }
    }

    private static boolean isGoal(GameSimulation sim, GridPosition tile, int distance) {
        if (sim.dots().contains(tile) || sim.orbs().contains(tile) || tile.equals(sim.gem())) {
            return true;
        }
        for (Enemy enemy : sim.enemies()) {
            if (enemy.isScared() && enemy.tile().equals(tile)
                    && enemy.scaredLeft() * DifficultySettings.PLAYER_SPEED > distance + 2) {
                return true;
            }
        }
        return false;
    }

    /** @return per tile, how many steps the nearest dangerous chaser needs to get there */
    private static int[][] dangerField(GameSimulation sim, TileMap map) {
        int[][] field = new int[map.height()][map.width()];
        for (int[] row : field) {
            Arrays.fill(row, FAR);
        }
        ArrayDeque<GridPosition> queue = new ArrayDeque<>();
        for (Enemy enemy : sim.enemies()) {
            if (!enemy.isDangerous()) {
                continue;
            }
            GridPosition tile = enemy.tile();
            if (map.contains(tile.x(), tile.y())) {
                field[tile.y()][tile.x()] = 0;
                queue.add(tile);
            }
        }
        while (!queue.isEmpty()) {
            GridPosition tile = queue.remove();
            int next = field[tile.y()][tile.x()] + 1;
            for (Direction direction : Direction.values()) {
                int x = tile.x() + direction.dx();
                int y = tile.y() + direction.dy();
                if (map.isWalkable(x, y) && field[y][x] > next) {
                    field[y][x] = next;
                    queue.add(new GridPosition(x, y));
                }
            }
        }
        return field;
    }

    private static int exits(TileMap map, GridPosition tile) {
        int count = 0;
        for (Direction direction : Direction.values()) {
            if (map.isWalkable(tile.x() + direction.dx(), tile.y() + direction.dy())) {
                count++;
            }
        }
        return count;
    }
}
