package de.mazeflux.core.render;

import java.util.EnumMap;
import java.util.Map;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;

/**
 * The game's art, painted in code at startup. Shapes are white with
 * baked-in shading and get their color when drawn. All textures use
 * premultiplied alpha.
 */
public final class Art implements Disposable {

    /** The sprites. */
    public enum Sprite {
        DISC, BALL, BOX, DART, CRAB, STAR, GLOW, RING, SPARK, GEM, BROW, SQUARE,
        LEAF, SMILE, TEETH, CLAW, DROP, LOCK
    }

    static final int SIZE = 128;
    private static final float C = SIZE / 2f;

    private final Map<Sprite, Texture> textures = new EnumMap<>(Sprite.class);
    private final Map<Sprite, TextureRegion> regions = new EnumMap<>(Sprite.class);

    public Art() {
        for (Sprite sprite : Sprite.values()) {
            Texture texture = new Texture(new PaintedTextureData(() -> {
                Painter painter = new Painter(SIZE, SIZE);
                paint(sprite, painter);
                return painter.toPixmap();
            }, true));
            texture.setFilter(Texture.TextureFilter.MipMapLinearLinear,
                    Texture.TextureFilter.Linear);
            textures.put(sprite, texture);
            regions.put(sprite, new TextureRegion(texture));
        }
    }

    public TextureRegion get(Sprite sprite) {
        return regions.get(sprite);
    }

    /**
     * Size of the drawn shape relative to the sprite's square, so callers
     * can size sprites by the shape rather than the canvas.
     */
    public static float shapeFraction() {
        return 112f / SIZE;
    }

    private static void paint(Sprite sprite, Painter p) {
        switch (sprite) {
            case DISC:
                p.fill(Painter.circle(C, C, 56f), 1f, 1f, 1f, 1f);
                break;
            case BALL:
                shaded(p, Painter.circle(C, C, 56f));
                break;
            case BOX:
                shaded(p, Painter.roundBox(C, C + 2f, 52f, 50f, 20f));
                break;
            case DART:
                shaded(p, Painter.polygon(9f, 112f, 64f, 24f, 18f, 44f, 64f, 24f, 110f));
                break;
            case CRAB:
                // The body only; the claws are drawn separately so they can snap.
                shaded(p, Painter.union(Painter.roundBox(C, 74f, 50f, 38f, 26f),
                        Painter.ellipse(C, 46f, 34f, 22f)));
                break;
            case CLAW:
                shaded(p, Painter.union(Painter.capsule(C, 108f, 38f, 26f, 15f),
                        Painter.capsule(C, 108f, 90f, 26f, 15f)));
                break;
            case LEAF:
                shaded(p, Painter.intersect(Painter.circle(C - 26f, C, 44f),
                        Painter.circle(C + 26f, C, 44f)));
                break;
            case SMILE:
                p.fill(Painter.intersect(Painter.outline(Painter.circle(C, C - 10f, 42f), 9f),
                        (x, y) -> (C + 6f) - y), 1f, 1f, 1f, 1f);
                break;
            case TEETH: {
                Painter.Shape teeth = Painter.roundBox(C, C, 54f, 26f, 10f);
                for (int i = -1; i <= 1; i++) {
                    teeth = Painter.subtract(teeth, Painter.roundBox(C + i * 18f, C, 3f, 40f, 1f));
                }
                p.fill(teeth, 1f, 1f, 1f, 1f);
                break;
            }
            case DROP:
                p.fill(Painter.union(Painter.circle(C, C + 18f, 30f),
                        Painter.polygon(3f, C, C - 50f, C - 25f, C + 4f, C + 25f, C + 4f)),
                        1f, 1f, 1f, 1f);
                p.fill(Painter.circle(C - 10f, C + 12f, 8f), 1f, 1f, 1f, 1f);
                break;
            case LOCK: {
                Painter.Shape shackle = Painter.intersect(
                        Painter.outline(Painter.circle(C, 50f, 26f), 8f), (x, y) -> y - 58f);
                Painter.Shape legs = Painter.union(Painter.roundBox(C - 26f, 62f, 8f, 10f, 2f),
                        Painter.roundBox(C + 26f, 62f, 8f, 10f, 2f));
                Painter.Shape body = Painter.roundBox(C, 88f, 42f, 30f, 8f);
                Painter.Shape keyhole = Painter.union(Painter.circle(C, 82f, 8f),
                        Painter.roundBox(C, 96f, 4f, 10f, 2f));
                p.fill(Painter.union(Painter.union(shackle, legs),
                        Painter.subtract(body, keyhole)), 1f, 1f, 1f, 1f);
                break;
            }
            case STAR:
                shaded(p, star(8, 58f, 38f, 5f));
                break;
            case GLOW:
                p.fill((x, y) -> -1f, (x, y, out) -> {
                    float d = (float) Math.hypot(x - C, y - C) / C;
                    float a = (float) Math.exp(-d * d * 4.5f) * Painter.clamp01(1.4f - d * 1.4f);
                    out[0] = 1f;
                    out[1] = 1f;
                    out[2] = 1f;
                    out[3] = a;
                });
                break;
            case RING:
                p.fill(Painter.outline(Painter.circle(C, C, 52f), 6f), 1f, 1f, 1f, 1f);
                break;
            case SPARK:
                p.fill(star(4, 60f, 12f, 2f), 1f, 1f, 1f, 1f);
                break;
            case GEM:
                gem(p);
                break;
            case SQUARE:
                p.fill((x, y) -> -1f, 1f, 1f, 1f, 1f);
                break;
            case BROW:
                p.fill(Painter.roundBox(C, C, 56f, 14f, 14f), 1f, 1f, 1f, 1f);
                break;
            default:
                break;
        }
    }

    /** Fills a shape white, darker towards the bottom right, with a soft highlight. */
    private static void shaded(Painter p, Painter.Shape shape) {
        p.fill(shape, (x, y, out) -> {
            float t = Painter.clamp01(((x - 20f) * 0.35f + (y - 14f)) / 130f);
            float shade = 1f - 0.3f * t;
            float hx = (x - 46f) / 22f;
            float hy = (y - 38f) / 14f;
            float highlight = 0.25f * Painter.clamp01(1f - (hx * hx + hy * hy));
            float v = Math.min(1f, shade + highlight);
            out[0] = v;
            out[1] = v;
            out[2] = v;
            out[3] = 1f;
        });
    }

    private static Painter.Shape star(int spikes, float outer, float inner, float round) {
        float[] points = new float[spikes * 4];
        for (int i = 0; i < spikes * 2; i++) {
            double angle = Math.PI * i / spikes - Math.PI / 2;
            float r = (i % 2 == 0 ? outer : inner) - round;
            points[2 * i] = C + (float) Math.cos(angle) * r;
            points[2 * i + 1] = C + (float) Math.sin(angle) * r;
        }
        return Painter.polygon(round, points);
    }

    private static void gem(Painter p) {
        float[] top = {64f, 12f, 108f, 46f, 20f, 46f};
        float[] left = {20f, 46f, 64f, 46f, 64f, 118f};
        float[] right = {64f, 46f, 108f, 46f, 64f, 118f};
        p.fill(Painter.polygon(2f, top), 1f, 1f, 1f, 1f);
        p.fill(Painter.polygon(1f, left), 0.78f, 0.78f, 0.78f, 1f);
        p.fill(Painter.polygon(1f, right), 0.56f, 0.56f, 0.56f, 1f);
        p.fill(Painter.circle(52f, 32f, 7f), 1f, 1f, 1f, 0.9f);
    }

    @Override
    public void dispose() {
        for (Texture texture : textures.values()) {
            texture.dispose();
        }
        textures.clear();
        regions.clear();
    }
}
