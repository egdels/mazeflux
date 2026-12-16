package de.mazeflux.core.render;

import com.badlogic.gdx.Gdx;

/**
 * Screen edges that must stay free of HUD elements, in pixels: the
 * display cutout and the area where system bars appear when the user
 * swipes them in over the immersive game.
 */
public final class SafeInsets {

    /** No reserved edges, e.g. on desktop. */
    public static final SafeInsets NONE = new SafeInsets(0f, 0f, 0f, 0f);

    public final float left;
    public final float top;
    public final float right;
    public final float bottom;

    public SafeInsets(float left, float top, float right, float bottom) {
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
    }

    /** @return the safe insets reported by the current platform */
    public static SafeInsets current() {
        if (Gdx.graphics == null) {
            return NONE;
        }
        int left = Gdx.graphics.getSafeInsetLeft();
        int top = Gdx.graphics.getSafeInsetTop();
        int right = Gdx.graphics.getSafeInsetRight();
        int bottom = Gdx.graphics.getSafeInsetBottom();
        // Reuse the last object while the insets stay the same (every frame).
        SafeInsets last = lastInsets;
        if (last == null || last.left != left || last.top != top || last.right != right
                || last.bottom != bottom) {
            last = new SafeInsets(left, top, right, bottom);
            lastInsets = last;
        }
        return last;
    }

    private static SafeInsets lastInsets;
}
