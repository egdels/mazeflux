package de.mazeflux.core.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;

/**
 * Connects a {@link SwipeTracker} to libGDX touch input. The finger
 * that touched last steers: a second finger takes over at once, and
 * movement of a finger that was replaced is ignored.
 */
public final class SwipeInput extends InputAdapter {

    /** Receives taps in touch coordinates (origin top left). */
    public interface TapListener {
        void onTap(float x, float y);
    }

    private final SwipeTracker tracker;
    private final DirectionListener directions;
    private final TapListener taps;
    /** The pointer that steers, -1 while no finger is down. */
    private int activePointer = -1;

    public SwipeInput(DirectionListener directions, TapListener taps) {
        float density = Gdx.graphics != null ? de.mazeflux.core.render.UiScale.factor() : 1f;
        this.tracker = new SwipeTracker(density);
        this.directions = directions;
        this.taps = taps;
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        activePointer = pointer;
        tracker.touchDown(screenX, screenY);
        return true;
    }

    @Override
    public boolean touchDragged(int screenX, int screenY, int pointer) {
        if (pointer == activePointer) {
            de.mazeflux.core.sim.Direction direction = tracker.touchDragged(screenX, screenY);
            if (direction != null) {
                directions.onDirection(direction);
            }
        }
        return true;
    }

    @Override
    public boolean touchUp(int screenX, int screenY, int pointer, int button) {
        if (pointer != activePointer) {
            return true;
        }
        activePointer = -1;
        if (tracker.touchUp(screenX, screenY) && taps != null) {
            taps.onTap(screenX, screenY);
        }
        return true;
    }

    @Override
    public boolean touchCancelled(int screenX, int screenY, int pointer, int button) {
        if (pointer == activePointer) {
            activePointer = -1;
            tracker.touchUp(screenX, screenY);
        }
        return true;
    }
}
