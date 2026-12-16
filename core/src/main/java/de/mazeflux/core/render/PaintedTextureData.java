package de.mazeflux.core.render;

import java.util.function.Supplier;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.TextureData;
import com.badlogic.gdx.utils.GdxRuntimeException;

/**
 * Texture data painted in code. It is managed: when the GL context is
 * lost (an Android app coming back from the background on some devices),
 * libGDX asks for the pixels again and the picture is simply repainted.
 */
public final class PaintedTextureData implements TextureData {

    private final Supplier<Pixmap> painter;
    private final boolean mipMaps;
    private Pixmap pixmap;
    private int width;
    private int height;

    public PaintedTextureData(Supplier<Pixmap> painter, boolean mipMaps) {
        this.painter = painter;
        this.mipMaps = mipMaps;
        prepare();
    }

    @Override
    public TextureDataType getType() {
        return TextureDataType.Pixmap;
    }

    @Override
    public boolean isPrepared() {
        return pixmap != null;
    }

    @Override
    public void prepare() {
        if (pixmap == null) {
            pixmap = painter.get();
            width = pixmap.getWidth();
            height = pixmap.getHeight();
        }
    }

    @Override
    public Pixmap consumePixmap() {
        prepare();
        Pixmap result = pixmap;
        pixmap = null;
        return result;
    }

    @Override
    public boolean disposePixmap() {
        return true;
    }

    @Override
    public void consumeCustomData(int target) {
        throw new GdxRuntimeException("Not a custom texture");
    }

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public int getHeight() {
        return height;
    }

    @Override
    public Pixmap.Format getFormat() {
        return Pixmap.Format.RGBA8888;
    }

    @Override
    public boolean useMipMaps() {
        return mipMaps;
    }

    @Override
    public boolean isManaged() {
        return true;
    }
}
