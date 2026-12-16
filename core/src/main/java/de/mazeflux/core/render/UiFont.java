package de.mazeflux.core.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;

/**
 * Shared UI font: Lato (SIL Open Font License, see
 * {@code assets/fonts/OFL.txt}), rasterized once at the largest size
 * used on this device and scaled down with mipmapping for smaller
 * text. Previously the 15 px libGDX default bitmap font was scaled up
 * by the display density, which looked blurry on high-DPI screens.
 *
 * Sizes are given as multiples of that former 15 px font, so the
 * existing layout keeps its proportions. The font is created lazily
 * and shared by all screens; {@link #disposeShared()} releases it when
 * the application ends.
 */
public final class UiFont {

    /** Asset path of the TrueType font. */
    static final String FONT_PATH = "fonts/Lato-Regular.ttf";

    /** Pixel size of the former default font that all scales refer to. */
    static final float BASE_SIZE = 15f;

    /** Largest scale (relative to {@link #BASE_SIZE}) used by any screen. */
    static final float MAX_SCALE = 2.5f;
    /** Largest raster size for big screens, in pixels. */
    static final float MAX_RASTER = 112f;

    private static BitmapFont shared;
    private static float sharedSize;

    private UiFont() {
    }

    /**
     * @return the shared font; its scale is changed by
     *         {@link #setScale(BitmapFont, float)}, so set it before
     *         every use
     */
    public static BitmapFont shared() {
        float wanted = rasterSize(UiScale.factor(),
                UiScale.unit(Gdx.graphics.getWidth(), Gdx.graphics.getHeight()));
        if (shared != null && wanted != sharedSize) {
            // The density or the window size changed: raster the font
            // again so text stays sharp. Callers fetch the font every
            // frame, so nobody keeps the old one.
            disposeShared();
        }
        if (shared == null) {
            sharedSize = wanted;
            FreeTypeFontGenerator generator =
                    new FreeTypeFontGenerator(Gdx.files.internal(FONT_PATH));
            FreeTypeFontGenerator.FreeTypeFontParameter parameter =
                    new FreeTypeFontGenerator.FreeTypeFontParameter();
            parameter.size = Math.round(sharedSize);
            // Latin-1 plus the letters of the font author's name shown
            // on the license screen.
            parameter.characters = FreeTypeFontGenerator.DEFAULT_CHARS + "Łł–…";
            parameter.genMipMaps = true;
            parameter.minFilter = Texture.TextureFilter.MipMapLinearLinear;
            parameter.magFilter = Texture.TextureFilter.Linear;
            shared = generator.generateFont(parameter);
            generator.dispose();
        }
        return shared;
    }

    /**
     * Sets the size of the given shared font.
     *
     * @param scale size as a multiple of the former 15 px default
     *              font, already multiplied by the UI scale
     */
    public static void setScale(BitmapFont font, float scale) {
        font.getData().setScale(scaleFactor(scale, sharedSize));
    }

    /** @return the pixel size the font is rasterized at for the given UI scale */
    static float generatedSize(float uiScale) {
        return Math.round(BASE_SIZE * MAX_SCALE * Math.max(1f, uiScale));
    }

    /**
     * @return the raster size for the given density and screen unit: big
     *         enough for the large titles and counters (about 32 units)
     *         to be drawn without upscaling, but capped to keep the glyph
     *         atlas small
     */
    static float rasterSize(float density, float unit) {
        float forTitles = Math.min(MAX_RASTER, 32f * unit);
        return Math.max(generatedSize(density), Math.round(forTitles));
    }

    /** @return the BitmapFont scale that yields the requested size */
    static float scaleFactor(float scale, float generatedSize) {
        return scale * BASE_SIZE / generatedSize;
    }

    /** Releases the shared font, e.g. when the application is disposed. */
    public static void disposeShared() {
        if (shared != null) {
            shared.dispose();
            shared = null;
        }
    }

    /**
     * Forgets the shared font without disposing it. Called when the
     * application starts in a new GL context (Android recreates the
     * activity in the same process): the old font's textures belong to
     * the dead context and must not be used or freed.
     */
    public static void forgetShared() {
        shared = null;
    }

    /** Scales the font so its cap height is about the given number of pixels. */
    public static void scaleToPixels(BitmapFont font, float pixels) {
        if (pixels <= 0f) {
            return;
        }
        font.getData().setScale(1f);
        float capHeight = font.getCapHeight();
        font.getData().setScale(capHeight > 0f ? pixels / capHeight : 1f);
    }
}
