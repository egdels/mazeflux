package de.mazeflux.core.sim;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import de.mazeflux.core.level.GridPosition;
import de.mazeflux.core.level.TileMap;

/**
 * One enemy. Enemies move smoothly between tile centers like the
 * player, but pick their direction automatically at every tile center:
 * among the walkable neighbors (excluding an immediate reversal) they
 * choose the one with the smallest BFS distance to their current
 * target tile. Ties are broken by the fixed order UP, DOWN, LEFT,
 * RIGHT, keeping the behavior fully deterministic.
 *
 * The target depends on the {@link EnemyType} and {@link EnemyState};
 * while {@code VULNERABLE} the enemy flees by maximizing the distance
 * to the player instead. Immediate reversals are only performed on
 * state changes (mode switch, becoming vulnerable).
 */
public final class EnemyActor {

    /** Movement speed while scattering or chasing, in tiles per second. */
    public static final float NORMAL_SPEED = 3.5f;

    /** Movement speed while vulnerable, in tiles per second. */
    public static final float VULNERABLE_SPEED = 2.2f;

    /** Movement speed while returning to the start tile, in tiles per second. */
    public static final float RETURN_SPEED = 6f;

    /** How many tiles the predictor aims ahead of the player. */
    public static final int PREDICTION_TILES = 4;

    /** Vulnerability duration after an energy item, in seconds. */
    public static final float VULNERABLE_SECONDS = 6f;

    /** Waiting time on the start tile after being defeated, in seconds. */
    public static final float RESPAWN_SECONDS = 2f;

    private static final float EPSILON = 1e-4f;

    private final EnemyType type;
    private final GridPosition start;
    private final GridPosition scatterTarget;
    private final Random random;
    private final DifficultySettings settings;

    private float x;
    private float y;
    /** Position before the last step, for render interpolation. */
    private float previousX;
    private float previousY;
    private Direction currentDirection;
    private EnemyState state;
    private float stateTimer;
    private boolean reversalPending;
    private GridPosition wanderTarget;

    EnemyActor(EnemyType type, GridPosition start, GridPosition scatterTarget,
               Random random, EnemyState initialState) {
        this(type, start, scatterTarget, random, initialState,
                DifficultySettings.defaults());
    }

    EnemyActor(EnemyType type, GridPosition start, GridPosition scatterTarget,
               Random random, EnemyState initialState, DifficultySettings settings) {
        this.type = type;
        this.start = start;
        this.scatterTarget = scatterTarget;
        this.random = random;
        this.settings = settings;
        this.state = initialState;
        this.x = start.x();
        this.y = start.y();
        this.previousX = x;
        this.previousY = y;
    }

    public EnemyType type() {
        return type;
    }

    public EnemyState state() {
        return state;
    }

    /** @return continuous x position in tile units */
    public float x() {
        return x;
    }

    /** @return continuous y position in tile units */
    public float y() {
        return y;
    }

    /**
     * @param alpha progress into the next fixed step (0..1)
     * @return x position interpolated between the last two steps
     */
    public float renderX(float alpha) {
        return previousX + (x - previousX) * alpha;
    }

    /**
     * @param alpha progress into the next fixed step (0..1)
     * @return y position interpolated between the last two steps
     */
    public float renderY(float alpha) {
        return previousY + (y - previousY) * alpha;
    }

    /** @return the tile whose center is closest to the enemy */
    public GridPosition tile() {
        return new GridPosition(Math.round(x), Math.round(y));
    }

    /** @return the start tile this enemy spawns on and returns to */
    public GridPosition start() {
        return start;
    }

    /** @return the direction the enemy is currently moving in, or null when standing */
    public Direction currentDirection() {
        return currentDirection;
    }

    /**
     * @return remaining seconds of the current vulnerability, or 0 when
     *         the enemy is not vulnerable (used for the warning flash
     *         in the renderer shortly before the effect ends)
     */
    public float vulnerableSecondsLeft() {
        return state == EnemyState.VULNERABLE ? Math.max(stateTimer, 0f) : 0f;
    }

    /**
     * Makes the enemy vulnerable for the configured duration. Has
     * no effect while returning or respawning. The vulnerability timer
     * restarts when another energy item is collected in the meantime.
     */
    void makeVulnerable() {
        if (state.isDangerous() || state == EnemyState.VULNERABLE) {
            if (state != EnemyState.VULNERABLE) {
                reversalPending = currentDirection != null;
            }
            state = EnemyState.VULNERABLE;
            stateTimer = settings.vulnerableSeconds();
        }
    }

    /** Defeated by the player: races back to the start tile. */
    void defeat() {
        state = EnemyState.RETURNING;
        currentDirection = null;
        reversalPending = false;
    }

    /** Switches between the global SCATTER and CHASE modes. */
    void applyMode(EnemyState mode) {
        if (state.isDangerous() && state != mode) {
            state = mode;
            reversalPending = currentDirection != null;
        }
    }

    /** Resets the enemy onto its start tile, e.g. after a lost life. */
    void resetToStart(EnemyState mode) {
        x = start.x();
        y = start.y();
        previousX = x;
        previousY = y;
        currentDirection = null;
        reversalPending = false;
        wanderTarget = null;
        state = mode;
        stateTimer = 0f;
    }

    /**
     * Advances the enemy by one fixed simulation step.
     *
     * @param map             static level geometry
     * @param stepSeconds     fixed step length
     * @param globalMode      current global mode (SCATTER or CHASE)
     * @param playerTile      tile the player currently occupies
     * @param playerDirection direction the player moves in, may be null
     * @param referenceTile   tile of the reference enemy (for the interceptor)
     */
    void step(TileMap map, float stepSeconds, EnemyState globalMode,
              GridPosition playerTile, Direction playerDirection,
              GridPosition referenceTile) {
        previousX = x;
        previousY = y;
        if (state == EnemyState.RESPAWNING) {
            stateTimer -= stepSeconds;
            if (stateTimer <= 0f) {
                state = globalMode;
                stateTimer = 0f;
            }
            return;
        }
        if (state == EnemyState.VULNERABLE) {
            stateTimer -= stepSeconds;
            if (stateTimer <= 0f) {
                state = globalMode;
                stateTimer = 0f;
            }
        }
        if (reversalPending) {
            if (currentDirection != null) {
                currentDirection = currentDirection.opposite();
            }
            reversalPending = false;
        }
        float remaining = speed() * stepSeconds;
        while (remaining > EPSILON) {
            if (currentDirection == null || isAtTileCenter()) {
                snapToTileCenter();
                if (state == EnemyState.RETURNING && tile().equals(start)) {
                    state = EnemyState.RESPAWNING;
                    stateTimer = settings.respawnSeconds();
                    currentDirection = null;
                    return;
                }
                currentDirection = chooseDirection(map, playerTile, playerDirection, referenceTile);
                if (currentDirection == null) {
                    return;
                }
            }
            float move = Math.min(remaining, distanceToNextCenter());
            x += currentDirection.dx() * move;
            y += currentDirection.dy() * move;
            remaining -= move;
            if (isAtTileCenter()) {
                snapToTileCenter();
            }
        }
    }

    private float speed() {
        switch (state) {
            case VULNERABLE:
                return settings.vulnerableEnemySpeed();
            case RETURNING:
                return RETURN_SPEED;
            default:
                return settings.enemySpeed();
        }
    }

    private Direction chooseDirection(TileMap map, GridPosition playerTile,
                                      Direction playerDirection, GridPosition referenceTile) {
        GridPosition tile = tile();
        GridPosition target = currentTarget(map, tile, playerTile, playerDirection, referenceTile);
        int[][] distances = DistanceField.fromTarget(map, target);
        boolean flee = state == EnemyState.VULNERABLE;
        Direction reverse = currentDirection == null ? null : currentDirection.opposite();
        Direction best = null;
        long bestScore = flee ? Long.MIN_VALUE : Long.MAX_VALUE;
        for (Direction direction : Direction.values()) {
            if (direction == reverse) {
                continue;
            }
            int nx = tile.x() + direction.dx();
            int ny = tile.y() + direction.dy();
            if (!map.isWalkable(nx, ny)) {
                continue;
            }
            long score = distances[ny][nx] == DistanceField.UNREACHABLE
                    ? (flee ? Long.MIN_VALUE + 1 : Long.MAX_VALUE - 1)
                    : distances[ny][nx];
            if (best == null || (flee ? score > bestScore : score < bestScore)) {
                best = direction;
                bestScore = score;
            }
        }
        if (best == null && reverse != null
                && map.isWalkable(tile.x() + reverse.dx(), tile.y() + reverse.dy())) {
            return reverse;
        }
        return best;
    }

    private GridPosition currentTarget(TileMap map, GridPosition tile, GridPosition playerTile,
                                       Direction playerDirection, GridPosition referenceTile) {
        if (state == EnemyState.RETURNING) {
            return start;
        }
        if (state == EnemyState.VULNERABLE) {
            return playerTile;
        }
        if (state == EnemyState.SCATTER) {
            return scatterTarget;
        }
        switch (type) {
            case HUNTER:
                return playerTile;
            case PREDICTOR:
                return walkableOr(map, new GridPosition(
                        playerTile.x() + PREDICTION_TILES * dx(playerDirection),
                        playerTile.y() + PREDICTION_TILES * dy(playerDirection)), playerTile);
            case INTERCEPTOR:
                return walkableOr(map, new GridPosition(
                        2 * playerTile.x() - referenceTile.x(),
                        2 * playerTile.y() - referenceTile.y()), playerTile);
            default:
                if (wanderTarget == null || tile.equals(wanderTarget)) {
                    wanderTarget = pickWanderTarget(map, tile);
                }
                return wanderTarget;
        }
    }

    private static int dx(Direction direction) {
        return direction == null ? 0 : direction.dx();
    }

    private static int dy(Direction direction) {
        return direction == null ? 0 : direction.dy();
    }

    private static GridPosition walkableOr(TileMap map, GridPosition preferred,
                                           GridPosition fallback) {
        return map.isWalkable(preferred.x(), preferred.y()) ? preferred : fallback;
    }

    /**
     * Picks a new wander target with the injected seeded random source:
     * a walkable tile in the more distant half of the reachable map,
     * preferring intersections. Tiles are scanned in row-major order so
     * the choice only depends on the seed.
     */
    private GridPosition pickWanderTarget(TileMap map, GridPosition from) {
        int[][] distances = DistanceField.fromTarget(map, from);
        int maxDistance = 0;
        for (int ty = 0; ty < map.height(); ty++) {
            for (int tx = 0; tx < map.width(); tx++) {
                if (distances[ty][tx] != DistanceField.UNREACHABLE) {
                    maxDistance = Math.max(maxDistance, distances[ty][tx]);
                }
            }
        }
        List<GridPosition> intersections = new ArrayList<>();
        List<GridPosition> distant = new ArrayList<>();
        for (int ty = 0; ty < map.height(); ty++) {
            for (int tx = 0; tx < map.width(); tx++) {
                int distance = distances[ty][tx];
                if (distance == DistanceField.UNREACHABLE || distance < (maxDistance + 1) / 2) {
                    continue;
                }
                GridPosition candidate = new GridPosition(tx, ty);
                distant.add(candidate);
                if (isIntersection(map, tx, ty)) {
                    intersections.add(candidate);
                }
            }
        }
        List<GridPosition> pool = intersections.isEmpty() ? distant : intersections;
        if (pool.isEmpty()) {
            return from;
        }
        return pool.get(random.nextInt(pool.size()));
    }

    private static boolean isIntersection(TileMap map, int x, int y) {
        int exits = 0;
        for (Direction direction : Direction.values()) {
            if (map.isWalkable(x + direction.dx(), y + direction.dy())) {
                exits++;
            }
        }
        return exits >= 3;
    }

    private boolean isAtTileCenter() {
        return Math.abs(x - Math.round(x)) < EPSILON
                && Math.abs(y - Math.round(y)) < EPSILON;
    }

    private void snapToTileCenter() {
        x = Math.round(x);
        y = Math.round(y);
    }

    private float distanceToNextCenter() {
        float coordinate = currentDirection.isHorizontal() ? x : y;
        boolean positive = currentDirection.dx() + currentDirection.dy() > 0;
        if (positive) {
            return (float) Math.floor(coordinate + 1d) - coordinate;
        }
        return coordinate - (float) Math.ceil(coordinate - 1d);
    }
}
