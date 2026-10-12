package de.mazeflux.core.screens;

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
import de.mazeflux.core.input.KeyboardController;
import de.mazeflux.core.input.SwipeDirectionListener;
import de.mazeflux.core.level.Level;
import de.mazeflux.core.level.LevelParser;
import de.mazeflux.core.render.HudRenderer;
import de.mazeflux.core.render.LevelRenderer;
import de.mazeflux.core.render.UiScale;
import de.mazeflux.core.sim.DifficultySettings;
import de.mazeflux.core.sim.Direction;
import de.mazeflux.core.sim.GameEventListener;
import de.mazeflux.core.sim.GameSimulation;

/**
 * Session 6: the actual gameplay, previously the whole application.
 * Completing a level advances to the next one (score and lives carry
 * over) and unlocks it in the local progress; per-level
 * {@link DifficultySettings} make later levels harder. After a game
 * over the score is submitted to the local highscore list and the
 * menu action restarts the current level with a fresh score. The game
 * can be paused via P, Space or the dedicated pause button in the
 * HUD; Escape or the Android back key lead back to the main menu.
 */
public final class GameScreen extends ScreenAdapter {

    /** Dark network-blue background behind the maze. */
    private static final Color BACKGROUND = new Color(0.04f, 0.06f, 0.12f, 1f);

    private final MazeFluxGame game;

    private Level level;
    private int levelNumber;
    private GameSimulation simulation;
    private LevelRenderer levelRenderer;
    private HudRenderer hudRenderer;
    private boolean scoreSubmitted;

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
     * continues, otherwise only a tap on the dedicated pause button
     * toggles the pause. Swipes elsewhere can no longer accidentally
     * pause the game.
     */
    private boolean onTap(float x, float y) {
        switch (simulation.state()) {
            case LEVEL_COMPLETE:
            case GAME_OVER:
                onMenuAction();
                return true;
            default:
                float height = Gdx.graphics.getHeight();
                if (HudRenderer.pauseButtonBounds(Gdx.graphics.getWidth(), height,
                        UiScale.factor()).contains(x, height - y)) {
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
    }

    /**
     * Pause/continue action: toggles the pause while playing. After a
     * completed level it starts the next one (score and lives carry
     * over; after the last level the game starts again at level 1).
     * After a game over it restarts the current level with a fresh
     * score and fresh lives.
     */
    private void onMenuAction() {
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
            game.highscores().submit(simulation.score());
        }
    }

    @Override
    public void render(float delta) {
        simulation.advance(delta);
        ScreenUtils.clear(BACKGROUND);
        float width = Gdx.graphics.getWidth();
        float height = Gdx.graphics.getHeight();
        // The maze only uses the area not reserved for HUD elements,
        // so it never overlaps them in either orientation.
        Rectangle playArea = HudRenderer.playArea(width, height, UiScale.factor());
        levelRenderer.render(level, simulation, delta,
                playArea.x, playArea.y, playArea.width, playArea.height);
        hudRenderer.render(simulation, width, height);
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

    /** Escape or the Android back key pause and return to the menu. */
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
            // screen changes create GL resources and must run on the
            // render thread.
            Gdx.app.postRunnable(game::showMenu);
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
        }

        @Override
        public void onPlayerHit() {
            game.sounds().play(SoundEffect.PLAYER_HIT);
        }

        @Override
        public void onLevelComplete() {
            game.sounds().play(SoundEffect.LEVEL_COMPLETE);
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
