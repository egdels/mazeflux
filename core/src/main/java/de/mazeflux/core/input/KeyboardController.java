package de.mazeflux.core.input;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;

import de.mazeflux.core.sim.Direction;

/**
 * Desktop keyboard controls: arrow keys or WASD produce direction
 * wishes, P, Escape or Space trigger the menu action (pause/continue).
 * Used for development and debugging; Android is the release target
 * and uses {@link SwipeDirectionListener}.
 */
public final class KeyboardController extends InputAdapter {

    private final DirectionListener listener;
    private final Runnable menuAction;

    public KeyboardController(DirectionListener listener) {
        this(listener, null);
    }

    /**
     * @param listener   receives direction wishes
     * @param menuAction invoked on the pause/continue keys, may be null
     */
    public KeyboardController(DirectionListener listener, Runnable menuAction) {
        this.listener = listener;
        this.menuAction = menuAction;
    }

    @Override
    public boolean keyDown(int keycode) {
        if (menuAction != null && isMenuKey(keycode)) {
            menuAction.run();
            return true;
        }
        Direction direction = directionForKey(keycode);
        if (direction == null) {
            return false;
        }
        listener.onDirection(direction);
        return true;
    }

    /** @return whether the given key triggers the menu action */
    static boolean isMenuKey(int keycode) {
        return keycode == Input.Keys.P
                || keycode == Input.Keys.ESCAPE
                || keycode == Input.Keys.SPACE;
    }

    /** @return the direction mapped to the given key, or null if unmapped */
    static Direction directionForKey(int keycode) {
        switch (keycode) {
            case Input.Keys.UP:
            case Input.Keys.W:
                return Direction.UP;
            case Input.Keys.DOWN:
            case Input.Keys.S:
                return Direction.DOWN;
            case Input.Keys.LEFT:
            case Input.Keys.A:
                return Direction.LEFT;
            case Input.Keys.RIGHT:
            case Input.Keys.D:
                return Direction.RIGHT;
            default:
                return null;
        }
    }
}
