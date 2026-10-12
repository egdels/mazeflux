package de.mazeflux.core.screens;

import java.util.Collections;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.ScreenUtils;

import de.mazeflux.core.MazeFluxGame;
import de.mazeflux.core.audio.SoundEffect;
import de.mazeflux.core.render.UiScale;

/**
 * Session 6: base class for all text-based menu screens. Renders a
 * title, optional body lines and a list of selectable items. Items
 * can be chosen by touch, or with the keyboard (arrow keys/WASD plus
 * Enter or Space) on desktop; Escape and the Android back key trigger
 * {@link #onBack()}. Layout math is kept in static helpers so it can
 * be unit-tested headlessly.
 */
public abstract class TextMenuScreen extends ScreenAdapter {

    /** Vertical center of the first menu item, relative to the height. */
    static final float FIRST_ITEM_Y = 0.55f;
    /** Preferred height of one menu row, relative to the screen height. */
    static final float ROW_HEIGHT = 0.085f;
    /** Lowest allowed item center, relative to the screen height. */
    static final float LAST_ITEM_Y = 0.05f;

    private static final Color BACKGROUND = new Color(0.04f, 0.06f, 0.12f, 1f);
    private static final Color TITLE_COLOR = new Color(0.55f, 0.85f, 1f, 1f);
    private static final Color ITEM_COLOR = Color.WHITE;
    private static final Color SELECTED_COLOR = new Color(1f, 0.85f, 0.3f, 1f);
    private static final Color BODY_COLOR = new Color(0.75f, 0.8f, 0.9f, 1f);

    protected final MazeFluxGame game;

    private SpriteBatch batch;
    private BitmapFont font;
    private GlyphLayout layout;
    private float uiScale;
    private int selected;

    protected TextMenuScreen(MazeFluxGame game) {
        this.game = game;
    }

    /** @return the screen title, drawn at the top */
    protected abstract String title();

    /** @return static text lines between title and items (may be empty) */
    protected List<String> bodyLines() {
        return Collections.emptyList();
    }

    /** @return the selectable menu items, top to bottom */
    protected abstract List<String> items();

    /** Invoked when the item with the given index is chosen. */
    protected abstract void onItem(int index);

    /** Invoked on Escape or the Android back key. */
    protected abstract void onBack();

    @Override
    public void show() {
        batch = new SpriteBatch();
        font = new BitmapFont();
        font.getRegion().getTexture().setFilter(
                Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        layout = new GlyphLayout();
        uiScale = UiScale.factor();
        selected = 0;
        Gdx.input.setInputProcessor(new MenuInput());
    }

    @Override
    public void render(float delta) {
        float width = Gdx.graphics.getWidth();
        float height = Gdx.graphics.getHeight();
        ScreenUtils.clear(BACKGROUND);
        batch.getProjectionMatrix().setToOrtho2D(0, 0, width, height);
        batch.begin();
        font.getData().setScale(2.5f * uiScale);
        font.setColor(TITLE_COLOR);
        drawCentered(title(), width, height * 0.88f);
        font.getData().setScale(1.2f * uiScale);
        font.setColor(BODY_COLOR);
        List<String> body = bodyLines();
        float bodyY = height * 0.78f;
        for (String line : body) {
            drawCentered(line, width, bodyY);
            bodyY -= height * 0.04f;
        }
        List<String> items = items();
        font.getData().setScale((items.size() > 6 ? 1.4f : 1.8f) * uiScale);
        for (int i = 0; i < items.size(); i++) {
            font.setColor(i == selected ? SELECTED_COLOR : ITEM_COLOR);
            String text = i == selected ? "> " + items.get(i) + " <" : items.get(i);
            drawCentered(text, width, itemCenterY(height, i, items.size())
                    + layoutHeightOffset(text));
        }
        batch.end();
    }

    /** Draws the given text horizontally centered around the given y. */
    private void drawCentered(String text, float width, float y) {
        layout.setText(font, text);
        font.draw(batch, layout, (width - layout.width) / 2f, y);
    }

    /** @return half the text height, to vertically center a row */
    private float layoutHeightOffset(String text) {
        layout.setText(font, text);
        return layout.height / 2f;
    }

    /**
     * @return the relative row height; shrinks for long lists so all
     *         items stay above {@link #LAST_ITEM_Y}
     */
    static float rowHeight(int itemCount) {
        if (itemCount <= 1) {
            return ROW_HEIGHT;
        }
        return Math.min(ROW_HEIGHT,
                (FIRST_ITEM_Y - LAST_ITEM_Y) / (itemCount - 1));
    }

    /** @return the vertical center (y-up) of the item with the given index */
    static float itemCenterY(float screenHeight, int index, int itemCount) {
        return screenHeight * FIRST_ITEM_Y
                - index * screenHeight * rowHeight(itemCount);
    }

    /**
     * Maps a touch position (y counted from the top, as reported by
     * libGDX) to a menu item index, or -1 if no item was hit.
     */
    static int itemIndexAt(float touchY, float screenHeight, int itemCount) {
        float yUp = screenHeight - touchY;
        for (int i = 0; i < itemCount; i++) {
            float center = itemCenterY(screenHeight, i, itemCount);
            if (Math.abs(yUp - center)
                    <= screenHeight * rowHeight(itemCount) / 2f) {
                return i;
            }
        }
        return -1;
    }

    /** Chooses the given item and plays the menu confirmation sound. */
    private void choose(int index) {
        game.sounds().play(SoundEffect.MENU_CONFIRM);
        onItem(index);
    }

    @Override
    public void hide() {
        dispose();
    }

    @Override
    public void dispose() {
        if (batch != null) {
            batch.dispose();
            batch = null;
        }
        if (font != null) {
            font.dispose();
            font = null;
        }
    }

    /** Keyboard and touch handling for the menu. */
    private final class MenuInput extends InputAdapter {

        @Override
        public boolean keyDown(int keycode) {
            int count = items().size();
            switch (keycode) {
                case Input.Keys.UP:
                case Input.Keys.W:
                    selected = (selected + count - 1) % count;
                    return true;
                case Input.Keys.DOWN:
                case Input.Keys.S:
                    selected = (selected + 1) % count;
                    return true;
                case Input.Keys.ENTER:
                case Input.Keys.SPACE:
                    choose(selected);
                    return true;
                case Input.Keys.ESCAPE:
                case Input.Keys.BACK:
                    if (!game.backKeyFilter().accept()) {
                        // Second report of the same back press, e.g.
                        // the one that just led here from the game.
                        return true;
                    }
                    // The Android back gesture is delivered on the UI
                    // thread; screen changes create GL resources and
                    // must run on the render thread.
                    Gdx.app.postRunnable(TextMenuScreen.this::onBack);
                    return true;
                default:
                    return false;
            }
        }

        @Override
        public boolean touchDown(int screenX, int screenY, int pointer, int button) {
            int index = itemIndexAt(screenY, Gdx.graphics.getHeight(), items().size());
            if (index < 0) {
                return false;
            }
            selected = index;
            choose(index);
            return true;
        }
    }
}
