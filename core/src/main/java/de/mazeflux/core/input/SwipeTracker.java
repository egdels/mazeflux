package de.mazeflux.core.input;

import de.mazeflux.core.sim.Direction;

/**
 * Turns finger movement into direction wishes. Unlike a fling detector
 * it reacts while the finger is still moving: as soon as the finger has
 * travelled {@link #STEP_DP} in one clear direction, that direction is
 * reported and the measurement starts again from there. One stroke can
 * therefore steer through several turns without lifting the finger,
 * and a short flick reacts within a few milliseconds.
 *
 * <p>Distances are in density-independent pixels; touch coordinates
 * have their origin at the top left with y growing downwards, like the
 * maze grid.
 */
public final class SwipeTracker {

    /** Finger travel that counts as a steering move. */
    public static final float STEP_DP = 14f;
    /** The longer axis must be this much longer than the other one. */
    public static final float DOMINANCE = 1.15f;
    /** A touch that moved less than this is a tap. */
    public static final float TAP_DP = 10f;

    private final float density;
    private float anchorX;
    private float anchorY;
    private float downX;
    private float downY;
    private float travelled;
    private boolean steered;
    private boolean down;

    /** @param density pixels per density-independent pixel */
    public SwipeTracker(float density) {
        this.density = Math.max(0.5f, density);
    }

    public void touchDown(float x, float y) {
        anchorX = x;
        anchorY = y;
        downX = x;
        downY = y;
        travelled = 0f;
        steered = false;
        down = true;
    }

    /** @return the direction to steer to, or null if the movement is not clear yet */
    public Direction touchDragged(float x, float y) {
        if (!down) {
            return null;
        }
        travelled = Math.max(travelled, (float) Math.hypot(x - downX, y - downY) / density);
        float dx = (x - anchorX) / density;
        float dy = (y - anchorY) / density;
        Direction direction = directionOf(dx, dy, STEP_DP);
        if (direction != null) {
            anchorX = x;
            anchorY = y;
            steered = true;
        }
        return direction;
    }

    /** @return whether the touch was a tap (no steering, hardly any movement) */
    public boolean touchUp(float x, float y) {
        if (!down) {
            return false;
        }
        down = false;
        travelled = Math.max(travelled, (float) Math.hypot(x - downX, y - downY) / density);
        return !steered && travelled < TAP_DP;
    }

    /** @return the clear direction of a movement of at least {@code minimum}, or null */
    static Direction directionOf(float dx, float dy, float minimum) {
        float ax = Math.abs(dx);
        float ay = Math.abs(dy);
        if (Math.max(ax, ay) < minimum) {
            return null;
        }
        if (ax >= ay * DOMINANCE) {
            return dx > 0 ? Direction.RIGHT : Direction.LEFT;
        }
        if (ay >= ax * DOMINANCE) {
            return dy > 0 ? Direction.DOWN : Direction.UP;
        }
        return null;
    }
}
