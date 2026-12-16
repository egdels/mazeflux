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
import de.mazeflux.core.render.Art;
import de.mazeflux.core.render.Brush;
import de.mazeflux.core.render.Effects;
import de.mazeflux.core.render.Figures;
import de.mazeflux.core.render.Hud;
import de.mazeflux.core.render.Palette;
import de.mazeflux.core.render.SafeInsets;
import de.mazeflux.core.render.UiFont;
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
 * Back (or Escape) pauses; the pause card leads on or to the menu.
 * After a game over the card offers the same level again, a new game
 * from level 1, or the menu.
 */
public final class GameScreen extends ScreenAdapter {

    /** Card buttons only react after the game-over card was visible this long. */
    static final float CONTINUE_DELAY_SECONDS = 0.8f;
    /** How long the level-clear card is shown before the next level starts. */
    static final float CLEAR_SECONDS = 3.0f;
    /** Countdown after leaving the pause, so the player can get ready. */
    static final float RESUME_SECONDS = 1.2f;
    /** Freeze when the player is caught, so the hit registers. */
    static final float HIT_STOP_SECONDS = 0.08f;
    /** The level-clear card can be tapped away after this long. */
    static final float CLEAR_TAP_SECONDS = 1.0f;

    /** What the back key does in a given state. */
    enum BackAction {
        PAUSE,
        IGNORE,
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
    private Hud.Card card;
    private int cardKey;
    private Hud.Button pressedButton;
    /** The card button chosen with the keyboard, -1 until a key is used. */
    private int keyFocus = -1;
    /** The state the keyboard focus belongs to; another state clears it. */
    private GameState keyFocusState;
    private float time;
    private boolean scoreSubmitted;
    private boolean newBest;
    private int bestAtStart;
    private boolean burstShown;
    private float trailTimer;
    private float resumeLeft;
    private float hitStop;
    private float confettiLeft;
    private AutoPlayer autoPlayer;

    /** Statistics of the current level for the level-clear card. */
    private int levelStartScore;
    private int bestFlow;
    private int gemsShown;
    private int gemsEaten;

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
                new CardInput(),
                new CardKeys(),
                new KeyboardController(this::requestDirection, this::onMenuKey),
                new SwipeInput(this::requestDirection, this::onTap)));
    }

    /** @return the running simulation, for automated trial runs */
    public GameSimulation simulation() {
        return simulation;
    }

    private void requestDirection(Direction direction) {
        // While paused a swipe only queues the direction; it does not
        // resume, so a stray touch cannot restart the chase.
        simulation.requestDirection(direction);
    }

    private void onTap(float x, float y) {
        float height = Gdx.graphics.getHeight();
        if (simulation.state() == GameState.LEVEL_CLEAR
                && simulation.stateTime() >= CLEAR_TAP_SECONDS) {
            nextLevel();
            return;
        }
        if (layout != null && Hud.showPause(simulation.state())
                && layout.pauseButton.contains(x, height - y)) {
            if (simulation.state() == GameState.PAUSED) {
                startResume();
            } else if (simulation.state().isActive()) {
                simulation.pause();
            }
        }
    }

    private void onMenuKey() {
        if (simulation.state() == GameState.PAUSED) {
            startResume();
        } else if (simulation.state().isActive()) {
            simulation.pause();
        } else if (simulation.state() == GameState.LEVEL_CLEAR
                && simulation.stateTime() >= CLEAR_TAP_SECONDS) {
            nextLevel();
        } else if (card != null && !card.buttons().isEmpty()) {
            for (Hud.Button button : card.buttons()) {
                if (button.primary) {
                    perform(button.action);
                    return;
                }
            }
        }
    }

    /** Leaving the pause starts a short countdown before the game moves again. */
    private void startResume() {
        if (resumeLeft <= 0f) {
            resumeLeft = RESUME_SECONDS;
        }
    }

    private void perform(Hud.Action action) {
        switch (action) {
            case RESUME:
                startResume();
                break;
            case MENU:
                submitScoreOnce();
                game.showMenu();
                break;
            case RETRY:
                // The same level again as a new run: three lives, no points,
                // so continuing cannot pile up scores in the best list.
                bestAtStart = Math.max(bestAtStart, simulation.score());
                startLevel(levelNumber, GameSimulation.STARTING_LIVES, 0);
                break;
            case RESTART_LEVEL:
                // The level from its start with the lives left now; the
                // points scored in it are lost.
                startLevel(levelNumber, simulation.lives(), levelStartScore);
                break;
            case TOGGLE_SOUND:
                game.settings().toggleSound();
                break;
            case NEW_GAME:
                bestAtStart = Math.max(bestAtStart, simulation.score());
                startLevel(1, GameSimulation.STARTING_LIVES, 0);
                break;
            default:
                break;
        }
    }

    /** @return what the back key does in the given state */
    static BackAction backAction(GameState state) {
        if (state.isActive()) {
            return BackAction.PAUSE;
        }
        // A stray back gesture while "Geschafft!" is shown must not end the run.
        return state == GameState.LEVEL_CLEAR ? BackAction.IGNORE : BackAction.LEAVE;
    }

    /** @return whether a card's buttons react after the card was shown this long */
    static boolean acceptsContinue(GameState state, float secondsInState) {
        return state != GameState.GAME_OVER || secondsInState >= CONTINUE_DELAY_SECONDS;
    }

    /** @return the level file (1..LEVEL_COUNT) used for the given level number */
    static int mazeOf(int levelNumber) {
        return DifficultySettings.mazeOf(levelNumber);
    }

    private static final String[] COUNTDOWN = {"0", "1", "2", "3", "4", "5", "6", "7", "8",
        "9"};

    /**
     * @return whether the level-clear card moves on by itself: never while
     *         the shade or a dialog covers the game
     */
    static boolean movesOnFromClear(boolean focused, GameState state, float stateTime) {
        return focused && state == GameState.LEVEL_CLEAR && stateTime >= CLEAR_SECONDS;
    }

    /** False while the shade or a dialog covers the game. */
    private boolean focused = true;

    private void startLevel(int number, int lives, int score) {
        levelNumber = number;
        if (score == 0) {
            scoreSubmitted = false;
            newBest = false;
        }
        String text = Gdx.files.internal(MazeFluxGame.levelPath(mazeOf(number)))
                .readString("UTF-8");
        level = de.mazeflux.core.level.LevelVariants.forLevel(new LevelParser().parse(text),
                number);
        simulation = new GameSimulation(level, game.randomSeed(),
                DifficultySettings.forLevel(number), lives, score);
        simulation.setEventListener(new Events());
        if (!focused) {
            // Started behind the shade (e.g. a tap on a card): wait paused.
            simulation.pause();
        }
        effects.clear();
        world.resetAnimation();
        burstShown = false;
        resumeLeft = 0f;
        hitStop = 0f;
        confettiLeft = 0f;
        levelStartScore = score;
        bestFlow = 0;
        gemsShown = 0;
        gemsEaten = 0;
        game.sounds().play(SoundEffect.READY, 1f, 0.8f);
    }

    /** Shakes the screen unless the player switched it off. */
    private void shake(float strength) {
        if (game.settings().shakeEnabled()) {
            effects.shake(strength);
        }
    }

    private void nextLevel() {
        startLevel(levelNumber + 1, simulation.lives(), simulation.score());
    }

    private void onBack() {
        switch (backAction(simulation.state())) {
            case PAUSE:
                simulation.pause();
                resumeLeft = 0f;
                return;
            case IGNORE:
                return;
            default:
                if (simulation.state() == GameState.PAUSED && resumeLeft > 0f) {
                    // Back during the countdown: stay paused.
                    resumeLeft = 0f;
                    return;
                }
                submitScoreOnce();
                game.showMenu();
                break;
        }
    }

    private void submitScoreOnce() {
        if (!scoreSubmitted) {
            scoreSubmitted = true;
            int score = simulation.score();
            newBest = score > 0 && score > bestAtStart;
            game.highscores().submit(score, levelNumber);
            game.highscores().clearPending();
        }
    }

    @Override
    public void render(float delta) {
        // A long frame (level start, app switch) must not skip countdowns.
        delta = Math.min(delta, 0.1f);
        float width = Gdx.graphics.getWidth();
        float height = Gdx.graphics.getHeight();
        if (width <= 0f || height <= 0f) {
            return;
        }
        if (autoPlayer != null) {
            Direction direction = autoPlayer.decide(simulation);
            if (direction != null) {
                simulation.requestDirection(direction);
            }
        }
        if (resumeLeft > 0f) {
            resumeLeft -= delta;
            if (resumeLeft <= 0f) {
                resumeLeft = 0f;
                simulation.resume();
            }
        }
        if (hitStop > 0f) {
            hitStop -= delta;
        } else {
            simulation.advance(delta);
        }
        if (simulation.state() != GameState.PAUSED) {
            effects.update(delta);
            time += delta;
        }
        if (movesOnFromClear(focused, simulation.state(), simulation.stateTime())) {
            nextLevel();
        }
        spawnContinuousEffects(delta);

        ScreenUtils.clear(Palette.BACKGROUND);
        SafeInsets insets = SafeInsets.current();
        layout = hud.layout(width, height, insets);
        world.layout(level.tileMap(), layout.play.x, layout.play.y, layout.play.width,
                layout.play.height);
        // Spread spare height: keep room for the footer, centre the maze above it.
        float reserve = layout.side ? 0f : 80f * layout.unit;
        float spare = world.mazeBottom() - layout.play.y - reserve;
        if (spare > 0f) {
            world.layout(level.tileMap(), layout.play.x, layout.play.y, layout.play.width,
                    layout.play.height - spare / 2f);
        }
        hud.placeFooter(world.mazeBottom(), insets.bottom);
        batch.getProjectionMatrix().setToOrtho2D(0, 0, width, height);
        BitmapFont font = UiFont.shared();
        batch.begin();
        brush.begin();
        world.render(simulation, font, time);
        int best = Math.max(bestAtStart, simulation.score());
        hud.render(simulation, font, best, time);
        drawCard(font);
        if (effects.flash() > 0f) {
            brush.glow(Art.Sprite.SQUARE, width / 2f, height / 2f, width, height, 0f,
                    effects.flashColor(), effects.flash() * 0.35f);
        }
        batch.end();
    }

    /** The card for the current state, or none. */
    private void drawCard(BitmapFont font) {
        Color tint = Palette.wall(simulation.difficulty().level());
        GameState state = simulation.state();
        switch (state) {
            case PAUSED:
                hud.dim(0.75f);
                if (resumeLeft > 0f) {
                    card = null;
                    cardKey = 0;
                    drawCountdown(font, tint);
                    return;
                }
                break;
            case LEVEL_CLEAR:
                hud.dim(0.5f);
                break;
            case GAME_OVER:
                hud.dim(0.7f);
                break;
            default:
                card = null;
                cardKey = 0;
                return;
        }
        // The card is rebuilt only when its content changes, so its buttons
        // keep their identity between finger-down and finger-up.
        int key = cardKey(state);
        if (card == null || key != cardKey) {
            card = buildCard(state);
            cardKey = key;
        }
        if (keyFocusState != state) {
            keyFocus = -1;
            keyFocusState = state;
        }
        Hud.Button focused = keyFocus >= 0 && keyFocus < card.buttons().size()
                ? card.buttons().get(keyFocus) : null;
        hud.card(card, font, tint, time, pressedButton, focused);
    }

    /** @return a value that changes whenever the card for this state must change */
    private int cardKey(GameState state) {
        int key = state.ordinal() + 1;
        key = key * 31 + (game.settings().soundEnabled() ? 1 : 0);
        key = key * 31 + (simulation.stateTime() >= CLEAR_TAP_SECONDS ? 1 : 0);
        key = key * 31 + (acceptsContinue(state, simulation.stateTime()) ? 1 : 0);
        key = key * 31 + (newBest ? 1 : 0);
        key = key * 31 + levelNumber;
        return key;
    }

    private Hud.Card buildCard(GameState state) {
        Hud.Card built;
        switch (state) {
            case PAUSED:
                return new Hud.Card().title("Pause", Palette.TEXT)
                        .button("Weiter", Hud.Action.RESUME, true)
                        .button(game.settings().soundEnabled() ? "Ton: an" : "Ton: aus",
                                Hud.Action.TOGGLE_SOUND, false)
                        .button("Level neu starten", Hud.Action.RESTART_LEVEL, false)
                        .button("Hauptmenü", Hud.Action.MENU, false);
            case LEVEL_CLEAR: {
                int points = simulation.score() - levelStartScore;
                built = new Hud.Card().title("Geschafft!", Palette.ACCENT).high()
                        .figure(Figures.Mood.HAPPY)
                        .big("+" + points, Palette.TEXT)
                        .line("Bester Flow \u00d7" + (bestFlow + 1), Palette.PLAYER)
                        .line("Weiter: Level " + (levelNumber + 1), Palette.wall(levelNumber + 1));
                if (gemsShown > 0) {
                    built.gems(gemsEaten, gemsShown);
                }
                if (simulation.stateTime() >= CLEAR_TAP_SECONDS) {
                    built.hint("Tippen zum Weiterspielen");
                }
                return built;
            }
            default: {
                built = new Hud.Card().title("Spiel vorbei", Palette.TEXT)
                        .figure(Figures.Mood.HURT)
                        .big(String.valueOf(simulation.score()), Palette.ACCENT);
                if (newBest) {
                    built.line("Neuer Rekord!", Palette.PLAYER);
                } else {
                    built.line("Rekord: " + Math.max(bestAtStart, simulation.score()),
                            Palette.TEXT_DIM);
                }
                built.line("Erreicht: Level " + levelNumber, Palette.TEXT_DIM);
                if (acceptsContinue(GameState.GAME_OVER, simulation.stateTime())) {
                    if (levelNumber > 1) {
                        built.button("Nochmal ab Level " + levelNumber, Hud.Action.RETRY, true);
                        built.button("Neues Spiel ab Level 1", Hud.Action.NEW_GAME, false);
                    } else {
                        built.button("Nochmal", Hud.Action.RETRY, true);
                    }
                    built.button("Hauptmenü", Hud.Action.MENU, false);
                }
                return built;
            }
        }
    }

    private void drawCountdown(BitmapFont font, Color tint) {
        float u = layout.unit;
        float cx = layout.play.x + layout.play.width / 2f;
        float cy = layout.play.y + layout.play.height / 2f;
        int number = (int) Math.ceil(resumeLeft / RESUME_SECONDS * 3f);
        float phase = (resumeLeft / RESUME_SECONDS * 3f) % 1f;
        float size = 40f * u * (0.9f + 0.3f * phase);
        brush.glow(Art.Sprite.GLOW, cx, cy, 160f * u, tint, 0.5f);
        brush.glow(Art.Sprite.RING, cx, cy, 120f * u * (1.2f - phase * 0.4f), Palette.ACCENT,
                0.6f * phase);
        brush.outlinedText(font, COUNTDOWN[Math.min(9, Math.max(1, number))], cx, cy, size,
                Palette.ACCENT, 1f);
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
        if (confettiLeft > 0f) {
            confettiLeft -= delta;
            trailTimer -= delta;
            if (trailTimer <= 0f) {
                trailTimer = 0.04f;
                float x = (float) Math.random() * level.tileMap().width();
                float y = (float) Math.random() * level.tileMap().height() * 0.7f;
                int pick = (int) (Math.random() * 4);
                Color color = pick == 0 ? Palette.ACCENT : pick == 1 ? Palette.PLAYER
                        : pick == 2 ? Palette.wall(levelNumber) : Palette.orb(levelNumber);
                effects.explode(x, y, color, 16, 6f,
                        0.4f);
            }
        }
    }

    @Override
    public void pause() {
        if (simulation != null) {
            if (simulation.state().isActive()) {
                simulation.pause();
            }
            resumeLeft = 0f;
            // If the app is closed in the background, the run's score is
            // not lost: it is merged into the best list on the next start.
            if (!scoreSubmitted && simulation.score() > 0) {
                game.highscores().savePending(simulation.score(), levelNumber);
            }
        }
    }

    /**
     * The window lost focus (notification shade, dialog): stop the game,
     * and do not move on from the level-clear card until it is back.
     */
    public void focusLost() {
        focused = false;
        if (simulation == null) {
            return;
        }
        if (simulation.state().isActive()) {
            simulation.pause();
        }
        // Also stops a running resume countdown behind the shade.
        resumeLeft = 0f;
    }

    /** The window has the focus again; a paused game stays paused. */
    public void focusGained() {
        focused = true;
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

    /** Taps on the buttons of the current card (release inside the same button). */
    private final class CardInput extends InputAdapter {

        private int pointerDown = -1;

        private Hud.Button at(int screenX, int screenY) {
            if (card == null
                    || !acceptsContinue(simulation.state(), simulation.stateTime())) {
                return null;
            }
            float yUp = Gdx.graphics.getHeight() - screenY;
            for (Hud.Button button : card.buttons()) {
                if (button.box.contains(screenX, yUp)) {
                    return button;
                }
            }
            return null;
        }

        @Override
        public boolean touchDown(int screenX, int screenY, int pointer, int button) {
            Hud.Button hit = at(screenX, screenY);
            if (hit == null || pointerDown >= 0) {
                return false;
            }
            pressedButton = hit;
            pointerDown = pointer;
            return true;
        }

        @Override
        public boolean touchCancelled(int screenX, int screenY, int pointer, int button) {
            if (pointer == pointerDown) {
                pointerDown = -1;
                pressedButton = null;
                return true;
            }
            return false;
        }

        @Override
        public boolean touchUp(int screenX, int screenY, int pointer, int button) {
            if (pointer != pointerDown) {
                return false;
            }
            pointerDown = -1;
            Hud.Button hit = at(screenX, screenY);
            Hud.Button was = pressedButton;
            pressedButton = null;
            if (hit != null && was != null && hit.action == was.action) {
                game.sounds().play(SoundEffect.MENU);
                perform(hit.action);
            }
            return true;
        }
    }

    /**
     * @return the button index the keyboard moves to: from no focus to the
     *         primary button, else {@code step} on, wrapping around
     */
    static int moveKeyFocus(int current, int count, int primary, int step) {
        if (count <= 0) {
            return -1;
        }
        if (current < 0 || current >= count) {
            return Math.max(0, primary);
        }
        return Math.floorMod(current + step, count);
    }

    /**
     * Keyboard on a card with buttons: the cursor keys (or WASD) move a
     * highlight between the buttons, Enter or Space presses the one
     * highlighted (the primary one before any key moved). Enter also goes
     * on from the level-clear card, as Space does.
     */
    private final class CardKeys extends InputAdapter {

        @Override
        public boolean keyDown(int keycode) {
            boolean enter = keycode == Input.Keys.ENTER || keycode == Input.Keys.NUMPAD_ENTER;
            if (card == null || card.buttons().isEmpty()
                    || !acceptsContinue(simulation.state(), simulation.stateTime())) {
                if (enter && simulation.state() == GameState.LEVEL_CLEAR) {
                    onMenuKey();
                    return true;
                }
                return false;
            }
            List<Hud.Button> buttons = card.buttons();
            int primary = 0;
            for (int i = 0; i < buttons.size(); i++) {
                if (buttons.get(i).primary) {
                    primary = i;
                    break;
                }
            }
            Direction direction = KeyboardController.directionForKey(keycode);
            if (direction != null) {
                int step = direction == Direction.UP || direction == Direction.LEFT ? -1 : 1;
                keyFocusState = simulation.state();
                keyFocus = moveKeyFocus(keyFocus, buttons.size(), primary, keyFocus < 0 ? 0 : step);
                game.sounds().play(SoundEffect.MENU, 1.2f, 0.4f);
                return true;
            }
            if (enter || keycode == Input.Keys.SPACE) {
                int chosen = keyFocus >= 0 && keyFocus < buttons.size() ? keyFocus : primary;
                game.sounds().play(SoundEffect.MENU);
                perform(buttons.get(chosen).action);
                return true;
            }
            return false;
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
            Gdx.app.postRunnable(() -> {
                // The screen may have been left before the runnable runs.
                if (game.getScreen() == GameScreen.this) {
                    onBack();
                }
            });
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
                hud.flowUp(time);
            }
            flow = flowLevel;
            bestFlow = Math.max(bestFlow, flowLevel);
        }

        @Override
        public void onFlowBroken(int previousLevel) {
            hud.flowBroken(time);
            // The flow fades one level at a time: each step a lower tone.
            game.sounds().play(SoundEffect.FLOW_UP, 0.45f + 0.08f * previousLevel, 0.35f);
            flow = 0;
        }

        @Override
        public void onHuntingStarted() {
            effects.popup(simulation.player().x(), simulation.player().y() - 0.6f,
                    "Endspurt!", Palette.enemy(EnemyType.BRUTE), 0.9f);
        }

        @Override
        public void onOrbEaten(float x, float y) {
            effects.explode(x, y, Palette.orb(levelNumber), 16, 4f, 0.3f);
            effects.flash(Palette.orb(levelNumber), 0.6f);
            game.sounds().play(SoundEffect.ORB);
            game.haptics().perform(HapticEffect.LIGHT);
        }

        @Override
        public void onEnemyEaten(float x, float y, EnemyType type, int points) {
            effects.explode(x, y, Palette.enemy(type), 20, 6f, 0.35f);
            effects.popup(x, y, String.valueOf(points), Palette.ACCENT, 1.1f);
            shake(0.35f);
            float pitch = 1f + 0.15f * Math.max(0, Integer.numberOfTrailingZeros(points / 250));
            game.sounds().play(SoundEffect.EAT_ENEMY, pitch, 1f);
            game.haptics().perform(HapticEffect.LIGHT);
        }

        @Override
        public void onGemAppeared(float x, float y) {
            gemsShown++;
            effects.explode(x, y, Color.WHITE, 10, 3f, 0.25f);
            game.sounds().play(SoundEffect.GEM_APPEARS, 1f, 0.7f);
        }

        @Override
        public void onGemEaten(float x, float y, int points) {
            gemsEaten++;
            effects.explode(x, y, Palette.ACCENT, 18, 5f, 0.3f);
            effects.popup(x, y, String.valueOf(points), Palette.ACCENT, 1.1f);
            game.sounds().play(SoundEffect.GEM);
        }

        @Override
        public void onPlayerCaught(float x, float y) {
            hitStop = HIT_STOP_SECONDS;
            shake(0.9f);
            effects.flash(Palette.enemy(EnemyType.BRUTE), 0.7f);
            game.sounds().play(SoundEffect.CAUGHT);
            game.haptics().perform(HapticEffect.HIT);
            flow = 0;
        }

        @Override
        public void onExtraLife() {
            effects.popup(simulation.player().x(), simulation.player().y() - 0.8f,
                    "+1 Leben", Palette.PLAYER, 1f);
            game.sounds().play(SoundEffect.EXTRA_LIFE);
        }

        @Override
        public void onLevelCleared() {
            effects.flash(Color.WHITE, 0.6f);
            confettiLeft = 1.4f;
            game.sounds().play(SoundEffect.LEVEL_CLEAR);
            game.haptics().perform(HapticEffect.SUCCESS);
            game.progress().levelCleared(mazeOf(levelNumber),
                    simulation.score() - levelStartScore);
            flow = 0;
        }

        @Override
        public void onGameOver() {
            submitScoreOnce();
            game.sounds().play(SoundEffect.GAME_OVER);
        }
    }
}
