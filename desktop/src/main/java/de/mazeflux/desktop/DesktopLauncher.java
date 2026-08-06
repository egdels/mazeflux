package de.mazeflux.desktop;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;

import de.mazeflux.core.MazeFluxGame;

/**
 * Desktop launcher, used for development, debugging and automated
 * checks. Desktop is not a release target.
 */
public final class DesktopLauncher {

    private DesktopLauncher() {
    }

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setTitle(MazeFluxGame.NAME);
        // Portrait-like window matching the Android target orientation.
        configuration.setWindowedMode(432, 768);
        configuration.setForegroundFPS(60);
        new Lwjgl3Application(new MazeFluxGame(), configuration);
    }
}
