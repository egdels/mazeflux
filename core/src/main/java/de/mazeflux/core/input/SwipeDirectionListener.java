package de.mazeflux.core.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.input.GestureDetector;

import de.mazeflux.core.sim.Direction;

/**
 * Touch swipe controls: fling gestures in one of the four directions
 * produce direction wishes, a simple tap is forwarded to a
 * {@link TapListener} (e.g. the pause button or the continue action).
 * This is the default control scheme on Android.
 *
 * Short or imprecise swipes must not cause random direction changes,
 * so gestures below a minimum velocity or without a clearly dominant
 * axis are ignored. Slow but long drags are still recognized as
 * swipes via pan tracking, and once the finger has moved noticeably
 * the gesture can no longer trigger the tap menu action. All pixel
 * thresholds are scaled by the display density so the controls feel
 * the same on high-DPI devices.
 */
public final class SwipeDirectionListener extends GestureDetector.GestureAdapter {

    /** Receives tap positions in touch coordinates (origin top-left, y down). */
    public interface TapListener {

        /** @return true if the tap was handled */
        boolean onTap(float x, float y);
    }

    /** Minimum fling velocity in density-independent pixels per second. */
    static final float MIN_VELOCITY = 250f;

    /** Minimum pan distance in density-independent pixels to count as a swipe. */
    static final float MIN_PAN_DISTANCE = 60f;

    /**
     * Once the finger has moved this many density-independent pixels
     * from the touch-down point, the gesture is no longer a tap.
     */
    static final float TAP_TOLERANCE = 20f;

    /** The dominant axis must be at least this many times larger than the other. */
    static final float MIN_AXIS_DOMINANCE = 1.5f;

    private final DirectionListener listener;
    private final TapListener tapListener;
    private final float density;

    /** Accumulated pan movement of the current gesture. */
    private float panX;
    private float panY;

    /** True once the current gesture produced a direction wish. */
    private boolean directionEmitted;

    public SwipeDirectionListener(DirectionListener listener) {
        this(listener, null);
    }

    /**
     * @param listener    receives direction wishes
     * @param tapListener receives tap positions, may be null
     */
    public SwipeDirectionListener(DirectionListener listener, TapListener tapListener) {
        this(listener, tapListener, 1f);
    }

    /**
     * @param listener    receives direction wishes
     * @param tapListener receives tap positions, may be null
     * @param density     display density used to scale pixel thresholds
     */
    public SwipeDirectionListener(DirectionListener listener, TapListener tapListener,
            float density) {
        this.listener = listener;
        this.tapListener = tapListener;
        this.density = density;
    }

    /**
     * Creates a {@link GestureDetector} for this control scheme whose
     * tap square is scaled with the display density, so swipes on
     * high-DPI screens do not accidentally register as taps.
     */
    public static GestureDetector newDetector(DirectionListener listener,
            TapListener tapListener) {
        float density = Gdx.graphics != null ? Gdx.graphics.getDensity() : 1f;
        return new GestureDetector(TAP_TOLERANCE * density, 0.4f, 1.1f,
                Integer.MAX_VALUE, new SwipeDirectionListener(listener, tapListener, density));
    }

    @Override
    public boolean touchDown(float x, float y, int pointer, int button) {
        panX = 0f;
        panY = 0f;
        directionEmitted = false;
        return false;
    }

    @Override
    public boolean tap(float x, float y, int count, int button) {
        if (tapListener == null || !isTapGesture()) {
            return false;
        }
        return tapListener.onTap(x, y);
    }

    /**
     * A gesture only counts as a tap if it produced no direction wish
     * and the finger stayed close to the touch-down point.
     */
    private boolean isTapGesture() {
        return !directionEmitted
                && Math.abs(panX) <= TAP_TOLERANCE * density
                && Math.abs(panY) <= TAP_TOLERANCE * density;
    }

    @Override
    public boolean pan(float x, float y, float deltaX, float deltaY) {
        panX += deltaX;
        panY += deltaY;
        if (!directionEmitted) {
            Direction direction = directionForPan(panX / density, panY / density);
            if (direction != null) {
                directionEmitted = true;
                listener.onDirection(direction);
            }
        }
        return directionEmitted;
    }

    @Override
    public boolean fling(float velocityX, float velocityY, int button) {
        if (directionEmitted) {
            return true;
        }
        Direction direction = directionForSwipe(velocityX / density, velocityY / density);
        if (direction == null) {
            return false;
        }
        directionEmitted = true;
        listener.onDirection(direction);
        return true;
    }

    /**
     * Maps a fling velocity to a direction. Touch coordinates have
     * their origin in the top-left corner with y growing downward,
     * matching the grid convention of {@link Direction}.
     *
     * @return the swipe direction, or null if the gesture is too slow
     *         or too diagonal to be unambiguous
     */
    static Direction directionForSwipe(float velocityX, float velocityY) {
        return dominantDirection(velocityX, velocityY, MIN_VELOCITY);
    }

    /**
     * Maps an accumulated pan movement to a direction, so slow but
     * long drags also work as swipes.
     *
     * @return the swipe direction, or null if the movement is too
     *         short or too diagonal to be unambiguous
     */
    static Direction directionForPan(float panX, float panY) {
        return dominantDirection(panX, panY, MIN_PAN_DISTANCE);
    }

    /** Shared axis-dominance logic for fling velocities and pan distances. */
    private static Direction dominantDirection(float x, float y, float minMagnitude) {
        float absX = Math.abs(x);
        float absY = Math.abs(y);
        if (Math.max(absX, absY) < minMagnitude) {
            return null;
        }
        if (absX >= absY * MIN_AXIS_DOMINANCE) {
            return x > 0 ? Direction.RIGHT : Direction.LEFT;
        }
        if (absY >= absX * MIN_AXIS_DOMINANCE) {
            return y > 0 ? Direction.DOWN : Direction.UP;
        }
        return null;
    }
}
