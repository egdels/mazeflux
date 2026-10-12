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
        return new SafeInsets(Gdx.graphics.getSafeInsetLeft(), Gdx.graphics.getSafeInsetTop(),
                Gdx.graphics.getSafeInsetRight(), Gdx.graphics.getSafeInsetBottom());
    }
}
