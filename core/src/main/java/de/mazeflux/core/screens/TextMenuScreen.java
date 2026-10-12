package de.mazeflux.core.screens;

import java.util.Collections;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.ScreenUtils;

import de.mazeflux.core.MazeFluxGame;
import de.mazeflux.core.audio.SoundEffect;
import de.mazeflux.core.render.UiFont;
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
    /** Top of the title, relative to the screen height. */
    static final float TITLE_TOP = 0.88f;
    /** Preferred top of the first body text line, relative to the screen height. */
    static final float BODY_TOP = 0.79f;
    /** Gap between the body text and the first item, relative to the screen height. */
    static final float BODY_GAP = 0.04f;
    /** Line spacing of body text and minimum item spacing, as a multiple of the line height. */
    static final float LINE_SPACING = 1.15f;
    /** Body and item text never shrink below this fraction of their preferred size. */
    static final float MIN_TEXT_FACTOR = 0.45f;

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
    /** Layout of the last rendered frame, also used for touch hit tests. */
    private MenuLayout menuLayout;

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
        font = UiFont.shared();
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
        UiFont.setScale(font, 2.5f * uiScale);
        font.setColor(TITLE_COLOR);
        drawCentered(title(), width, height * TITLE_TOP);
        List<String> body = bodyLines();
        List<String> items = items();
        UiFont.setScale(font, 1f);
        menuLayout = MenuLayout.compute(height, body.size(), items.size(), uiScale,
                font.getLineHeight());
        UiFont.setScale(font, menuLayout.bodyScale);
        font.setColor(BODY_COLOR);
        float bodyY = menuLayout.bodyTop;
        for (String line : body) {
            drawCentered(line, width, bodyY);
            bodyY -= menuLayout.bodyLineStep;
        }
        UiFont.setScale(font, menuLayout.itemScale);
        for (int i = 0; i < items.size(); i++) {
            font.setColor(i == selected ? SELECTED_COLOR : ITEM_COLOR);
            String text = i == selected ? "> " + items.get(i) + " <" : items.get(i);
            drawCentered(text, width, menuLayout.itemCenterY(height, i)
                    + layoutHeightOffset(text));
        }
        batch.end();
    }

    /**
     * Vertical menu layout for one screen size: body text sits below
     * the title, the items start below the body text. When the text
     * does not fit (long bodies, landscape), body and item text shrink
     * together. All positions are y-up.
     */
    static final class MenuLayout {

        /** Top of the first body text line in pixels (y-up). */
        final float bodyTop;
        /** Font scale of the body text (multiple of the former 15 px font). */
        final float bodyScale;
        /** Distance between two body text baselines in pixels. */
        final float bodyLineStep;
        /** Font scale of the menu items. */
        final float itemScale;
        /** Center of the first item, relative to the screen height. */
        final float firstItemY;
        /** Distance between two item centers, relative to the screen height. */
        final float rowHeight;

        private MenuLayout(float bodyTop, float bodyScale, float bodyLineStep,
                float itemScale, float firstItemY, float rowHeight) {
            this.bodyTop = bodyTop;
            this.bodyScale = bodyScale;
            this.bodyLineStep = bodyLineStep;
            this.itemScale = itemScale;
            this.firstItemY = firstItemY;
            this.rowHeight = rowHeight;
        }

        /**
         * @param screenHeight       screen height in pixels
         * @param bodyLines          number of body text lines
         * @param itemCount          number of menu items
         * @param uiScale            density-aware UI scale
         * @param lineHeightPerScale font line height in pixels at scale 1
         */
        static MenuLayout compute(float screenHeight, int bodyLines, int itemCount,
                float uiScale, float lineHeightPerScale) {
            // Below the title, which is drawn at 2.5x with its top at TITLE_TOP.
            float bodyTop = Math.min(screenHeight * BODY_TOP, screenHeight * TITLE_TOP
                    - lineHeightPerScale * 2.5f * uiScale - screenHeight * 0.02f);
            float preferredBody = 1.2f * uiScale;
            float preferredItem = (itemCount > 6 ? 1.4f : 1.8f) * uiScale;
            float factor = 1f;
            while (true) {
                float bodyScale = preferredBody * factor;
                float itemScale = preferredItem * factor;
                float bodyStep = lineHeightPerScale * bodyScale * LINE_SPACING;
                float itemLine = lineHeightPerScale * itemScale;
                float first = screenHeight * FIRST_ITEM_Y;
                if (bodyLines > 0) {
                    float bodyBottom = bodyTop - bodyLines * bodyStep;
                    first = Math.min(first,
                            bodyBottom - screenHeight * BODY_GAP - itemLine / 2f);
                }
                float available = first - screenHeight * LAST_ITEM_Y;
                float needed = Math.max(0, itemCount - 1) * itemLine * LINE_SPACING;
                if ((needed <= available && first > screenHeight * LAST_ITEM_Y)
                        || factor <= MIN_TEXT_FACTOR) {
                    float firstRelative = first / screenHeight;
                    float row = itemCount <= 1 ? ROW_HEIGHT
                            : Math.min(ROW_HEIGHT, available / screenHeight / (itemCount - 1));
                    return new MenuLayout(bodyTop, bodyScale, bodyStep, itemScale,
                            firstRelative, row);
                }
                factor = Math.max(MIN_TEXT_FACTOR, factor * 0.92f);
            }
        }

        /** @return the vertical center (y-up) of the item with the given index */
        float itemCenterY(float screenHeight, int index) {
            return screenHeight * (firstItemY - index * rowHeight);
        }

        /**
         * Maps a touch position (y counted from the top, as reported by
         * libGDX) to a menu item index, or -1 if no item was hit.
         */
        int itemIndexAt(float touchY, float screenHeight, int itemCount) {
            float yUp = screenHeight - touchY;
            for (int i = 0; i < itemCount; i++) {
                if (Math.abs(yUp - itemCenterY(screenHeight, i))
                        <= screenHeight * rowHeight / 2f) {
                    return i;
                }
            }
            return -1;
        }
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
        // The shared UI font is owned by UiFont and outlives screens.
        font = null;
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
            if (menuLayout == null) {
                return false;
            }
            int index = menuLayout.itemIndexAt(screenY, Gdx.graphics.getHeight(),
                    items().size());
            if (index < 0) {
                return false;
            }
            selected = index;
            choose(index);
            return true;
        }
    }
}
