package de.mazeflux.core.screens;

import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.ScreenUtils;

import de.mazeflux.core.MazeFluxGame;
import de.mazeflux.core.audio.SoundEffect;
import de.mazeflux.core.haptics.HapticEffect;
import de.mazeflux.core.input.KeyboardController;
import de.mazeflux.core.input.SwipeInput;
import de.mazeflux.core.level.Level;
import de.mazeflux.core.level.LevelParser;
import de.mazeflux.core.render.Brush;
import de.mazeflux.core.render.Effects;
import de.mazeflux.core.render.Hud;
import de.mazeflux.core.render.Palette;
import de.mazeflux.core.render.SafeInsets;
import de.mazeflux.core.render.UiFont;
import de.mazeflux.core.render.UiScale;
import de.mazeflux.core.render.WorldRenderer;
import de.mazeflux.core.sim.AutoPlayer;
import de.mazeflux.core.sim.DifficultySettings;
import de.mazeflux.core.sim.Direction;
import de.mazeflux.core.sim.EnemyType;
import de.mazeflux.core.sim.GameEventListener;
import de.mazeflux.core.sim.GameSimulation;
import de.mazeflux.core.sim.GameState;

/**
 * The game itself. A run goes from level to level on its own; after
 * the tenth maze the mazes repeat with the difficulty still rising.
 * Back (or Escape) pauses first and leaves to the menu when pressed
 * again; after a game over a tap starts the level again.
 */
public final class GameScreen extends ScreenAdapter {

    /** Taps only continue after the game-over message was visible this long. */
    static final float CONTINUE_DELAY_SECONDS = 0.8f;
    /** How long "GESCHAFFT!" is shown before the next level starts. */
    static final float CLEAR_SECONDS = 2.2f;

    /** What the back key does in a given state. */
    enum BackAction {
        PAUSE,
        LEAVE
    }

    private final MazeFluxGame game;
    private int levelNumber;
    private Level level;
    private GameSimulation simulation;
    private SpriteBatch batch;
    private Brush brush;
    private Effects effects;
    private WorldRenderer world;
    private Hud hud;
    private Hud.Layout layout;
    private float time;
    private boolean scoreSubmitted;
    private boolean newBest;
    private int bestAtStart;
    private boolean burstShown;
    private float trailTimer;
    private AutoPlayer autoPlayer;

    public GameScreen(MazeFluxGame game, int startLevel) {
        this.game = game;
        this.levelNumber = startLevel;
    }

    @Override
    public void show() {
        batch = new SpriteBatch();
        brush = new Brush(batch, game.art());
        effects = new Effects();
        world = new WorldRenderer(brush, effects);
        hud = new Hud(brush);
        autoPlayer = game.autoPlayer();
        List<Integer> scores = game.highscores().highscores();
        bestAtStart = scores.isEmpty() ? 0 : scores.get(0);
        startLevel(levelNumber, GameSimulation.STARTING_LIVES, 0);
        Gdx.input.setInputProcessor(new InputMultiplexer(
                new BackHandler(),
                new KeyboardController(this::requestDirection, this::onMenuKey),
                new SwipeInput(this::requestDirection, this::onTap)));
    }

    /** @return the running simulation, for automated trial runs */
    public GameSimulation simulation() {
        return simulation;
    }

    private void requestDirection(Direction direction) {
        if (simulation.state() == GameState.PAUSED) {
            simulation.resume();
        }
        simulation.requestDirection(direction);
    }

    private void onTap(float x, float y) {
        float height = Gdx.graphics.getHeight();
        if (layout != null && layout.pauseButton.contains(x, height - y)
                && (simulation.state().isActive() || simulation.state() == GameState.PAUSED)) {
            simulation.togglePause();
            return;
        }
        continueAfterMessage();
    }

    private void onMenuKey() {
        if (simulation.state().isActive() || simulation.state() == GameState.PAUSED) {
            simulation.togglePause();
        } else {
            continueAfterMessage();
        }
    }

    private void continueAfterMessage() {
        switch (simulation.state()) {
            case PAUSED:
                simulation.resume();
                break;
            case GAME_OVER:
                if (acceptsContinue(GameState.GAME_OVER, simulation.stateTime())) {
                    bestAtStart = Math.max(bestAtStart, simulation.score());
                    startLevel(levelNumber, GameSimulation.STARTING_LIVES, 0);
                }
                break;
            default:
                break;
        }
    }

    /** @return what the back key does in the given state */
    static BackAction backAction(GameState state) {
        return state.isActive() ? BackAction.PAUSE : BackAction.LEAVE;
    }

    /** @return whether a message may be dismissed after being shown this long */
    static boolean acceptsContinue(GameState state, float secondsInState) {
        return state != GameState.GAME_OVER || secondsInState >= CONTINUE_DELAY_SECONDS;
    }

    /** @return the level file (1..LEVEL_COUNT) used for the given level number */
    static int mazeOf(int levelNumber) {
        return (levelNumber - 1) % MazeFluxGame.LEVEL_COUNT + 1;
    }

    private void startLevel(int number, int lives, int score) {
        levelNumber = number;
        if (score == 0) {
            scoreSubmitted = false;
            newBest = false;
        }
        String text = Gdx.files.internal(MazeFluxGame.levelPath(mazeOf(number)))
                .readString("UTF-8");
        level = new LevelParser().parse(text);
        simulation = new GameSimulation(level, game.randomSeed(),
                DifficultySettings.forLevel(number), lives, score);
        simulation.setEventListener(new Events());
        effects.clear();
        burstShown = false;
        game.sounds().play(SoundEffect.READY, 1f, 0.8f);
    }

    private void onBack() {
        if (backAction(simulation.state()) == BackAction.PAUSE) {
            simulation.pause();
            return;
        }
        submitScoreOnce();
        game.showMenu();
    }

    private void submitScoreOnce() {
        if (!scoreSubmitted) {
            scoreSubmitted = true;
            int score = simulation.score();
            newBest = score > 0 && score > bestAtStart;
            game.highscores().submit(score);
        }
    }

    @Override
    public void render(float delta) {
        if (autoPlayer != null) {
            Direction direction = autoPlayer.decide(simulation);
            if (direction != null) {
                simulation.requestDirection(direction);
            }
        }
        simulation.advance(delta);
        if (simulation.state() != GameState.PAUSED) {
            effects.update(delta);
            time += delta;
        }
        if (simulation.state() == GameState.LEVEL_CLEAR
                && simulation.stateTime() >= CLEAR_SECONDS) {
            startLevel(levelNumber + 1, simulation.lives(), simulation.score());
        }
        spawnContinuousEffects(delta);

        ScreenUtils.clear(Palette.BACKGROUND);
        float width = Gdx.graphics.getWidth();
        float height = Gdx.graphics.getHeight();
        layout = Hud.layout(width, height, UiScale.factor(), SafeInsets.current());
        world.layout(level.tileMap(), layout.play.x, layout.play.y, layout.play.width,
                layout.play.height);
        batch.getProjectionMatrix().setToOrtho2D(0, 0, width, height);
        BitmapFont font = UiFont.shared();
        batch.begin();
        brush.begin();
        world.render(simulation, font, time);
        int best = Math.max(bestAtStart, simulation.score());
        hud.render(simulation, layout, font, best, time, newBest,
                acceptsContinue(simulation.state(), simulation.stateTime()));
        if (effects.flash() > 0f) {
            brush.glow(de.mazeflux.core.render.Art.Sprite.SQUARE, width / 2f, height / 2f,
                    width, height, 0f, effects.flashColor(), effects.flash() * 0.35f);
        }
        batch.end();
    }

    private void spawnContinuousEffects(float delta) {
        if (simulation.state() == GameState.DYING && simulation.stateTime() > 0.55f
                && !burstShown) {
            burstShown = true;
            effects.explode(simulation.player().x(), simulation.player().y(), Palette.PLAYER,
                    26, 5f, 0.35f);
        }
        if (simulation.state() == GameState.RUNNING && simulation.flowLevel() >= 2
                && simulation.player().isMoving()) {
            trailTimer -= delta;
            if (trailTimer <= 0f) {
                trailTimer = 0.025f;
                effects.trail(simulation.player().renderX(simulation.alpha()),
                        simulation.player().renderY(simulation.alpha()), Palette.PLAYER,
                        0.9f + 0.25f * simulation.flowLevel());
            }
        }
    }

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
        if (world != null) {
            world.dispose();
            world = null;
        }
        if (batch != null) {
            batch.dispose();
            batch = null;
        }
    }

    /** Escape or the Android back key: pause first, then return to the menu. */
    private final class BackHandler extends InputAdapter {

        @Override
        public boolean keyDown(int keycode) {
            if (keycode != Input.Keys.ESCAPE && keycode != Input.Keys.BACK) {
                return false;
            }
            if (!game.backKeyFilter().accept()) {
                return true;
            }
            // The Android back gesture arrives on the UI thread.
            Gdx.app.postRunnable(GameScreen.this::onBack);
            return true;
        }
    }

    /** Sound, effects, haptics and progress for what happens in the game. */
    private final class Events implements GameEventListener {

        private int flow;
        private boolean highDot;

        @Override
        public void onDotEaten(float x, float y, int flowLevel, int points) {
            world.onDotEaten(simulation.clock());
            effects.dot(x, y, Palette.DOT, flowLevel);
            highDot = !highDot;
            float pitch = (highDot ? 1.06f : 1f) * (1f + 0.07f * flowLevel);
            game.sounds().play(SoundEffect.DOT, pitch, 0.45f);
        }

        @Override
        public void onFlowLevelChanged(int flowLevel) {
            if (flowLevel > flow) {
                game.sounds().play(SoundEffect.FLOW_UP, 1f + 0.12f * flowLevel, 0.7f);
                effects.popup(simulation.player().x(), simulation.player().y() - 0.6f,
                        "FLOW x" + (flowLevel + 1), Palette.ACCENT, 0.9f);
            }
            flow = flowLevel;
        }

        @Override
        public void onOrbEaten(float x, float y) {
            effects.explode(x, y, Palette.ORB, 16, 4f, 0.3f);
            effects.flash(Palette.ORB, 0.6f);
            game.sounds().play(SoundEffect.ORB);
            game.haptics().perform(HapticEffect.LIGHT);
        }

        @Override
        public void onEnemyEaten(float x, float y, EnemyType type, int points) {
            effects.explode(x, y, Palette.enemy(type), 20, 6f, 0.35f);
            effects.popup(x, y, String.valueOf(points), Color.WHITE, 1.1f);
            effects.shake(0.35f);
            float pitch = 1f + 0.15f * Math.max(0, Integer.numberOfTrailingZeros(points / 250));
            game.sounds().play(SoundEffect.EAT_ENEMY, pitch, 1f);
            game.haptics().perform(HapticEffect.LIGHT);
        }

        @Override
        public void onGemAppeared(float x, float y) {
            effects.explode(x, y, Color.WHITE, 10, 3f, 0.25f);
            game.sounds().play(SoundEffect.GEM_APPEARS, 1f, 0.7f);
        }

        @Override
        public void onGemEaten(float x, float y, int points) {
            effects.explode(x, y, Palette.ACCENT, 18, 5f, 0.3f);
            effects.popup(x, y, String.valueOf(points), Palette.ACCENT, 1.1f);
            game.sounds().play(SoundEffect.GEM);
        }

        @Override
        public void onPlayerCaught(float x, float y) {
            effects.shake(0.7f);
            effects.flash(Palette.enemy(EnemyType.BRUTE), 0.7f);
            game.sounds().play(SoundEffect.CAUGHT);
            game.haptics().perform(HapticEffect.HIT);
            flow = 0;
        }

        @Override
        public void onExtraLife() {
            effects.popup(simulation.player().x(), simulation.player().y() - 0.8f,
                    "+1 LEBEN", Palette.PLAYER, 1f);
            game.sounds().play(SoundEffect.EXTRA_LIFE);
        }

        @Override
        public void onLevelCleared() {
            effects.flash(Color.WHITE, 0.6f);
            game.sounds().play(SoundEffect.LEVEL_CLEAR);
            game.haptics().perform(HapticEffect.SUCCESS);
            game.progress().unlockLevel(Math.min(mazeOf(levelNumber) + 1,
                    MazeFluxGame.LEVEL_COUNT));
            flow = 0;
        }

        @Override
        public void onGameOver() {
            submitScoreOnce();
            game.sounds().play(SoundEffect.GAME_OVER);
        }
    }
}
