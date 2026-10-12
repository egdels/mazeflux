package de.mazeflux.core.render;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Disposable;

import de.mazeflux.core.sim.GameSimulation;
import de.mazeflux.core.sim.GameState;

/**
 * Session 3: minimal debug-style HUD drawn over the maze. Shows the
 * score and remaining lives, a dedicated pause button at the bottom
 * center and a centered overlay message while the game is paused or
 * finished. Uses the libGDX default bitmap font; proper UI styling
 * follows in a later session.
 */
public final class HudRenderer implements Disposable {

    private static final float MARGIN = 12f;

    /** Side length of the square pause button hit area in base pixels. */
    static final float PAUSE_BUTTON_SIZE = 56f;

    /** Height of the reserved top bar (score/lives) in portrait, base pixels. */
    static final float TOP_BAR = 48f;

    /** Width of each reserved side column in landscape, base pixels. */
    static final float SIDE_COLUMN = 170f;

    /** Darkens the maze behind pause and result overlays. */
    private static final Color DIM = new Color(0.02f, 0.03f, 0.07f, 0.72f);

    /** Color of the secondary overlay lines (score, hints). */
    private static final Color DETAIL_COLOR = new Color(0.75f, 0.85f, 0.95f, 1f);

    /** Highlight color for a new best score. */
    private static final Color HIGHLIGHT_COLOR = new Color(1f, 0.82f, 0.25f, 1f);

    /** Overlay line announcing a new best score. */
    static final String NEW_BEST_LINE = "Neuer Bestwert!";

    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = UiFont.shared();
    private final GlyphLayout layout = new GlyphLayout();
    private final Texture pixel;

    public HudRenderer() {
        Pixmap white = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        white.setColor(Color.WHITE);
        white.fill();
        pixel = new Texture(white);
        white.dispose();
    }

    /**
     * Draws score, lives and (if applicable) a state overlay.
     *
     * @param simulation   simulation providing score, lives and state
     * @param screenWidth  available width in pixels
     * @param screenHeight available height in pixels
     */
    public void render(GameSimulation simulation, float screenWidth, float screenHeight) {
        render(simulation, screenWidth, screenHeight, true, false);
    }

    /**
     * Draws score, lives and (if applicable) a state overlay with
     * details such as the reached score and what a tap does.
     *
     * @param acceptsContinue whether the continue hint of a result
     *                        overlay is shown (false during the short
     *                        delay in which taps are ignored)
     * @param newBestScore    whether the finished run set a new best score
     */
    public void render(GameSimulation simulation, float screenWidth, float screenHeight,
            boolean acceptsContinue, boolean newBestScore) {
        float uiScale = UiScale.factor();
        float margin = MARGIN * uiScale;
        batch.getProjectionMatrix().setToOrtho2D(0, 0, screenWidth, screenHeight);
        batch.begin();
        GameState state = simulation.state();
        if (dimsMaze(state)) {
            batch.setColor(DIM);
            batch.draw(pixel, 0f, 0f, screenWidth, screenHeight);
            batch.setColor(Color.WHITE);
        }
        // Keep score and lives clear of the display cutout and of the
        // status bar that appears when it is swiped in.
        SafeInsets insets = SafeInsets.current();
        font.setColor(Color.WHITE);
        UiFont.setScale(font, 1.5f * uiScale);
        float textTop = screenHeight - margin - insets.top;
        font.draw(batch, "Punkte: " + simulation.score(), margin + insets.left, textTop);
        layout.setText(font, "Leben: " + simulation.lives());
        font.draw(batch, layout, screenWidth - layout.width - margin - insets.right, textTop);
        String buttonLabel = pauseButtonLabel(simulation.state());
        if (buttonLabel != null) {
            Rectangle bounds = pauseButtonBounds(screenWidth, screenHeight, uiScale, insets);
            layout.setText(font, buttonLabel);
            font.draw(batch, layout,
                    bounds.x + (bounds.width - layout.width) / 2f,
                    bounds.y + (bounds.height + layout.height) / 2f);
        }
        String overlay = overlayText(state);
        if (overlay != null) {
            UiFont.setScale(font, 2.5f * uiScale);
            layout.setText(font, overlay);
            float titleY = (screenHeight + layout.height) / 2f + 40f * uiScale;
            font.draw(batch, layout, (screenWidth - layout.width) / 2f, titleY);
            UiFont.setScale(font, 1.3f * uiScale);
            float lineY = titleY - layout.height - 28f * uiScale;
            boolean touch = Gdx.app == null
                    || Gdx.app.getType() != Application.ApplicationType.Desktop;
            for (String line : overlayDetails(state, simulation.score(),
                    acceptsContinue, newBestScore, touch)) {
                font.setColor(NEW_BEST_LINE.equals(line) ? HIGHLIGHT_COLOR : DETAIL_COLOR);
                layout.setText(font, line);
                font.draw(batch, layout, (screenWidth - layout.width) / 2f, lineY);
                lineY -= layout.height + 18f * uiScale;
            }
            font.setColor(Color.WHITE);
        }
        batch.end();
    }

    /** @return whether the maze is darkened behind the overlay of the given state */
    static boolean dimsMaze(GameState state) {
        return state == GameState.PAUSED || state.isTerminal();
    }

    /** @return the overlay lines for a touch device (see the five-argument variant) */
    static List<String> overlayDetails(GameState state, int score,
            boolean acceptsContinue, boolean newBestScore) {
        return overlayDetails(state, score, acceptsContinue, newBestScore, true);
    }

    /**
     * @param touch true for touch devices (tap / back key), false for
     *              the keyboard controls of the desktop build
     *              (Space / Escape)
     * @return the secondary overlay lines for the given state: the
     *         reached score, a new best score and what tap and back do
     */
    static List<String> overlayDetails(GameState state, int score,
            boolean acceptsContinue, boolean newBestScore, boolean touch) {
        String continueInput = touch ? "Tippen" : "Leertaste";
        String menuHint = (touch ? "Zurück" : "Esc") + ": Hauptmenü";
        List<String> lines = new ArrayList<>();
        switch (state) {
            case PAUSED:
                lines.add(continueInput + ": weiterspielen");
                lines.add(menuHint);
                break;
            case LEVEL_COMPLETE:
            case GAME_OVER:
                lines.add("Punkte: " + score);
                if (newBestScore) {
                    lines.add(NEW_BEST_LINE);
                }
                if (acceptsContinue) {
                    lines.add(continueInput + (state == GameState.GAME_OVER
                            ? ": neuer Versuch" : ": weiter"));
                }
                lines.add(menuHint);
                break;
            default:
                break;
        }
        return lines;
    }

    /**
     * Hit area of the pause button, in HUD coordinates (origin
     * bottom-left, y growing upward). In portrait it sits at the
     * bottom center of the screen; in landscape it moves into the
     * lower part of the right side column so it never overlaps the
     * maze.
     */
    public static Rectangle pauseButtonBounds(float screenWidth, float screenHeight,
            float uiScale) {
        return pauseButtonBounds(screenWidth, screenHeight, uiScale, SafeInsets.NONE);
    }

    /** Pause button hit area that also keeps clear of the given safe insets. */
    public static Rectangle pauseButtonBounds(float screenWidth, float screenHeight,
            float uiScale, SafeInsets insets) {
        float size = PAUSE_BUTTON_SIZE * uiScale;
        if (screenWidth > screenHeight) {
            float columnCenter = screenWidth - insets.right - SIDE_COLUMN * uiScale / 2f;
            return new Rectangle(columnCenter - size / 2f, MARGIN * uiScale + insets.bottom,
                    size, size);
        }
        return new Rectangle((screenWidth - size) / 2f, insets.bottom, size, size);
    }

    /**
     * Screen area reserved for the maze so that it never overlaps the
     * HUD. In portrait the top bar (score and lives) and the bottom
     * strip (pause button) are reserved; in landscape a column on
     * each side holds the HUD elements and the maze uses the full
     * height between them.
     *
     * @param screenWidth  total width in pixels
     * @param screenHeight total height in pixels
     * @param uiScale      density-aware UI scale factor
     * @return the area (origin bottom-left) available for the maze
     */
    public static Rectangle playArea(float screenWidth, float screenHeight,
            float uiScale) {
        return playArea(screenWidth, screenHeight, uiScale, SafeInsets.NONE);
    }

    /**
     * Play area that additionally keeps the HUD bars clear of the
     * given safe insets (display cutout, swiped-in system bars).
     */
    public static Rectangle playArea(float screenWidth, float screenHeight,
            float uiScale, SafeInsets insets) {
        if (screenWidth > screenHeight) {
            float left = insets.left + SIDE_COLUMN * uiScale;
            float right = insets.right + SIDE_COLUMN * uiScale;
            return new Rectangle(left, insets.bottom, screenWidth - left - right,
                    screenHeight - insets.top - insets.bottom);
        }
        float top = TOP_BAR * uiScale + insets.top;
        float bottom = (PAUSE_BUTTON_SIZE + MARGIN) * uiScale + insets.bottom;
        return new Rectangle(insets.left, bottom, screenWidth - insets.left - insets.right,
                screenHeight - top - bottom);
    }

    /**
     * @return the pause button label for the given state, or null if
     *         the button is not shown (level finished or game over)
     */
    static String pauseButtonLabel(GameState state) {
        switch (state) {
            case READY:
            case RUNNING:
                return "| |";
            case PAUSED:
                return ">";
            default:
                return null;
        }
    }

    /** @return the overlay message for the given state, or null while running */
    static String overlayText(GameState state) {
        switch (state) {
            case READY:
                return "BEREIT";
            case PAUSED:
                return "PAUSE";
            case LEVEL_COMPLETE:
                return "LEVEL GESCHAFFT!";
            case GAME_OVER:
                return "GAME OVER";
            default:
                return null;
        }
    }

    @Override
    public void dispose() {
        pixel.dispose();
        batch.dispose();
    }
}
