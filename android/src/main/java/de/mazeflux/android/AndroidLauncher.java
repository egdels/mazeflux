package de.mazeflux.android;

import android.os.Bundle;

import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;

import de.mazeflux.core.MazeFluxGame;

/**
 * Android entry point. Contains no game rules; it only wires the
 * shared core game into the Android backend.
 */
public class AndroidLauncher extends AndroidApplication {

    /**
     * Intent extra: when set to {@code true}, all levels are unlocked
     * for testing. Example:
     * {@code adb shell am start -n de.mazeflux/.android.AndroidLauncher --ez unlockAllLevels true}
     */
    static final String EXTRA_UNLOCK_ALL_LEVELS = "unlockAllLevels";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Only debug builds honour the test switch; it is read per launch.
        boolean unlockAll = BuildConfig.DEBUG
                && getIntent().getBooleanExtra(EXTRA_UNLOCK_ALL_LEVELS, false);
        AndroidApplicationConfiguration configuration = new AndroidApplicationConfiguration();
        configuration.useImmersiveMode = true;
        // Draw edge to edge on every Android version (Android 15+
        // enforces it anyway); the HUD keeps clear of the cutout via
        // the safe insets.
        configuration.renderUnderCutout = true;
        configuration.useAccelerometer = false;
        configuration.useCompass = false;
        game = new MazeFluxGame(new AndroidHaptics(this), unlockAll);
        initialize(game, configuration);
    }

    private MazeFluxGame game;

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus && game != null) {
            // Notification shade or a system dialog: stop the chase. The
            // render thread owns the game, so hand the call over.
            postRunnable(game::focusLost);
        } else if (hasFocus && game != null) {
            postRunnable(game::focusGained);
        }
    }
}
