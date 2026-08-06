package de.mazeflux.core.render;

import com.badlogic.gdx.Gdx;

/**
 * Density-aware scale factor for text and margins. The libGDX default
 * bitmap font is 15 px tall; on high-density Android screens a fixed
 * pixel scale renders far too small. All HUD and menu font scales are
 * therefore multiplied by the display density (1.0 at 160 dpi), so
 * text keeps roughly the same physical size on every device.
 */
public final class UiScale {

    private UiScale() {
    }

    /** @return the UI scale factor, never smaller than 1 */
    public static float factor() {
        return Math.max(1f, Gdx.graphics.getDensity());
    }
}
