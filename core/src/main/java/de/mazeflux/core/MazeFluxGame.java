package de.mazeflux.core;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;

import de.mazeflux.core.audio.GdxSoundPlayer;
import de.mazeflux.core.audio.SoundPlayer;
import de.mazeflux.core.haptics.Haptics;
import de.mazeflux.core.input.BackKeyFilter;
import de.mazeflux.core.render.Art;
import de.mazeflux.core.render.UiFont;
import de.mazeflux.core.save.GameSettings;
import de.mazeflux.core.save.HighscoreRepository;
import de.mazeflux.core.save.KeyValueStore;
import de.mazeflux.core.save.PreferencesKeyValueStore;
import de.mazeflux.core.save.ProgressRepository;
import de.mazeflux.core.screens.GameScreen;
import de.mazeflux.core.screens.MenuScreen;
import de.mazeflux.core.sim.AutoPlayer;

/**
 * Application entry point shared by all platforms.
 *
 * The game uses libGDX screens: a main menu leads to
 * the game, the level selection, the settings and the about page
 * (which links to highscores and licenses). Settings, highscores and
 * the unlocked level are stored locally via {@link KeyValueStore};
 * gameplay events trigger self-made sound effects. All game logic
 * must live in this module and stay free of Android specific code.
 */
public class MazeFluxGame extends Game {

    /** Human readable application name, used by launchers. */
    public static final String NAME = "MazeFlux";
    /** Shown on the about page; kept in step with {@code version} in build.gradle by a test. */
    public static final String VERSION = "1.0.0";

    /** Number of levels shipped with the game. */
    public static final int LEVEL_COUNT = 10;

    /**
     * Desktop test switch: the JVM system property
     * {@code -Dmazeflux.unlockAllLevels=true} unlocks all levels without
     * touching the persisted progress.
     */
    static final String UNLOCK_PROPERTY = "mazeflux.unlockAllLevels";

    /** Name of the local preferences file. */
    static final String PREFERENCES_NAME = "mazeflux";

    private GameSettings settings;
    private HighscoreRepository highscores;
    private ProgressRepository progress;
    private GdxSoundPlayer soundPlayer;
    private final BackKeyFilter backKeyFilter = new BackKeyFilter();
    private final Haptics platformHaptics;
    private final boolean unlockAllLevels;
    private Art art;

    /** Creates the game without haptic feedback (desktop). */
    public MazeFluxGame() {
        this(Haptics.NO_OP, Boolean.getBoolean(UNLOCK_PROPERTY));
    }

    /** @param haptics platform haptic feedback, e.g. provided by the Android launcher */
    public MazeFluxGame(Haptics haptics) {
        this(haptics, false);
    }

    /**
     * @param haptics         platform haptic feedback, e.g. provided by the Android launcher
     * @param unlockAllLevels test switch: all levels playable, progress untouched
     */
    public MazeFluxGame(Haptics haptics, boolean unlockAllLevels) {
        this.platformHaptics = haptics != null ? haptics : Haptics.NO_OP;
        this.unlockAllLevels = unlockAllLevels;
    }

    @Override
    public void create() {
        // A fresh GL context: never reuse a font from an earlier one.
        UiFont.forgetShared();
        KeyValueStore store = new PreferencesKeyValueStore(
                Gdx.app.getPreferences(PREFERENCES_NAME));
        settings = new GameSettings(store);
        highscores = new HighscoreRepository(store);
        highscores.restorePending();
        progress = new ProgressRepository(store, LEVEL_COUNT, unlockAllLevels);
        soundPlayer = new GdxSoundPlayer(settings);
        // The Android back key is handled by the screens instead of
        // closing the activity.
        Gdx.input.setCatchKey(Input.Keys.BACK, true);
        // Without catching the menu key, the Android backend shows
        // the on-screen keyboard when it is pressed during play.
        Gdx.input.setCatchKey(Input.Keys.MENU, true);
        showMenu();
    }

    /** @return whether the platform provides haptic feedback at all */
    public boolean supportsHaptics() {
        return platformHaptics != Haptics.NO_OP && platformHaptics.available();
    }

    /** @return haptic feedback that respects the user's setting */
    public Haptics haptics() {
        return effect -> {
            if (settings != null && settings.hapticsEnabled()) {
                platformHaptics.perform(effect);
            }
        };
    }

    /** @return the filter shared by all screens against duplicate back presses */
    public BackKeyFilter backKeyFilter() {
        return backKeyFilter;
    }

    /** @return the persisted user settings */
    public GameSettings settings() {
        return settings;
    }

    /** The window lost focus (e.g. the notification shade): pause a running game. */
    public void focusLost() {
        if (getScreen() instanceof de.mazeflux.core.screens.GameScreen) {
            ((de.mazeflux.core.screens.GameScreen) getScreen()).focusLost();
        }
    }

    /** The window has the focus again (shade closed, dialog gone). */
    public void focusGained() {
        if (getScreen() instanceof de.mazeflux.core.screens.GameScreen) {
            ((de.mazeflux.core.screens.GameScreen) getScreen()).focusGained();
        }
    }

    /** @return the local highscore list */
    public HighscoreRepository highscores() {
        return highscores;
    }

    /** @return the locally stored level progress */
    public ProgressRepository progress() {
        return progress;
    }

    /** @return the sound effect player */
    public SoundPlayer sounds() {
        return soundPlayer != null ? soundPlayer : SoundPlayer.NO_OP;
    }

    /** @return the game's art, painted on first use */
    public Art art() {
        if (art == null) {
            art = new Art();
        }
        return art;
    }

    /**
     * @return a computer player that steers instead of the user, or null;
     *         only automated trial runs return one
     */
    public AutoPlayer autoPlayer() {
        return null;
    }

    /** @return the seed for a new level's random choices */
    public long randomSeed() {
        return System.nanoTime();
    }

    /** Shows the main menu. */
    public void showMenu() {
        setScreen(new MenuScreen(this));
    }

    /** Starts a run at the given 1-based level number. */
    public void startGame(int levelNumber) {
        setScreen(new GameScreen(this, levelNumber));
    }

    /** @return the asset path of the given 1-based level number */
    public static String levelPath(int levelNumber) {
        return String.format("levels/level%02d.txt", levelNumber);
    }

    @Override
    public void dispose() {
        super.dispose();
        UiFont.disposeShared();
        if (art != null) {
            art.dispose();
            art = null;
        }
        if (soundPlayer != null) {
            soundPlayer.dispose();
        }
    }
}
