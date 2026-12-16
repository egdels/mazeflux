package de.mazeflux.core.screens;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.ScreenUtils;

import de.mazeflux.core.MazeFluxGame;
import de.mazeflux.core.audio.SoundEffect;
import de.mazeflux.core.render.Art;
import de.mazeflux.core.render.Brush;
import de.mazeflux.core.render.Figures;
import de.mazeflux.core.render.Palette;
import de.mazeflux.core.render.SafeInsets;
import de.mazeflux.core.render.UiFont;
import de.mazeflux.core.render.UiScale;

/**
 * Base class of the menu screens: a header with a back arrow and the
 * title, optional body text, optional custom content and a column of
 * buttons (or a grid of tiles). Items are chosen by touch (on release,
 * inside the button), or with the keyboard on desktop (arrow keys and
 * Enter); Escape and the Android back key trigger {@link #onBack()}.
 * The layout math lives in {@link MenuLayout} so it can be unit-tested.
 */
public abstract class TextMenuScreen extends ScreenAdapter {

    /** Index used for the back arrow in hit tests. */
    static final int BACK = -2;

    protected final MazeFluxGame game;

    protected SpriteBatch batch;
    protected Brush brush;
    protected Figures figures;
    protected BitmapFont font;
    protected float time;

    private final Color scratch = new Color();
    private int pressed = -1;
    private int pressedPointer = -1;
    private int menuLayoutKey;
    /** Keyboard focus, -1 until a key is used. */
    private int focus = -1;
    /** Layout and items of the last rendered frame, also used for hit tests. */
    private MenuLayout menuLayout;
    private List<String> frameItems = Collections.emptyList();

    protected TextMenuScreen(MazeFluxGame game) {
        this.game = game;
    }

    /** @return the screen title; empty for none */
    protected abstract String title();

    /** @return static text lines between title and items (may be empty) */
    protected List<String> bodyLines() {
        return Collections.emptyList();
    }

    /** @return the selectable items, top to bottom (or row by row in a grid) */
    protected abstract List<String> items();

    /** Invoked when the item with the given index is chosen. */
    protected abstract void onItem(int index);

    /** Invoked on the back arrow, Escape or the Android back key. */
    protected abstract void onBack();

    /** @return whether this is the start screen (no back arrow) */
    protected boolean isRoot() {
        return false;
    }

    /** @return the item drawn as the main action, in gold, or -1 */
    protected int primaryItem() {
        return -1;
    }

    /** @return whether the item can be chosen */
    /** @return whether the buttons sit right below the content instead of centred */
    protected boolean itemsAtTop() {
        return false;
    }

    /**
     * The value of a switch row, or null for a plain button. A switch row
     * shows its label on the left and an on/off switch on the right.
     */
    protected Boolean switchValue(int index) {
        return null;
    }

    protected boolean isEnabled(int index) {
        return true;
    }

    /** @return number of grid columns for the items; 1 means a button column */
    protected int gridColumns(float width, float unit) {
        return 1;
    }

    /** Draws extra decoration inside a grid tile (above its label). */
    protected void drawTile(int index, float cx, float cy, float width, float height,
                            float unit) {
    }

    /** @return height in pixels of custom content below the body text */
    protected float contentHeight(float width, float unit) {
        return 0f;
    }

    /** Draws the custom content into the box with the given top edge (y up). */
    protected void drawContent(float centerX, float top, float width, float height, float unit) {
    }

    @Override
    public void show() {
        batch = new SpriteBatch();
        brush = new Brush(batch, game.art());
        figures = new Figures(brush);
        font = UiFont.shared();
        Gdx.input.setInputProcessor(new MenuInput());
    }

    @Override
    public void render(float delta) {
        float width = Gdx.graphics.getWidth();
        float height = Gdx.graphics.getHeight();
        // Fetched every frame: the font is rastered again after a density change.
        font = UiFont.shared();
        if (width <= 0f || height <= 0f) {
            return;
        }
        time += delta;
        float unit = UiScale.unit(width, height);
        SafeInsets insets = SafeInsets.current();
        frameItems = items();
        List<String> body = bodyLines();
        float content = contentHeight(width, unit);
        int columns = Math.max(1, gridColumns(width, unit));
        // The layout is computed again only when one of its inputs changes.
        int layoutKey = 17;
        layoutKey = layoutKey * 31 + Float.floatToIntBits(width);
        layoutKey = layoutKey * 31 + Float.floatToIntBits(height);
        layoutKey = layoutKey * 31 + Float.floatToIntBits(unit);
        layoutKey = layoutKey * 31 + Float.floatToIntBits(insets.top);
        layoutKey = layoutKey * 31 + Float.floatToIntBits(insets.bottom);
        layoutKey = layoutKey * 31 + Float.floatToIntBits(content);
        layoutKey = layoutKey * 31 + body.size() * 1009 + frameItems.size() * 31 + columns;
        if (menuLayout == null || layoutKey != menuLayoutKey) {
            menuLayout = MenuLayout.compute(width, height, unit, insets.top, insets.bottom,
                    !title().isEmpty(), body.size(), content, frameItems.size(), columns,
                    itemsAtTop() ? 0f : 0.5f);
            menuLayoutKey = layoutKey;
        }
        // The layout may have shrunk everything to fit a short screen.
        content *= menuLayout.unit / unit;
        unit = menuLayout.unit;

        ScreenUtils.clear(Palette.BACKGROUND);
        batch.getProjectionMatrix().setToOrtho2D(0, 0, width, height);
        batch.begin();
        brush.begin();
        drawBackground(width, height);
        if (!title().isEmpty()) {
            drawHeader(width, unit);
        }
        float bodySize = menuLayout.bodySize;
        // Long lines shrink the body text so every line fits the width.
        float widest = 0f;
        for (String line : body) {
            widest = Math.max(widest, brush.measure(font, line, bodySize));
        }
        float room = width - 32f * unit;
        float textSize = widest > room ? bodySize * room / widest : bodySize;
        float y = menuLayout.bodyTop - bodySize;
        for (String line : body) {
            brush.text(font, line, width / 2f, y, textSize, Palette.TEXT, 0.92f, 0);
            y -= menuLayout.bodyStep;
        }
        if (content > 0f) {
            drawContent(width / 2f, menuLayout.contentTop, width, content, unit);
        }
        for (int i = 0; i < frameItems.size(); i++) {
            drawItem(i, menuLayout.item(i), unit);
        }
        batch.end();
    }

    private void drawHeader(float width, float unit) {
        Rectangle back = menuLayout.back;
        if (!isRoot()) {
            boolean down = pressed == BACK;
            float r = back.width / 2f * (down ? 0.92f : 1f);
            float cx = back.x + back.width / 2f;
            float cy = back.y + back.height / 2f;
            scratch.set(Palette.BACKGROUND).lerp(Palette.wall(1), 0.35f);
            brush.draw(Art.Sprite.DISC, cx, cy, r * 2f / Art.shapeFraction(), scratch, 1f);
            // An arrow pointing left: two bars meeting at the tip, and a shaft.
            float s = r * 0.5f;
            float tip = cx - 0.8f * s;
            brush.draw(Art.Sprite.BROW, tip + 0.4f * s, cy + 0.4f * s, s * 1.4f, s * 1.5f, 45f,
                    Palette.TEXT, 1f);
            brush.draw(Art.Sprite.BROW, tip + 0.4f * s, cy - 0.4f * s, s * 1.4f, s * 1.5f, -45f,
                    Palette.TEXT, 1f);
            brush.draw(Art.Sprite.BROW, cx + 0.05f * s, cy, s * 2f, s * 1.5f, 0f,
                    Palette.TEXT, 1f);
        }
        float size = menuLayout.titleSize;
        float max = width - 2f * (back.x + back.width + 8f * unit);
        float measured = brush.measure(font, title(), size);
        if (measured > max) {
            size *= max / measured;
        }
        float ty = menuLayout.titleY;
        brush.glow(Art.Sprite.GLOW, width / 2f, ty, Math.min(width, measured * 1.6f), size * 4f,
                0f, Palette.wall(1), 0.3f);
        brush.boldText(font, title(), width / 2f, ty, size, Palette.TEXT, 1f);
    }

    private void drawItem(int index, Rectangle box, float unit) {
        boolean enabled = isEnabled(index);
        boolean primary = index == primaryItem();
        boolean down = index == pressed && enabled;
        float press = down ? 0.95f : 1f;
        float cx = box.x + box.width / 2f;
        float cy = box.y + box.height / 2f;
        float w = box.width * press;
        float h = box.height * press;
        Color edge = primary ? Palette.ACCENT : Palette.wall(1);
        boolean grid = menuLayout.columns > 1;
        if (primary) {
            brush.glow(Art.Sprite.GLOW, cx, cy, w * 1.3f, h * 2.4f, 0f, edge,
                    0.22f + 0.08f * (float) Math.sin(time * 4f));
        }
        float radius = grid ? 14f * unit : h / 2f;
        Boolean on = grid ? null : switchValue(index);
        if (on != null) {
            drawSwitchRow(index, box, w, h, on, unit);
            return;
        }
        Color text = brush.button(cx, cy, w, h, radius, edge, primary, enabled, unit);
        if (index == focus) {
            // Keyboard focus: a thin light ring.
            scratch.set(Palette.TEXT);
            brush.glow(Art.Sprite.GLOW, cx, cy, w * 1.15f, h * 1.6f, 0f, scratch, 0.18f);
        }
        String label = frameItems.get(index);
        if (grid) {
            drawTile(index, cx, cy + h * 0.1f, w, h * 0.72f, unit);
            brush.text(font, label, cx, box.y + h * 0.14f + (box.height - h) / 2f,
                    menuLayout.itemSize * 0.8f, text, 1f, 0);
        } else {
            brush.text(font, label, cx, cy, menuLayout.itemSize, text, 1f, 0);
        }
    }

    /** A settings row: label left, a switch with a sliding knob right. */
    private void drawSwitchRow(int index, Rectangle box, float w, float h, boolean on,
                               float unit) {
        float cx = box.x + box.width / 2f;
        float cy = box.y + box.height / 2f;
        brush.button(cx, cy, w, h, 16f * unit, Palette.wall(1), false, true, unit);
        float left = cx - w / 2f + 20f * unit;
        brush.text(font, frameItems.get(index), left, cy, menuLayout.itemSize * 0.9f,
                Palette.TEXT, 1f, -1);
        float trackW = 52f * unit;
        float trackH = 28f * unit;
        float tx = cx + w / 2f - 20f * unit - trackW / 2f;
        scratch.set(Palette.BACKGROUND).lerp(on ? Palette.PLAYER : Palette.TEXT_DIM,
                on ? 0.85f : 0.35f);
        brush.pill(tx, cy, trackW, trackH, scratch, 1f);
        float knob = trackH - 6f * unit;
        float kx = tx + (on ? 1f : -1f) * (trackW - trackH) / 2f;
        brush.draw(Art.Sprite.DISC, kx, cy, knob / Art.shapeFraction(), Palette.TEXT, 1f);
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
     * Pixel layout of a menu screen (y up): header, body text, custom
     * content and the items. Buttons get at least 48 dp of height; when
     * everything does not fit, gaps and text shrink first.
     */
    static final class MenuLayout {

        final Rectangle back;
        final float unit;
        final float titleY;
        final float titleSize;
        final float bodyTop;
        final float bodySize;
        final float bodyStep;
        final float contentTop;
        final float itemSize;
        final int columns;
        private final List<Rectangle> items;

        private MenuLayout(Rectangle back, float unit, float titleY, float titleSize, float bodyTop,
                           float bodySize, float bodyStep, float contentTop, float itemSize,
                           int columns, List<Rectangle> items) {
            this.back = back;
            this.unit = unit;
            this.titleY = titleY;
            this.titleSize = titleSize;
            this.bodyTop = bodyTop;
            this.bodySize = bodySize;
            this.bodyStep = bodyStep;
            this.contentTop = contentTop;
            this.itemSize = itemSize;
            this.columns = columns;
            this.items = items;
        }

        static MenuLayout compute(float width, float height, float unit, float insetTop,
                                  float insetBottom, boolean header, int bodyLines,
                                  float contentHeight, int itemCount, int columns) {
            return compute(width, height, unit, insetTop, insetBottom, header, bodyLines,
                    contentHeight, itemCount, columns, 0.5f);
        }

        /** @param placement where the buttons sit in the free space: 0 top, 0.5 middle */
        static MenuLayout compute(float width, float height, float unit, float insetTop,
                                  float insetBottom, boolean header, int bodyLines,
                                  float contentHeight, int itemCount, int columns,
                                  float placement) {
            MenuLayout layout = null;
            // On short screens (landscape phones) everything shrinks until it fits.
            for (int attempt = 0; attempt < 6; attempt++) {
                layout = computeOnce(width, height, unit, insetTop, insetBottom, header,
                        bodyLines, contentHeight, itemCount, columns, placement);
                // Screens without items (help, best list) must fit their content.
                float lowest = layout.items.isEmpty()
                        ? layout.contentTop - contentHeight
                        : layout.items.get(layout.items.size() - 1).y;
                if (lowest >= insetBottom) {
                    return layout;
                }
                unit *= 0.85f;
                contentHeight *= 0.85f;
            }
            return layout;
        }

        private static MenuLayout computeOnce(float width, float height, float unit,
                                              float insetTop, float insetBottom, boolean header,
                                              int bodyLines, float contentHeight, int itemCount,
                                              int columns, float placement) {
            float top = height - insetTop;
            float headerHeight = header ? 72f * unit : 12f * unit;
            float backSize = 44f * unit;
            Rectangle back = new Rectangle(14f * unit, top - headerHeight / 2f - backSize / 2f,
                    backSize, backSize);
            float titleSize = 21f * unit;
            float titleY = top - headerHeight / 2f;
            float bodySize = 10.5f * unit;
            float bodyStep = bodySize * 2.3f;
            float bodyTop = top - headerHeight - 10f * unit;
            float bottom = insetBottom + 24f * unit;
            float contentTop = bodyTop - bodyLines * bodyStep - (bodyLines > 0 ? 14f * unit : 0f);
            float itemsTop = contentTop - contentHeight - (contentHeight > 0f ? 16f * unit : 0f);
            List<Rectangle> items = new ArrayList<>();
            float itemSize;
            if (columns > 1) {
                int rows = (itemCount + columns - 1) / columns;
                float gap = 12f * unit;
                float gridWidth = Math.min(width - 32f * unit, columns * 150f * unit);
                float tileW = (gridWidth - (columns - 1) * gap) / columns;
                float tileH = Math.min(tileW * 1.25f,
                        (itemsTop - bottom - (rows - 1) * gap) / Math.max(1, rows));
                tileH = Math.max(tileH, 48f * unit);
                float left = (width - gridWidth) / 2f;
                for (int i = 0; i < itemCount; i++) {
                    int row = i / columns;
                    int col = i % columns;
                    // A short last row is centred.
                    int inRow = Math.min(columns, itemCount - row * columns);
                    float shift = (columns - inRow) * (tileW + gap) / 2f;
                    items.add(new Rectangle(left + shift + col * (tileW + gap),
                            itemsTop - (row + 1) * tileH - row * gap, tileW, tileH));
                }
                itemSize = Math.min(13f * unit, tileH * 0.16f);
            } else {
                // On tablets the unit is large; buttons stay a sensible share of the height.
                float buttonH = Math.min(56f * unit, height * 0.07f);
                float gap = Math.min(16f * unit, height * 0.02f);
                float needed = itemCount * buttonH + Math.max(0, itemCount - 1) * gap;
                float available = itemsTop - bottom;
                if (needed > available && itemCount > 0) {
                    gap = 8f * unit;
                    buttonH = Math.max(48f * unit * 0.85f,
                            (available - (itemCount - 1) * gap) / itemCount);
                    needed = itemCount * buttonH + (itemCount - 1) * gap;
                }
                float buttonW = Math.min(width - 48f * unit, 300f * unit);
                // The buttons sit in the middle of the free space.
                float start = itemsTop - Math.max(0f, (available - needed) * placement);
                for (int i = 0; i < itemCount; i++) {
                    float y = start - i * (buttonH + gap) - buttonH;
                    items.add(new Rectangle((width - buttonW) / 2f, y, buttonW, buttonH));
                }
                itemSize = Math.min(13f * unit, buttonH * 0.3f);
            }
            return new MenuLayout(back, unit, titleY, titleSize, bodyTop, bodySize, bodyStep,
                    contentTop, itemSize, columns, items);
        }

        Rectangle item(int index) {
            return items.get(index);
        }

        int itemCount() {
            return items.size();
        }

        /**
         * Maps a touch (y counted from the top, as reported by libGDX) to an
         * item index, {@link #BACK} for the back arrow, or -1.
         */
        int hit(float touchX, float touchY, float screenHeight, boolean hasBack) {
            float yUp = screenHeight - touchY;
            if (hasBack) {
                // Generous target around the arrow.
                Rectangle b = back;
                if (touchX >= b.x - b.width * 0.3f && touchX <= b.x + b.width * 1.3f
                        && yUp >= b.y - b.height * 0.3f && yUp <= b.y + b.height * 1.3f) {
                    return BACK;
                }
            }
            for (int i = 0; i < items.size(); i++) {
                if (items.get(i).contains(touchX, yUp)) {
                    return i;
                }
            }
            return -1;
        }
    }

    /** Chooses the given item and plays the menu confirmation sound. */
    private void choose(int index) {
        if (index == BACK) {
            game.sounds().play(SoundEffect.MENU);
            onBack();
            return;
        }
        if (index < 0 || index >= frameItems.size() || !isEnabled(index)) {
            return;
        }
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
            int count = frameItems.size();
            int step = menuLayout != null && menuLayout.columns > 1 ? menuLayout.columns : 1;
            switch (keycode) {
                case Input.Keys.UP:
                case Input.Keys.W:
                    focus = count == 0 ? -1 : (Math.max(focus, 0) + count - step) % count;
                    return true;
                case Input.Keys.DOWN:
                case Input.Keys.S:
                    focus = count == 0 ? -1 : (focus + step + count) % count;
                    return true;
                case Input.Keys.LEFT:
                case Input.Keys.A:
                    focus = count == 0 ? -1 : (Math.max(focus, 0) + count - 1) % count;
                    return true;
                case Input.Keys.RIGHT:
                case Input.Keys.D:
                    focus = count == 0 ? -1 : (focus + 1 + count) % count;
                    return true;
                case Input.Keys.ENTER:
                case Input.Keys.SPACE:
                    choose(focus >= 0 ? focus : Math.max(0, primaryItem()));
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
                    Gdx.app.postRunnable(() -> {
                        // The screen may have been left before the runnable runs.
                        if (game.getScreen() == TextMenuScreen.this) {
                            onBack();
                        }
                    });
                    return true;
                default:
                    return false;
            }
        }

        @Override
        public boolean touchDown(int screenX, int screenY, int pointer, int button) {
            if (menuLayout == null || pressedPointer >= 0) {
                return false;
            }
            pressed = menuLayout.hit(screenX, screenY, Gdx.graphics.getHeight(), !isRoot());
            if (pressed == -1) {
                return false;
            }
            pressedPointer = pointer;
            return true;
        }

        @Override
        public boolean touchCancelled(int screenX, int screenY, int pointer, int button) {
            // The system took the gesture over: forget the press.
            if (pointer == pressedPointer) {
                pressed = -1;
                pressedPointer = -1;
                return true;
            }
            return false;
        }

        @Override
        public boolean touchUp(int screenX, int screenY, int pointer, int button) {
            if (menuLayout == null || pointer != pressedPointer) {
                return false;
            }
            int index = menuLayout.hit(screenX, screenY, Gdx.graphics.getHeight(), !isRoot());
            boolean hit = index != -1 && index == pressed;
            pressed = -1;
            pressedPointer = -1;
            if (hit) {
                choose(index);
            }
            return hit;
        }
    }
}
