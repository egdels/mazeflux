package de.mazeflux.desktop;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.utils.ScreenUtils;

import de.mazeflux.core.MazeFluxGame;
import de.mazeflux.core.screens.GameScreen;
import de.mazeflux.core.sim.AutoPlayer;
import de.mazeflux.core.sim.Direction;

/**
 * Runs the real game in a hidden window with a fixed frame time and
 * saves screenshots, for automated checks of how the game looks and
 * plays. Not part of the release.
 *
 * <pre>
 * ./gradlew desktop:trial -Ptrial="--out /tmp/shots --level 3 --auto 1 --shots 1,4,9"
 * </pre>
 *
 * Options: {@code --out DIR} (required), {@code --size WxH} in pixels
 * (default 1080x2340), {@code --density D} (default 2.75, a phone),
 * {@code --level N} (start the game; without it the menu is shown),
 * {@code --auto M} (the computer plays with caution margin M),
 * {@code --seed S}, {@code --shots t1,t2,...} (seconds of game time),
 * {@code --steer t:DIR,...} (direction wishes at given seconds) and
 * {@code --tap t:X:Y[:HOLD],...} (taps at pixel positions, origin top left; the
 * finger is lifted after HOLD seconds, default 0.1) and {@code --key t:NAME,...}
 * (key presses at given seconds, names as libGDX writes them: Up, Down,
 * Left, Right, Space, Enter, Escape, P).
 */
public final class TrialLauncher {

    private TrialLauncher() {
    }

    public static void main(String[] args) {
        Options options = Options.parse(args);
        System.setProperty("mazeflux.density", String.valueOf(options.density));
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("MazeFlux trial");
        config.setWindowedMode(options.width, options.height);
        config.setHdpiMode(com.badlogic.gdx.graphics.glutils.HdpiMode.Pixels);
        config.setInitialVisible(false);
        config.setResizable(false);
        config.setForegroundFPS(0);
        config.useVsync(false);
        // Every run starts with fresh progress and an empty best list, so
        // screenshots do not depend on earlier runs.
        java.io.File prefs = new java.io.File(System.getProperty("user.home"), ".mazeflux-trial");
        java.io.File[] old = prefs.listFiles();
        if (old != null) {
            for (java.io.File file : old) {
                file.delete();
            }
        }
        config.setPreferencesConfig(".mazeflux-trial", com.badlogic.gdx.Files.FileType.External);
        new Lwjgl3Application(new TrialGame(options), config);
    }

    /** Parsed command line. */
    static final class Options {
        File out;
        int width = 1080;
        int height = 2340;
        float density = 2.75f;
        int level;
        int autoMargin = -1;
        long seed = 1L;
        final List<Float> shots = new ArrayList<>();
        final List<Float> steerTimes = new ArrayList<>();
        final List<Direction> steerDirections = new ArrayList<>();
        final List<float[]> taps = new ArrayList<>();
        final List<Float> keyTimes = new ArrayList<>();
        final List<Integer> keyCodes = new ArrayList<>();

        static Options parse(String[] args) {
            Options o = new Options();
            if (args.length % 2 != 0) {
                throw new IllegalArgumentException(
                        "every option needs a value: " + args[args.length - 1]);
            }
            for (int i = 0; i < args.length - 1; i += 2) {
                String value = args[i + 1];
                switch (args[i]) {
                    case "--out":
                        o.out = new File(value);
                        break;
                    case "--size": {
                        String[] parts = value.split("x");
                        o.width = Integer.parseInt(parts[0]);
                        o.height = Integer.parseInt(parts[1]);
                        break;
                    }
                    case "--density":
                        o.density = Float.parseFloat(value);
                        break;
                    case "--level":
                        o.level = Integer.parseInt(value);
                        break;
                    case "--auto":
                        o.autoMargin = Integer.parseInt(value);
                        break;
                    case "--seed":
                        o.seed = Long.parseLong(value);
                        break;
                    case "--shots":
                        for (String s : value.split(",")) {
                            o.shots.add(Float.parseFloat(s));
                        }
                        break;
                    case "--steer":
                        for (String s : value.split(",")) {
                            String[] parts = s.split(":");
                            o.steerTimes.add(Float.parseFloat(parts[0]));
                            o.steerDirections.add(Direction.valueOf(parts[1]));
                        }
                        break;
                    case "--tap":
                        for (String s : value.split(",")) {
                            String[] parts = s.split(":");
                            float hold = parts.length > 3 ? Float.parseFloat(parts[3]) : 0.1f;
                            o.taps.add(new float[] {Float.parseFloat(parts[0]),
                                Float.parseFloat(parts[1]), Float.parseFloat(parts[2]), hold});
                        }
                        break;
                    case "--key":
                        for (String s : value.split(",")) {
                            String[] parts = s.split(":");
                            int code = Input.Keys.valueOf(parts[1]);
                            if (code < 0) {
                                throw new IllegalArgumentException("unknown key " + parts[1]);
                            }
                            o.keyTimes.add(Float.parseFloat(parts[0]));
                            o.keyCodes.add(code);
                        }
                        break;
                    default:
                        throw new IllegalArgumentException("unknown option " + args[i]);
                }
            }
            if (o.out == null) {
                throw new IllegalArgumentException("--out is required");
            }
            if (o.shots.isEmpty()) {
                o.shots.add(1f);
            }
            return o;
        }
    }

    /** The game with fixed frame time, scripted input and screenshots. */
    static final class TrialGame extends MazeFluxGame {

        private static final float FRAME = 1f / 60f;
        private final Options options;
        private float time;
        private int shotIndex;
        private int steerIndex;
        private int tapIndex;
        private int keyIndex;

        TrialGame(Options options) {
            this.options = options;
        }

        @Override
        public void create() {
            super.create();
            options.out.mkdirs();
            if (options.level > 0) {
                startGame(options.level);
            }
        }

        @Override
        public AutoPlayer autoPlayer() {
            return options.autoMargin >= 0 ? new AutoPlayer(options.autoMargin) : null;
        }

        @Override
        public long randomSeed() {
            return options.seed;
        }

        private final List<float[]> pendingUps = new ArrayList<>();

        @Override
        public void render() {
            Screen screen = getScreen();
            while (steerIndex < options.steerTimes.size()
                    && options.steerTimes.get(steerIndex) <= time) {
                if (screen instanceof GameScreen) {
                    ((GameScreen) screen).simulation()
                            .requestDirection(options.steerDirections.get(steerIndex));
                }
                steerIndex++;
            }
            while (tapIndex < options.taps.size() && options.taps.get(tapIndex)[0] <= time) {
                float[] tap = options.taps.get(tapIndex);
                int x = Math.round(tap[1]);
                int y = Math.round(tap[2]);
                if (Gdx.input.getInputProcessor() != null) {
                    // Finger down now, up after the hold time: like a real
                    // tap, press and release fall into different frames.
                    Gdx.input.getInputProcessor().touchDown(x, y, 0, 0);
                    pendingUps.add(new float[] {time + tap[3], x, y});
                }
                tapIndex++;
            }
            while (keyIndex < options.keyTimes.size() && options.keyTimes.get(keyIndex) <= time) {
                if (Gdx.input.getInputProcessor() != null) {
                    int code = options.keyCodes.get(keyIndex);
                    Gdx.input.getInputProcessor().keyDown(code);
                    Gdx.input.getInputProcessor().keyUp(code);
                }
                keyIndex++;
            }
            for (int i = pendingUps.size() - 1; i >= 0; i--) {
                float[] up = pendingUps.get(i);
                if (up[0] <= time) {
                    pendingUps.remove(i);
                    if (Gdx.input.getInputProcessor() != null) {
                        Gdx.input.getInputProcessor().touchUp((int) up[1], (int) up[2], 0, 0);
                    }
                }
            }
            // A tap may have switched screens: render the current one.
            screen = getScreen();
            if (screen != null) {
                screen.render(FRAME);
            }
            time += FRAME;
            if (shotIndex < options.shots.size() && time >= options.shots.get(shotIndex)) {
                save(String.format(java.util.Locale.ROOT, "shot_%02d_%05.1fs.png", shotIndex,
                        time));
                shotIndex++;
                if (shotIndex >= options.shots.size()) {
                    Gdx.app.exit();
                }
            }
        }

        private void save(String name) {
            int w = Gdx.graphics.getBackBufferWidth();
            int h = Gdx.graphics.getBackBufferHeight();
            byte[] pixels = ScreenUtils.getFrameBufferPixels(0, 0, w, h, true);
            for (int i = 3; i < pixels.length; i += 4) {
                pixels[i] = (byte) 255;
            }
            Pixmap pixmap = new Pixmap(w, h, Pixmap.Format.RGBA8888);
            pixmap.getPixels().put(pixels).flip();
            PixmapIO.writePNG(Gdx.files.absolute(new File(options.out, name).getAbsolutePath()),
                    pixmap);
            pixmap.dispose();
            System.out.println("saved " + name);
        }
    }
}
