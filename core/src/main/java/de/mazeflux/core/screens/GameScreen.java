package de.mazeflux.core.screens;

import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.ScreenUtils;

import de.mazeflux.core.MazeFluxGame;
import de.mazeflux.core.audio.SoundEffect;
import de.mazeflux.core.haptics.HapticEffect;
import de.mazeflux.core.input.KeyboardController;
import de.mazeflux.core.input.SwipeDirectionListener;
import de.mazeflux.core.level.Level;
import de.mazeflux.core.level.LevelParser;
import de.mazeflux.core.render.HudRenderer;
import de.mazeflux.core.render.LevelRenderer;
import de.mazeflux.core.render.SafeInsets;
import de.mazeflux.core.render.UiScale;
import de.mazeflux.core.sim.DifficultySettings;
import de.mazeflux.core.sim.Direction;
import de.mazeflux.core.sim.GameEventListener;
import de.mazeflux.core.sim.GameSimulation;
import de.mazeflux.core.sim.GameState;

/**
 * Session 6: the actual gameplay, previously the whole application.
 * Completing a level advances to the next one (score and lives carry
 * over) and unlocks it in the local progress; per-level
 * {@link DifficultySettings} make later levels harder. After a game
 * over the score is submitted to the local highscore list and the
 * menu action restarts the current level with a fresh score. The game
 * can be paused via P, Space or the dedicated pause button in the
 * HUD. Escape or the Android back key first pause the game; pressed
 * again while paused they end the run and lead back to the main menu.
 * After a finished level or a game over, a short delay prevents a tap
 * meant for the game from skipping the result overlay.
 */
public final class GameScreen extends ScreenAdapter {

    /** Dark network-blue background behind the maze. */
    private static final Color BACKGROUND = new Color(0.04f, 0.06f, 0.12f, 1f);

    /** Taps and keys only continue after a result overlay was visible this long. */
    static final float CONTINUE_DELAY_SECONDS = 0.6f;

    /** What the back key does in a given state. */
    enum BackAction {
        /** Pause the running game. */
        PAUSE,
        /** End the run and return to the main menu. */
        LEAVE
    }

    private final MazeFluxGame game;

    private Level level;
    private int levelNumber;
    private GameSimulation simulation;
    private LevelRenderer levelRenderer;
    private HudRenderer hudRenderer;
    private boolean scoreSubmitted;
    private boolean newBestScore;
    private GameState shownState;
    private float stateSeconds;

    public GameScreen(MazeFluxGame game, int startLevel) {
        this.game = game;
        this.levelNumber = startLevel;
    }

    @Override
    public void show() {
        levelRenderer = new LevelRenderer();
        hudRenderer = new HudRenderer();
        startLevel(levelNumber, GameSimulation.STARTING_LIVES, 0);
        Gdx.input.setInputProcessor(new InputMultiplexer(
                new BackToMenuHandler(),
                new KeyboardController(this::requestDirection, this::onMenuAction),
                SwipeDirectionListener.newDetector(
                        this::requestDirection, this::onTap)));
    }

    /** Forwards direction wishes to the current simulation instance. */
    private void requestDirection(Direction direction) {
        simulation.requestDirection(direction);
    }

    /**
     * Handles taps: after a completed level or a game over any tap
     * continues (after a short delay), while paused any tap resumes,
     * otherwise only a tap on the dedicated pause button pauses.
     * Swipes elsewhere can no longer accidentally pause the game.
     */
    private boolean onTap(float x, float y) {
        switch (simulation.state()) {
            case LEVEL_COMPLETE:
            case GAME_OVER:
            case PAUSED:
                onMenuAction();
                return true;
            default:
                float height = Gdx.graphics.getHeight();
                if (HudRenderer.pauseButtonBounds(Gdx.graphics.getWidth(), height,
                        UiScale.factor(), SafeInsets.current()).contains(x, height - y)) {
                    simulation.togglePause();
                    return true;
                }
                return false;
        }
    }

    /** Loads and starts the given level with the given lives and score. */
    private void startLevel(int number, int lives, int score) {
        levelNumber = number;
        scoreSubmitted = false;
        String levelText = Gdx.files.internal(
                MazeFluxGame.levelPath(number)).readString("UTF-8");
        level = new LevelParser().parse(levelText);
        simulation = new GameSimulation(level, 0L,
                DifficultySettings.forLevel(number), lives, score);
        simulation.setEventListener(new SoundAndProgressListener());
        newBestScore = false;
        shownState = simulation.state();
        stateSeconds = 0f;
    }

    /** @return what the back key does in the given state */
    static BackAction backAction(GameState state) {
        return state.isActive() ? BackAction.PAUSE : BackAction.LEAVE;
    }

    /**
     * @return whether a result overlay (level complete or game over)
     *         has been shown long enough to accept the continue action
     */
    static boolean acceptsContinue(GameState state, float secondsInState) {
        return !state.isTerminal() || secondsInState >= CONTINUE_DELAY_SECONDS;
    }

    /**
     * Back key or Escape: pauses a running game; while paused or after
     * the run has ended, the run is finished (its score is recorded)
     * and the main menu is shown.
     */
    private void onBack() {
        if (backAction(simulation.state()) == BackAction.PAUSE) {
            simulation.pause();
            return;
        }
        submitScoreOnce();
        game.showMenu();
    }

    /**
     * Pause/continue action: toggles the pause while playing. After a
     * completed level it starts the next one (score and lives carry
     * over; after the last level the game starts again at level 1).
     * After a game over it restarts the current level with a fresh
     * score and fresh lives.
     */
    private void onMenuAction() {
        if (!acceptsContinue(simulation.state(), stateSeconds)) {
            return;
        }
        switch (simulation.state()) {
            case LEVEL_COMPLETE:
                if (levelNumber < MazeFluxGame.LEVEL_COUNT) {
                    startLevel(levelNumber + 1,
                            simulation.lives(), simulation.score());
                } else {
                    startLevel(1, GameSimulation.STARTING_LIVES, 0);
                }
                break;
            case GAME_OVER:
                startLevel(levelNumber, GameSimulation.STARTING_LIVES, 0);
                break;
            default:
                simulation.togglePause();
                break;
        }
    }

    /**
     * Submits the current score to the local highscore list once per
     * run, when the run ends (game over or all levels beaten).
     */
    private void submitScoreOnce() {
        if (!scoreSubmitted) {
            scoreSubmitted = true;
            int score = simulation.score();
            List<Integer> previous = game.highscores().highscores();
            newBestScore = score > 0 && (previous.isEmpty() || score > previous.get(0));
            game.highscores().submit(score);
        }
    }

    @Override
    public void render(float delta) {
        simulation.advance(delta);
        if (simulation.state() != shownState) {
            shownState = simulation.state();
            stateSeconds = 0f;
        } else {
            stateSeconds += delta;
        }
        ScreenUtils.clear(BACKGROUND);
        float width = Gdx.graphics.getWidth();
        float height = Gdx.graphics.getHeight();
        // The maze only uses the area not reserved for HUD elements,
        // so it never overlaps them in either orientation.
        Rectangle playArea = HudRenderer.playArea(width, height, UiScale.factor(),
                SafeInsets.current());
        levelRenderer.render(level, simulation, delta,
                playArea.x, playArea.y, playArea.width, playArea.height);
        hudRenderer.render(simulation, width, height,
                acceptsContinue(simulation.state(), stateSeconds), newBestScore);
    }

    /** Halts the simulation when the app goes to the background. */
    @Override
    public void pause() {
        if (simulation != null) {
            simulation.pause();
        }
    }

    @Override
    public void hide() {
        dispose();
    }

    @Override
    public void dispose() {
        if (levelRenderer != null) {
            levelRenderer.dispose();
            levelRenderer = null;
        }
        if (hudRenderer != null) {
            hudRenderer.dispose();
            hudRenderer = null;
        }
    }

    /** Escape or the Android back key: pause first, then return to the menu. */
    private final class BackToMenuHandler extends InputAdapter {

        @Override
        public boolean keyDown(int keycode) {
            if (keycode != Input.Keys.ESCAPE && keycode != Input.Keys.BACK) {
                return false;
            }
            if (!game.backKeyFilter().accept()) {
                // Second report of the same back press (see BackKeyFilter).
                return true;
            }
            // The Android back gesture is delivered on the UI thread;
            // the simulation and screen changes (which create GL
            // resources) must only be touched on the render thread.
            Gdx.app.postRunnable(GameScreen.this::onBack);
            return true;
        }
    }

    /** Plays sound effects and persists highscores and progress. */
    private final class SoundAndProgressListener implements GameEventListener {

        @Override
        public void onCollectiblePicked() {
            game.sounds().play(SoundEffect.COLLECT);
        }

        @Override
        public void onEnergyPicked() {
            game.sounds().play(SoundEffect.ENERGY);
        }

        @Override
        public void onEnemyDefeated() {
            game.sounds().play(SoundEffect.ENEMY_DOWN);
            game.haptics().perform(HapticEffect.LIGHT);
        }

        @Override
        public void onPlayerHit() {
            game.sounds().play(SoundEffect.PLAYER_HIT);
            game.haptics().perform(HapticEffect.HIT);
        }

        @Override
        public void onLevelComplete() {
            game.sounds().play(SoundEffect.LEVEL_COMPLETE);
            game.haptics().perform(HapticEffect.SUCCESS);
            game.progress().unlockLevel(levelNumber + 1);
            if (levelNumber >= MazeFluxGame.LEVEL_COUNT) {
                submitScoreOnce();
            }
        }

        @Override
        public void onGameOver() {
            submitScoreOnce();
        }
    }
}
