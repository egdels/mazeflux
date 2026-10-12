package de.mazeflux.desktop;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.ScreenUtils;

import de.mazeflux.core.MazeFluxGame;
import de.mazeflux.core.level.Level;
import de.mazeflux.core.level.LevelParser;
import de.mazeflux.core.render.HudRenderer;
import de.mazeflux.core.render.LevelRenderer;
import de.mazeflux.core.render.UiFont;
import de.mazeflux.core.sim.AutoPilot;
import de.mazeflux.core.sim.DifficultySettings;
import de.mazeflux.core.sim.GameSimulation;

/**
 * Watchable desktop solver: opens a window and lets the
 * {@link AutoPilot} play through all shipped levels one after another,
 * demonstrating live that every level is solvable. A completed level
 * automatically advances to the next one (lives and score carry over);
 * after a game over the same level is retried with a different enemy
 * seed. Progress is also logged to the console.
 *
 * Usage: {@code gradlew :desktop:runSolver} (optional arguments:
 * {@code [startLevel] [speedFactor]}, e.g. {@code 3 2.0} to start at
 * level 3 at double speed).
 */
public final class SolverLauncher {

    private SolverLauncher() {
    }

    public static void main(String[] args) {
        int startLevel = args.length > 0 ? Integer.parseInt(args[0]) : 1;
        float speed = args.length > 1 ? Float.parseFloat(args[1]) : 1f;
        Lwjgl3ApplicationConfiguration configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setTitle(MazeFluxGame.NAME + " Solver");
        // Portrait-like window matching the Android target orientation.
        configuration.setWindowedMode(432, 768);
        configuration.setForegroundFPS(60);
        new Lwjgl3Application(new SolverApp(startLevel, speed), configuration);
    }

    /** The autoplay application driven by the {@link AutoPilot}. */
    static final class SolverApp extends ApplicationAdapter {

        /** Dark network-blue background behind the maze (as in the game). */
        private static final Color BACKGROUND = new Color(0.04f, 0.06f, 0.12f, 1f);

        /** Pause on the completed level before the next one starts. */
        private static final float LEVEL_COMPLETE_PAUSE_SECONDS = 1.5f;

        private final int startLevel;
        private final float speed;

        private LevelRenderer levelRenderer;
        private HudRenderer hudRenderer;
        private Level level;
        private GameSimulation simulation;
        private AutoPilot autoPilot;
        private int levelNumber;
        private long seed;
        private float accumulator;
        private float completePause;
        private boolean allSolved;

        SolverApp(int startLevel, float speed) {
            this.startLevel = Math.max(1, Math.min(MazeFluxGame.LEVEL_COUNT, startLevel));
            this.speed = Math.max(0.1f, speed);
        }

        @Override
        public void create() {
            levelRenderer = new LevelRenderer();
            hudRenderer = new HudRenderer();
            startLevel(startLevel, GameSimulation.MAX_LIVES, 0);
        }

        /** Loads and starts the given level with the given lives and score. */
        private void startLevel(int number, int lives, int score) {
            levelNumber = number;
            accumulator = 0f;
            completePause = 0f;
            String levelText = Gdx.files.internal(
                    MazeFluxGame.levelPath(number)).readString("UTF-8");
            level = new LevelParser().parse(levelText);
            simulation = new GameSimulation(level, seed,
                    DifficultySettings.forLevel(number), lives, score);
            autoPilot = new AutoPilot(level, seed);
            Gdx.graphics.setTitle(MazeFluxGame.NAME + " Solver - Level "
                    + number + "/" + MazeFluxGame.LEVEL_COUNT + " (seed " + seed + ")");
            Gdx.app.log("Solver", "Level " + number + " started (seed " + seed
                    + ", lives " + simulation.lives() + ", score " + simulation.score() + ")");
        }

        @Override
        public void render() {
            float delta = Gdx.graphics.getDeltaTime();
            update(delta);
            ScreenUtils.clear(BACKGROUND);
            levelRenderer.render(level, simulation, delta, 0f, 0f,
                    Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
            hudRenderer.render(simulation,
                    Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        }

        /**
         * Advances the simulation on its fixed timestep, feeding the
         * auto pilot's decision into every single step so the solver
         * stays reliable even at raised speed factors.
         */
        private void update(float delta) {
            if (allSolved) {
                return;
            }
            switch (simulation.state()) {
                case READY:
                case RUNNING:
                    accumulator += Math.min(delta, 0.25f) * speed;
                    while (accumulator >= GameSimulation.STEP_SECONDS
                            && simulation.state().isActive()) {
                        autoPilot.steer(simulation);
                        simulation.step();
                        accumulator -= GameSimulation.STEP_SECONDS;
                    }
                    break;
                case LEVEL_COMPLETE:
                    completePause += delta;
                    if (completePause < LEVEL_COMPLETE_PAUSE_SECONDS) {
                        return;
                    }
                    Gdx.app.log("Solver", "Level " + levelNumber + " SOLVED (score "
                            + simulation.score() + ", lives " + simulation.lives() + ")");
                    if (levelNumber < MazeFluxGame.LEVEL_COUNT) {
                        startLevel(levelNumber + 1,
                                simulation.lives(), simulation.score());
                    } else {
                        allSolved = true;
                        Gdx.graphics.setTitle(MazeFluxGame.NAME
                                + " Solver - ALL " + MazeFluxGame.LEVEL_COUNT
                                + " LEVELS SOLVED");
                        Gdx.app.log("Solver", "ALL " + MazeFluxGame.LEVEL_COUNT
                                + " LEVELS SOLVED (final score " + simulation.score() + ")");
                    }
                    break;
                case GAME_OVER:
                    seed++;
                    Gdx.app.log("Solver", "Level " + levelNumber
                            + " failed, retrying with seed " + seed);
                    startLevel(levelNumber, GameSimulation.MAX_LIVES, 0);
                    break;
                default:
                    break;
            }
        }

        @Override
        public void dispose() {
            if (levelRenderer != null) {
                levelRenderer.dispose();
            }
            if (hudRenderer != null) {
                hudRenderer.dispose();
            }
            UiFont.disposeShared();
        }
    }
}
