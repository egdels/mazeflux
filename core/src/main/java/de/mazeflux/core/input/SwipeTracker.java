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
 * <p>A thumb rarely moves in a straight line, so a stroke changes its
 * direction only on clear evidence: after the first direction, a
 * different one needs {@link #TURN_DP} of travel and a dominance of
 * {@link #TURN_DOMINANCE}. The reverse of the last reported direction is
 * held back for {@link #REVERSE_LOCK_SECONDS}, so a finger that bounces
 * back at the end of a flick does not turn the figure around.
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
    /** Finger travel needed to change the direction within one stroke. */
    public static final float TURN_DP = 24f;
    /** Dominance needed to change the direction within one stroke. */
    public static final float TURN_DOMINANCE = 1.6f;
    /** The reverse of the last reported direction is ignored this long. */
    public static final float REVERSE_LOCK_SECONDS = 0.15f;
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
    /** The direction reported last in this stroke, null before the first. */
    private Direction last;
    private float lastTime;

    /** @param density pixels per density-independent pixel */
    public SwipeTracker(float density) {
        this.density = Math.max(0.5f, density);
    }

    private static float now() {
        return System.nanoTime() / 1e9f;
    }

    public void touchDown(float x, float y) {
        anchorX = x;
        anchorY = y;
        downX = x;
        downY = y;
        travelled = 0f;
        steered = false;
        down = true;
        last = null;
        lastTime = 0f;
    }

    /** @return the direction to steer to, or null if the movement is not clear yet */
    public Direction touchDragged(float x, float y) {
        return touchDragged(x, y, now());
    }

    /**
     * @param seconds time of the movement in seconds, on any steady clock
     * @return the direction to steer to, or null if the movement is not clear yet
     */
    public Direction touchDragged(float x, float y, float seconds) {
        if (!down) {
            return null;
        }
        travelled = Math.max(travelled, (float) Math.hypot(x - downX, y - downY) / density);
        float dx = (x - anchorX) / density;
        float dy = (y - anchorY) / density;
        Direction direction = directionOf(dx, dy, STEP_DP, DOMINANCE);
        if (last != null && direction != last) {
            // Changing the direction within a stroke needs clearer evidence.
            direction = directionOf(dx, dy, TURN_DP, TURN_DOMINANCE);
            if (direction == last.opposite() && seconds - lastTime < REVERSE_LOCK_SECONDS) {
                return null;
            }
        }
        if (direction != null) {
            anchorX = x;
            anchorY = y;
            steered = true;
            last = direction;
            lastTime = seconds;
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
        return directionOf(dx, dy, minimum, DOMINANCE);
    }

    private static Direction directionOf(float dx, float dy, float minimum, float dominance) {
        float ax = Math.abs(dx);
        float ay = Math.abs(dy);
        if (Math.max(ax, ay) < minimum) {
            return null;
        }
        if (ax >= ay * dominance) {
            return dx > 0 ? Direction.RIGHT : Direction.LEFT;
        }
        if (ay >= ax * dominance) {
            return dy > 0 ? Direction.DOWN : Direction.UP;
        }
        return null;
    }
}
