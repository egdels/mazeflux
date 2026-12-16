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
    /** True while the drifter charges at a player it can see (wind-up included). */
    boolean charging;
    /** Seconds left of the drifter's wind-up before the charge speeds up. */
    float windUp;
    boolean reverseRequested;
    /** True while the DART heads for a junction ahead of the player rather than the player itself. */
    boolean cuttingOff;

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
        copy.windUp = windUp;
        copy.reverseRequested = reverseRequested;
        copy.cuttingOff = cuttingOff;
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
        windUp = 0f;
        reverseRequested = false;
        cuttingOff = false;
    }

    /** Ends a charge, e.g. when the chaser gets scared or eaten. */
    void stopCharging() {
        charging = false;
        windUp = 0f;
    }

    /** Keeps the figure where it is for rendering, in steps in which it does not move. */
    void hold() {
        previousX = x;
        previousY = y;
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

    /** @return whether the drifter is charging at the player at raised speed (after the wind-up) */
    public boolean isCharging() {
        return charging && windUp <= 0f;
    }

    /**
     * @return whether the drifter has spotted the player ahead and winds
     *         up for a charge; it speeds up once the wind-up is over
     */
    public boolean isWindingUp() {
        return charging && windUp > 0f;
    }

    /**
     * @return whether the {@link EnemyType#DART} is heading for a junction
     *         ahead of the player to cut it off (rather than straight at
     *         it), meant for a visible tell
     */
    public boolean isCuttingOff() {
        return cuttingOff && mode == Mode.ACTIVE && !isScared();
    }

    /**
     * @return seconds until the chaser leaves the pen, or 0 if it is not
     *         waiting in the pen; lets the renderer warn shortly before
     */
    public float releaseIn() {
        return mode == Mode.IN_PEN ? Math.max(0f, releaseIn) : 0f;
    }

    /** @return the tile the chaser is in */
    public GridPosition tile() {
        return new GridPosition(Math.round(x), Math.round(y));
    }
}
