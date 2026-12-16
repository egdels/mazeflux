package de.mazeflux.desktop;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;

import de.mazeflux.core.MazeFluxGame;

/**
 * The game on Windows, macOS and Linux, played with the cursor keys (or
 * WASD) and the mouse.
 *
 * <p>By default the window is landscape and every maze fits without
 * scrolling. With {@code --portrait} it imitates a phone instead, so the
 * Android layout (including scrolling of large mazes) can be checked:
 * {@code ./gradlew desktop:run --args="--portrait"}. The window can be
 * resized freely in both cases.
 *
 * <p>The mazes, sounds and font come from the classpath (the packages
 * carry them inside the app's .jar); progress and settings are kept in
 * the folder {@code .mazeflux} in the user's home.
 */
public final class DesktopLauncher {

    /** Command line option for the phone-like portrait window. */
    static final String PORTRAIT_OPTION = "--portrait";

    /** The window icons, drawn by tools/Icon.java (macOS takes the app's own). */
    private static final String[] ICONS = {
        "icons/icon-16.png", "icons/icon-32.png", "icons/icon-48.png",
        "icons/icon-128.png", "icons/icon-256.png",
    };

    private DesktopLauncher() {
    }

    public static void main(String[] args) {
        boolean portrait = false;
        for (String arg : args) {
            if (PORTRAIT_OPTION.equals(arg)) {
                portrait = true;
            } else {
                System.err.println("Unknown option " + arg + " (supported: "
                        + PORTRAIT_OPTION + ")");
            }
        }
        Lwjgl3ApplicationConfiguration configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setTitle(MazeFluxGame.NAME);
        if (portrait) {
            configuration.setWindowedMode(432, 768);
        } else {
            configuration.setWindowedMode(1280, 800);
        }
        configuration.setWindowSizeLimits(360, 360, -1, -1);
        configuration.setWindowIcon(Files.FileType.Classpath, ICONS);
        configuration.setPreferencesConfig(".mazeflux", Files.FileType.External);
        configuration.useVsync(true);
        configuration.setForegroundFPS(60);
        new Lwjgl3Application(new MazeFluxGame(), configuration);
    }
}
