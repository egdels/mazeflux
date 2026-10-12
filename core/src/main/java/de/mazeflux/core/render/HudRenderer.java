package de.mazeflux.core.render;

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

    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont();
    private final GlyphLayout layout = new GlyphLayout();

    public HudRenderer() {
        font.getRegion().getTexture().setFilter(
                Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
    }

    /**
     * Draws score, lives and (if applicable) a state overlay.
     *
     * @param simulation   simulation providing score, lives and state
     * @param screenWidth  available width in pixels
     * @param screenHeight available height in pixels
     */
    public void render(GameSimulation simulation, float screenWidth, float screenHeight) {
        float uiScale = UiScale.factor();
        float margin = MARGIN * uiScale;
        batch.getProjectionMatrix().setToOrtho2D(0, 0, screenWidth, screenHeight);
        batch.begin();
        font.getData().setScale(1.5f * uiScale);
        font.draw(batch, "Punkte: " + simulation.score(), margin, screenHeight - margin);
        layout.setText(font, "Leben: " + simulation.lives());
        font.draw(batch, layout, screenWidth - layout.width - margin, screenHeight - margin);
        String buttonLabel = pauseButtonLabel(simulation.state());
        if (buttonLabel != null) {
            Rectangle bounds = pauseButtonBounds(screenWidth, screenHeight, uiScale);
            layout.setText(font, buttonLabel);
            font.draw(batch, layout,
                    bounds.x + (bounds.width - layout.width) / 2f,
                    bounds.y + (bounds.height + layout.height) / 2f);
        }
        String overlay = overlayText(simulation.state());
        if (overlay != null) {
            font.getData().setScale(2.5f * uiScale);
            layout.setText(font, overlay);
            font.draw(batch, layout,
                    (screenWidth - layout.width) / 2f,
                    (screenHeight + layout.height) / 2f);
        }
        batch.end();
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
        float size = PAUSE_BUTTON_SIZE * uiScale;
        if (screenWidth > screenHeight) {
            float columnCenter = screenWidth - SIDE_COLUMN * uiScale / 2f;
            return new Rectangle(columnCenter - size / 2f, MARGIN * uiScale,
                    size, size);
        }
        return new Rectangle((screenWidth - size) / 2f, 0f, size, size);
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
        if (screenWidth > screenHeight) {
            float column = SIDE_COLUMN * uiScale;
            return new Rectangle(column, 0f,
                    screenWidth - 2f * column, screenHeight);
        }
        float top = TOP_BAR * uiScale;
        float bottom = (PAUSE_BUTTON_SIZE + MARGIN) * uiScale;
        return new Rectangle(0f, bottom, screenWidth,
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
        font.dispose();
        batch.dispose();
    }
}
