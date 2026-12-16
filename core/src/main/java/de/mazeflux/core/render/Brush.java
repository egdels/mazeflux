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
        UiFont.scaleToPixels(font, capPixels);
        layout.setText(font, text);
        return layout.width;
    }
}
