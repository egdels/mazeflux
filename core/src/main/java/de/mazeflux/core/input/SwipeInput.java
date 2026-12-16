package de.mazeflux.core.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;

/** Connects a {@link SwipeTracker} to libGDX touch input (first finger only). */
public final class SwipeInput extends InputAdapter {

    /** Receives taps in touch coordinates (origin top left). */
    public interface TapListener {
        void onTap(float x, float y);
    }

    private final SwipeTracker tracker;
    private final DirectionListener directions;
    private final TapListener taps;

    public SwipeInput(DirectionListener directions, TapListener taps) {
        float density = Gdx.graphics != null ? de.mazeflux.core.render.UiScale.factor() : 1f;
        this.tracker = new SwipeTracker(density);
        this.directions = directions;
        this.taps = taps;
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        if (pointer == 0) {
            tracker.touchDown(screenX, screenY);
        }
        return true;
    }

    @Override
    public boolean touchDragged(int screenX, int screenY, int pointer) {
        if (pointer == 0) {
            de.mazeflux.core.sim.Direction direction = tracker.touchDragged(screenX, screenY);
            if (direction != null) {
                directions.onDirection(direction);
            }
        }
        return true;
    }

    @Override
    public boolean touchUp(int screenX, int screenY, int pointer, int button) {
        if (pointer == 0 && tracker.touchUp(screenX, screenY) && taps != null) {
            taps.onTap(screenX, screenY);
        }
        return true;
    }
}
