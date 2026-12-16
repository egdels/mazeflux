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
}
