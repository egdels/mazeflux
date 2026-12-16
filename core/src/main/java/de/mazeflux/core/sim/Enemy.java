package de.mazeflux.core.sim;

import de.mazeflux.core.level.GridPosition;

/**
 * One chaser. Chasers move from tile center to tile center and decide
 * where to go only at a center, never reversing on their own; the
 * decision itself is made by {@link GameSimulation}.
 */
public final class Enemy {

    /** What a chaser is doing. */
    public enum Mode {
        /** Waiting inside the pen. */
        IN_PEN,
        /** Walking out through the pen's gate. */
        LEAVING,
        /** In the maze, scattering or chasing. */
        ACTIVE,
        /** Eaten: only its core travels back to the pen. */
        EATEN
    }

    private final EnemyType type;
    private final int index;
    private final GridPosition start;

    float x;
    float y;
    float previousX;
    float previousY;
    Direction direction;
    /** The tile center the chaser is heading for. */
    int targetTileX;
    int targetTileY;
    Mode mode;
    /** Seconds left of the scared state, 0 if not scared. */
    float scaredLeft;
    /** Seconds until the chaser leaves the pen. */
    float releaseIn;
    /** True while the drifter charges at a player it can see. */
    boolean charging;
    boolean reverseRequested;

    Enemy(EnemyType type, int index, GridPosition start) {
        this.type = type;
        this.index = index;
        this.start = start;
    }

    Enemy copy() {
        Enemy copy = new Enemy(type, index, start);
        copy.x = x;
        copy.y = y;
        copy.previousX = previousX;
        copy.previousY = previousY;
        copy.direction = direction;
        copy.targetTileX = targetTileX;
        copy.targetTileY = targetTileY;
        copy.mode = mode;
        copy.scaredLeft = scaredLeft;
        copy.releaseIn = releaseIn;
        copy.charging = charging;
        copy.reverseRequested = reverseRequested;
        return copy;
    }

    void placeAtStart(Mode startMode, float releaseDelay) {
        x = start.x();
        y = start.y();
        previousX = x;
        previousY = y;
        targetTileX = start.x();
        targetTileY = start.y();
        direction = Direction.LEFT;
        mode = startMode;
        scaredLeft = 0f;
        releaseIn = releaseDelay;
        charging = false;
        reverseRequested = false;
    }

    public EnemyType type() {
        return type;
    }

    /** @return the 0-based start index (also the number in the level file minus one) */
    public int index() {
        return index;
    }

    public GridPosition start() {
        return start;
    }

    public float x() {
        return x;
    }

    public float y() {
        return y;
    }

    public float renderX(float alpha) {
        return previousX + (x - previousX) * alpha;
    }

    public float renderY(float alpha) {
        return previousY + (y - previousY) * alpha;
    }

    public Direction direction() {
        return direction;
    }

    public Mode mode() {
        return mode;
    }

    /** @return whether the chaser can be eaten right now */
    public boolean isScared() {
        return scaredLeft > 0f && (mode == Mode.ACTIVE || mode == Mode.LEAVING
                || mode == Mode.IN_PEN);
    }

    /** @return seconds left of the scared state */
    public float scaredLeft() {
        return scaredLeft;
    }

    /** @return whether touching the chaser costs a life */
    public boolean isDangerous() {
        return !isScared() && (mode == Mode.ACTIVE || mode == Mode.LEAVING);
    }

    /** @return whether the drifter is charging at the player */
    public boolean isCharging() {
        return charging;
    }

    /** @return the tile the chaser is in */
    public GridPosition tile() {
        return new GridPosition(Math.round(x), Math.round(y));
    }
}
