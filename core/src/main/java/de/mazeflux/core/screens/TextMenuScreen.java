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
import de.mazeflux.core.sim.EnemyType;
import de.mazeflux.core.render.Art;
import de.mazeflux.core.render.Brush;
import de.mazeflux.core.render.Palette;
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

    private static final Color TITLE_COLOR = Palette.rgb(0x9FB4FF);

    protected final MazeFluxGame game;

    private SpriteBatch batch;
    private Brush brush;
    private float time;
    private int pressed = -1;
    private final Color scratch = new Color();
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

    /** @return whether the characters run across the screen below the title */
    protected boolean showParade() {
        return false;
    }

    @Override
    public void show() {
        batch = new SpriteBatch();
        brush = new Brush(batch, game.art());
        font = UiFont.shared();
        layout = new GlyphLayout();
        uiScale = UiScale.factor();
        selected = 0;
        Gdx.input.setInputProcessor(new MenuInput());
    }

    @Override
    public void render(float delta) {
        time += delta;
        float width = Gdx.graphics.getWidth();
        float height = Gdx.graphics.getHeight();
        ScreenUtils.clear(Palette.BACKGROUND);
        batch.getProjectionMatrix().setToOrtho2D(0, 0, width, height);
        batch.begin();
        brush.begin();
        drawBackground(width, height);
        float unit = uiScale;
        float titleSize = Math.min(width / 9f, 34f * unit);
        float titleY = height * TITLE_TOP - titleSize / 2f;
        brush.glow(Art.Sprite.GLOW, width / 2f, titleY, width * 1.1f, titleSize * 5f, 0f,
                Palette.wall(1), 0.35f);
        brush.text(font, title(), width / 2f, titleY, titleSize, TITLE_COLOR, 1f, 0);
        if (showParade()) {
            drawParade(width, titleY - titleSize * 2.6f, titleSize * 1.3f);
        }
        List<String> body = bodyLines();
        List<String> items = items();
        UiFont.setScale(font, 1f);
        menuLayout = MenuLayout.compute(height, body.size(), items.size(), uiScale,
                font.getLineHeight());
        float bodyCap = 8.5f * menuLayout.bodyScale;
        float bodyY = menuLayout.bodyTop;
        for (String line : body) {
            brush.text(font, line, width / 2f, bodyY - bodyCap, bodyCap, Palette.TEXT_DIM, 1f, 0);
            bodyY -= menuLayout.bodyLineStep;
        }
        float itemCap = 8.5f * menuLayout.itemScale;
        float rowHeight = height * menuLayout.rowHeight;
        for (int i = 0; i < items.size(); i++) {
            float y = menuLayout.itemCenterY(height, i);
            boolean active = i == selected;
            float textWidth = brush.measure(font, items.get(i), itemCap);
            float buttonWidth = Math.min(width * 0.86f, Math.max(width * 0.6f,
                    textWidth + itemCap * 4f));
            float buttonHeight = Math.min(rowHeight * 0.78f, itemCap * 3.2f);
            float press = i == pressed ? 0.96f : 1f;
            Color edge = active ? Palette.ACCENT : Palette.wall(1);
            if (active) {
                brush.glow(Art.Sprite.GLOW, width / 2f, y, buttonWidth * 1.3f,
                        buttonHeight * 2.4f, 0f, edge, 0.25f + 0.08f * (float) Math.sin(time * 4f));
            }
            scratch.set(Palette.BACKGROUND).lerp(edge, active ? 1f : 0.55f);
            brush.pill(width / 2f, y, buttonWidth * press, buttonHeight * press, scratch, 1f);
            float inset = Math.max(2f, 1.5f * unit);
            scratch.set(Palette.BACKGROUND).lerp(edge, 0.12f);
            brush.pill(width / 2f, y, buttonWidth * press - 2f * inset,
                    buttonHeight * press - 2f * inset, scratch, 1f);
            brush.text(font, items.get(i), width / 2f, y, itemCap,
                    active ? Palette.ACCENT : Palette.TEXT, 1f, 0);
        }
        batch.end();
    }

    /** Slowly drifting colored light behind everything. */
    private void drawBackground(float width, float height) {
        for (int i = 0; i < 3; i++) {
            float x = width * (0.5f + 0.4f * (float) Math.sin(time * 0.13f + i * 2.1f));
            float y = height * (0.5f + 0.4f * (float) Math.cos(time * 0.11f + i * 1.7f));
            brush.glow(Art.Sprite.GLOW, x, y, width * 1.3f, width * 1.3f, 0f,
                    Palette.wall(i * 2 + 1), 0.09f);
        }
        float step = Math.max(24f, width / 14f);
        for (float y = step / 2f; y < height; y += step) {
            for (float x = step / 2f; x < width; x += step) {
                brush.draw(Art.Sprite.DISC, x, y, step * 0.06f, Palette.TEXT_DIM, 0.12f);
            }
        }
    }

    /**
     * The cast: the player's figure runs across, chased by the four
     * chasers; on the way back the roles turn and the chasers flee.
     */
    private void drawParade(float width, float y, float size) {
        float cycle = 9f;
        float t = (time % cycle) / cycle;
        boolean back = t >= 0.5f;
        float phase = back ? (t - 0.5f) * 2f : t * 2f;
        float span = width + size * 9f;
        float lead = -size * 4.5f + span * phase;
        float direction = back ? -1f : 1f;
        float headX = back ? width - lead : lead;
        for (int i = 0; i < 4; i++) {
            // Chasing: behind the player. Fleeing: ahead of it.
            float x = headX + (back ? direction : -direction) * size * (1.6f + i * 1.15f);
            float bob = (float) Math.sin(time * 9f + i) * size * 0.05f;
            EnemyType type = EnemyType.forIndex(i);
            Color body = back ? Palette.SCARED : Palette.enemy(type);
            brush.draw(spriteOf(type), x, y + bob, size, size, 0f, Palette.rim(body), 1f);
            brush.draw(spriteOf(type), x, y + bob, size * 0.8f, size * 0.8f, 0f, body, 1f);
            float look = direction * size * 0.06f;
            for (int side = -1; side <= 1; side += 2) {
                float ex = x + side * size * 0.15f + look;
                brush.draw(Art.Sprite.DISC, ex, y + bob + size * 0.04f, size * 0.25f,
                        Palette.EYE_WHITE, 1f);
                brush.draw(Art.Sprite.DISC, ex + look * 0.6f,
                        y + bob + size * 0.04f, size * (back ? 0.07f : 0.12f), Palette.PUPIL, 1f);
            }
        }
        float squash = 0.06f * (float) Math.sin(time * 20f);
        brush.glow(Art.Sprite.GLOW, headX, y, size * 1.8f, Palette.PLAYER_GLOW, 0.3f);
        brush.draw(Art.Sprite.DISC, headX, y, size * (1f + squash), size * (1f - squash), 0f,
                Palette.PLAYER_RIM, 1f);
        brush.draw(Art.Sprite.BALL, headX, y, size * 0.86f * (1f + squash),
                size * 0.86f * (1f - squash), 0f, Palette.PLAYER, 1f);
        float face = direction * size * 0.12f;
        for (int side = -1; side <= 1; side += 2) {
            float ex = headX + face + side * size * 0.16f;
            brush.draw(Art.Sprite.DISC, ex, y + size * 0.12f, size * 0.27f, Palette.EYE_WHITE, 1f);
            brush.draw(Art.Sprite.DISC, ex + direction * size * 0.04f, y + size * 0.12f,
                    size * 0.14f, Palette.PUPIL, 1f);
        }
        float open = Math.abs((float) Math.sin(time * 12f));
        brush.draw(Art.Sprite.DISC, headX + face, y - size * 0.16f, size * 0.24f,
                size * (0.06f + 0.18f * open), 0f, Palette.MOUTH, 1f);
    }

    private static Art.Sprite spriteOf(EnemyType type) {
        switch (type) {
            case BRUTE:
                return Art.Sprite.BOX;
            case DART:
                return Art.Sprite.DART;
            case PINCER:
                return Art.Sprite.CRAB;
            default:
                return Art.Sprite.STAR;
        }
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

    /** Chooses the given item and plays the menu confirmation sound. */
    private void choose(int index) {
        game.sounds().play(SoundEffect.MENU);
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
            if (menuLayout == null || pointer != 0) {
                return false;
            }
            pressed = menuLayout.itemIndexAt(screenY, Gdx.graphics.getHeight(),
                    items().size());
            if (pressed >= 0) {
                selected = pressed;
            }
            return pressed >= 0;
        }

        @Override
        public boolean touchUp(int screenX, int screenY, int pointer, int button) {
            if (menuLayout == null || pointer != 0) {
                return false;
            }
            int index = menuLayout.itemIndexAt(screenY, Gdx.graphics.getHeight(),
                    items().size());
            boolean hit = index >= 0 && index == pressed;
            pressed = -1;
            if (hit) {
                choose(index);
            }
            return hit;
        }
    }
}
