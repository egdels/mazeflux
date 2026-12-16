package de.mazeflux.core.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/**
 * Draws the art's sprites with a {@link SpriteBatch}: centered, tinted,
 * scaled and rotated, with normal or additive (glowing) blending. The
 * art uses premultiplied alpha; text from the bitmap font does not, so
 * {@link #text} switches the blending for it.
 */
public final class Brush {

    private final SpriteBatch batch;
    private final Art art;
    private final GlyphLayout layout = new GlyphLayout();
    private boolean additive;
    private boolean straight;

    public Brush(SpriteBatch batch, Art art) {
        this.batch = batch;
        this.art = art;
    }

    public SpriteBatch batch() {
        return batch;
    }

    public Art art() {
        return art;
    }

    /** Must be called after {@code batch.begin()}. */
    public void begin() {
        additive = false;
        straight = false;
        batch.setBlendFunction(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    private void normal() {
        if (additive || straight) {
            additive = false;
            straight = false;
            batch.setBlendFunction(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA);
        }
    }

    private void glowing() {
        if (!additive) {
            additive = true;
            straight = false;
            batch.setBlendFunction(GL20.GL_ONE, GL20.GL_ONE);
        }
    }

    /** Draws a sprite centered at (x,y), {@code width} by {@code height} pixels. */
    public void draw(Art.Sprite sprite, float x, float y, float width, float height,
                     float rotation, Color color, float alpha) {
        normal();
        put(art.get(sprite), x, y, width, height, rotation, color, alpha);
    }

    public void draw(Art.Sprite sprite, float x, float y, float size, Color color, float alpha) {
        draw(sprite, x, y, size, size, 0f, color, alpha);
    }

    /**
     * Draws a horizontal pill (a box with round ends) centered at (x,y).
     * Meant for opaque fills; overlapping parts would show with alpha.
     */
    public void pill(float x, float y, float width, float height, Color color, float alpha) {
        float h = Math.min(height, width);
        float middle = width - h;
        if (middle > 0f) {
            draw(Art.Sprite.SQUARE, x, y, middle + 1f, h, 0f, color, alpha);
        }
        draw(Art.Sprite.DISC, x - middle / 2f, y, h / Art.shapeFraction(), h / Art.shapeFraction(),
                0f, color, alpha);
        draw(Art.Sprite.DISC, x + middle / 2f, y, h / Art.shapeFraction(), h / Art.shapeFraction(),
                0f, color, alpha);
    }

    /** Draws an opaque box with rounded corners of radius {@code r}, centered at (x,y). */
    private final Color buttonColor = new Color();

    /**
     * A menu or card button. The primary one is solid gold with a darker
     * bottom edge and a gloss, so it reads as the one to press; others
     * are dark with a coloured outline.
     *
     * @param unit   UI unit, for edge widths
     * @return the colour to draw the label in
     */
    public Color button(float cx, float cy, float w, float h, float radius, Color edge,
                        boolean primary, boolean enabled, float unit) {
        float line = Math.max(2f, 1.5f * unit);
        if (primary && enabled) {
            float drop = 4f * unit;
            buttonColor.set(Palette.ACCENT).lerp(Palette.BACKGROUND, 0.5f);
            roundRect(cx, cy - drop / 2f, w, h + drop, radius, buttonColor, 1f);
            roundRect(cx, cy, w, h, radius, Palette.ACCENT, 1f);
            return Palette.PUPIL;
        }
        buttonColor.set(Palette.BACKGROUND).lerp(edge, enabled ? 0.65f : 0.25f);
        roundRect(cx, cy, w, h, radius, buttonColor, 1f);
        buttonColor.set(Palette.BACKGROUND).lerp(edge, 0.14f);
        roundRect(cx, cy, w - 2f * line, h - 2f * line, Math.max(0f, radius - line), buttonColor,
                1f);
        return enabled ? Palette.TEXT : Palette.TEXT_DIM;
    }

    public void roundRect(float x, float y, float width, float height, float r, Color color,
                          float alpha) {
        r = Math.min(r, Math.min(width, height) / 2f);
        draw(Art.Sprite.SQUARE, x, y, width - 2f * r + 1f, height, 0f, color, alpha);
        draw(Art.Sprite.SQUARE, x - width / 2f + r / 2f, y, r + 0.5f, height - 2f * r + 1f, 0f,
                color, alpha);
        draw(Art.Sprite.SQUARE, x + width / 2f - r / 2f, y, r + 0.5f, height - 2f * r + 1f, 0f,
                color, alpha);
        float d = 2f * r / Art.shapeFraction();
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                draw(Art.Sprite.DISC, x + sx * (width / 2f - r), y + sy * (height / 2f - r), d, d,
                        0f, color, alpha);
            }
        }
    }

    /** Draws a sprite with additive blending, for light. */
    public void glow(Art.Sprite sprite, float x, float y, float width, float height,
                     float rotation, Color color, float alpha) {
        glowing();
        put(art.get(sprite), x, y, width, height, rotation, color, alpha);
    }

    public void glow(Art.Sprite sprite, float x, float y, float size, Color color, float alpha) {
        glow(sprite, x, y, size, size, 0f, color, alpha);
    }

    /** Draws a full texture region at its pixel position (premultiplied). */
    public void region(TextureRegion region, float x, float y, float width, float height,
                       Color color, float alpha) {
        normal();
        batch.setColor(color.r * alpha, color.g * alpha, color.b * alpha, alpha);
        batch.draw(region, x, y, width, height);
    }

    /** Adds a texture region as light (e.g. to make the maze flash). */
    public void glowRegion(TextureRegion region, float x, float y, float width, float height,
                           Color color, float alpha) {
        glowing();
        batch.setColor(color.r * alpha, color.g * alpha, color.b * alpha, 0f);
        batch.draw(region, x, y, width, height);
    }

    /** Centered text with a dark outline, readable on any background. */
    public void outlinedText(BitmapFont font, String text, float x, float y, float capPixels,
                             Color color, float alpha) {
        float o = Math.max(1.5f, capPixels * 0.1f);
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            text(font, text, x + (float) Math.cos(angle) * o, y + (float) Math.sin(angle) * o,
                    capPixels, Palette.BACKGROUND, alpha, 0);
        }
        text(font, text, x, y, capPixels, color, alpha, 0);
    }

    /** Text drawn a few times with small offsets, so it looks bold. */
    public float boldText(BitmapFont font, String text, float x, float y, float capPixels,
                          Color color, float alpha) {
        float o = Math.max(1f, capPixels * 0.035f);
        for (int i = 0; i < 4; i++) {
            double angle = i * Math.PI / 2 + Math.PI / 4;
            text(font, text, x + (float) Math.cos(angle) * o, y + (float) Math.sin(angle) * o,
                    capPixels, color, alpha, 0);
        }
        return text(font, text, x, y, capPixels, color, alpha, 0);
    }

    private void put(TextureRegion region, float x, float y, float width, float height,
                     float rotation, Color color, float alpha) {
        if (alpha <= 0f || width <= 0f || height <= 0f) {
            return;
        }
        batch.setColor(color.r * alpha, color.g * alpha, color.b * alpha,
                additive ? 0f : alpha);
        batch.draw(region, x - width / 2f, y - height / 2f, width / 2f, height / 2f,
                width, height, 1f, 1f, rotation);
    }

    /**
     * Draws text centered horizontally on x, with its cap height
     * centered on y.
     *
     * @return the text's width in pixels
     */
    public float text(BitmapFont font, String text, float x, float y, float capPixels,
                      Color color, float alpha, int align) {
        if (capPixels <= 0f || text.isEmpty()) {
            return 0f;
        }
        if (!straight) {
            straight = true;
            additive = false;
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        }
        UiFont.scaleToPixels(font, capPixels);
        font.setColor(color.r, color.g, color.b, alpha);
        layout.setText(font, text);
        float left;
        if (align < 0) {
            left = x;
        } else if (align > 0) {
            left = x - layout.width;
        } else {
            left = x - layout.width / 2f;
        }
        font.draw(batch, layout, left, y + font.getCapHeight() / 2f);
        return layout.width;
    }

    /** @return the width the text would have at the given cap height */
    public float measure(BitmapFont font, String text, float capPixels) {
        if (capPixels <= 0f) {
            return 0f;
        }
        UiFont.scaleToPixels(font, capPixels);
        layout.setText(font, text);
        return layout.width;
    }
}
