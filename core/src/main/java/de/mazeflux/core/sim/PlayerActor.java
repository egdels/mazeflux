package de.mazeflux.core.sim;

import de.mazeflux.core.level.GridPosition;
import de.mazeflux.core.level.TileMap;

/**
 * The player figure. Moves smoothly between tile centers on a fixed
 * simulation step; direction changes are only applied at tile centers
 * where the target tile is walkable. A requested direction is buffered
 * and applied automatically as soon as it becomes possible, so early
 * swipes before an intersection still take effect.
 *
 * Positions are measured in tile units: the center of tile (x,y) is at
 * the continuous position (x,y), matching the top-left origin of the
 * level files.
 */
public final class PlayerActor {

    /** Movement speed in tiles per second. */
    public static final float SPEED_TILES_PER_SECOND = 4f;

    private static final float EPSILON = 1e-4f;

    private float x;
    private float y;
    /** Position before the last step, for render interpolation. */
    private float previousX;
    private float previousY;
    private Direction currentDirection;
    private Direction bufferedDirection;

    public PlayerActor(GridPosition start) {
        this.x = start.x();
        this.y = start.y();
        this.previousX = x;
        this.previousY = y;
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

    /** @return the tile whose center is closest to the player */
    public GridPosition tile() {
        return new GridPosition(Math.round(x), Math.round(y));
    }

    /** @return the direction the player is currently moving in, or null when standing */
    public Direction currentDirection() {
        return currentDirection;
    }

    /** @return the buffered direction wish, or null if none is pending */
    public Direction bufferedDirection() {
        return bufferedDirection;
    }

    /**
     * Records the desired next direction. The wish is kept until it can
     * be applied (at a tile center with a walkable target tile) or is
     * replaced by a newer wish. Reversals are applied immediately.
     */
    public void requestDirection(Direction direction) {
        this.bufferedDirection = direction;
    }

    /**
     * Moves the player instantly to the center of the given tile,
     * e.g. when travelling through a teleport. The buffered direction
     * wish is kept so movement can continue on the other side. The
     * jump is not interpolated.
     */
    void teleportTo(GridPosition target) {
        this.x = target.x();
        this.y = target.y();
        this.previousX = x;
        this.previousY = y;
    }

    /** @return whether the player rests exactly on a tile center */
    boolean atTileCenter() {
        return isAtTileCenter();
    }

    /**
     * Advances the player by {@code speed * stepSeconds} tiles,
     * handling turns at tile centers and stopping in front of walls.
     */
    void step(TileMap map, float stepSeconds) {
        previousX = x;
        previousY = y;
        applyImmediateReversal();
        float remaining = SPEED_TILES_PER_SECOND * stepSeconds;
        while (remaining > EPSILON) {
            if (currentDirection == null) {
                if (bufferedDirection == null || !canLeaveTileTowards(map, bufferedDirection)) {
                    return;
                }
                currentDirection = bufferedDirection;
                bufferedDirection = null;
            }
            if (isAtTileCenter()) {
                snapToTileCenter();
                if (bufferedDirection != null && canLeaveTileTowards(map, bufferedDirection)) {
                    currentDirection = bufferedDirection;
                    bufferedDirection = null;
                }
                if (!canLeaveTileTowards(map, currentDirection)) {
                    currentDirection = null;
                    return;
                }
            }
            float toNextCenter = distanceToNextCenter();
            float move = Math.min(remaining, toNextCenter);
            x += currentDirection.dx() * move;
            y += currentDirection.dy() * move;
            remaining -= move;
            if (isAtTileCenter()) {
                snapToTileCenter();
            }
        }
    }

    private void applyImmediateReversal() {
        if (currentDirection != null && bufferedDirection == currentDirection.opposite()) {
            currentDirection = bufferedDirection;
            bufferedDirection = null;
        }
    }

    private boolean canLeaveTileTowards(TileMap map, Direction direction) {
        GridPosition tile = tile();
        return map.isWalkable(tile.x() + direction.dx(), tile.y() + direction.dy());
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
