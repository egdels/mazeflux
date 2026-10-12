package de.mazeflux.desktop;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;

import de.mazeflux.core.MazeFluxGame;

/**
 * Desktop launcher, used for development, debugging and automated
 * checks. Desktop is not a release target.
 *
 * By default the window imitates a phone in portrait, so the Android
 * layout (including scrolling of large mazes) can be checked on the
 * desktop. With {@code --landscape} it opens a larger landscape window
 * in which every level fits without scrolling:
 * {@code ./gradlew desktop:run --args="--landscape"}. The window can
 * be resized freely in both cases.
 */
public final class DesktopLauncher {

    /** Command line option for the landscape window. */
    static final String LANDSCAPE_OPTION = "--landscape";

    private DesktopLauncher() {
    }

    public static void main(String[] args) {
        boolean landscape = false;
        for (String arg : args) {
            if (LANDSCAPE_OPTION.equals(arg)) {
                landscape = true;
            } else {
                System.err.println("Unknown option " + arg + " (supported: "
                        + LANDSCAPE_OPTION + ")");
            }
        }
        Lwjgl3ApplicationConfiguration configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setTitle(MazeFluxGame.NAME);
        if (landscape) {
            configuration.setWindowedMode(1280, 800);
        } else {
            // Portrait-like window matching the Android target orientation.
            configuration.setWindowedMode(432, 768);
        }
        configuration.setForegroundFPS(60);
        new Lwjgl3Application(new MazeFluxGame(), configuration);
    }
}
