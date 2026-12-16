package de.mazeflux.core.render;

import com.badlogic.gdx.Gdx;

/**
 * Scale factor for UI elements, based on the display density so text
 * and buttons have the same physical size on every device. The system
 * property {@code mazeflux.density} overrides it, so the desktop build
 * can imitate a phone in automated trial runs.
 */
public final class UiScale {

    private UiScale() {
    }

    /** @return pixels per density-independent pixel, at least 1 */
    public static float factor() {
        String override = System.getProperty("mazeflux.density");
        if (override != null) {
            try {
                return Math.max(1f, Float.parseFloat(override));
            } catch (NumberFormatException ignored) {
                // fall through to the platform value
            }
        }
        return Math.max(1f, Gdx.graphics.getDensity());
    }

    /**
     * Layout unit for screens of the given size: about one density
     * independent pixel on phones, larger on tablets so the interface
     * grows with the screen.
     */
    public static float unit(float width, float height) {
        return unit(width, height, factor());
    }

    static float unit(float width, float height, float density) {
        float bySize = Math.min(width, height) / 380f;
        return Math.max(density * 0.75f, Math.min(density * 2.2f, bySize));
    }
}
