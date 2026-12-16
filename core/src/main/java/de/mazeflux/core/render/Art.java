package de.mazeflux.core.render;

import java.util.EnumMap;
import java.util.Map;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;

import de.mazeflux.core.level.TileMap;

/**
 * The game's art, painted in code at startup. Shapes are white with
 * baked-in shading and get their color when drawn. All textures use
 * premultiplied alpha.
 */
public final class Art implements Disposable {

    /** The sprites. */
    public enum Sprite {
        DISC, BALL, BOX, DART, CRAB, STAR, GLOW, RING, SPARK, GEM, BROW, SQUARE
    }

    static final int SIZE = 128;
    private static final float C = SIZE / 2f;

    private final Map<Sprite, Texture> textures = new EnumMap<>(Sprite.class);
    private final Map<Sprite, TextureRegion> regions = new EnumMap<>(Sprite.class);

    public Art() {
        for (Sprite sprite : Sprite.values()) {
            Painter painter = new Painter(SIZE, SIZE);
            paint(sprite, painter);
            Pixmap pixmap = painter.toPixmap();
            Texture texture = new Texture(pixmap, true);
            texture.setFilter(Texture.TextureFilter.MipMapLinearLinear,
                    Texture.TextureFilter.Linear);
            pixmap.dispose();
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
            case CRAB: {
                Painter.Shape body = Painter.roundBox(C, 72f, 48f, 38f, 24f);
                Painter.Shape left = Painter.subtract(Painter.circle(22f, 30f, 18f),
                        Painter.circle(30f, 16f, 9f));
                Painter.Shape right = Painter.subtract(Painter.circle(106f, 30f, 18f),
                        Painter.circle(98f, 16f, 9f));
                shaded(p, Painter.union(body, Painter.union(left, right)));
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

    // ---------------------------------------------------------------- maze

    /**
     * Paints a maze: rounded wall blocks with a glowing outline, one
     * texture for the whole map at exactly {@code tile} pixels per tile.
     * Everything outside the map counts as wall, so the border reads as
     * a solid frame.
     */
    public static Texture paintMaze(TileMap map, int tile, Color wall) {
        int width = map.width() * tile;
        int height = map.height() * tile;
        Painter p = new Painter(width, height);
        float inset = 0.22f;
        float round = 0.2f;
        float line = Math.max(1.2f, 0.045f * tile);
        float glow = 0.16f * tile;
        Color fill = new Color(Palette.BACKGROUND).lerp(wall, 0.13f);
        Color edge = new Color(wall).lerp(Color.WHITE, 0.3f);
        for (int py = 0; py < height; py++) {
            for (int px = 0; px < width; px++) {
                float fx = (px + 0.5f) / tile;
                float fy = (py + 0.5f) / tile;
                float d = wallDistance(map, fx, fy, inset, round) * tile;
                int i = py * width + px;
                if (d < 0f) {
                    float inner = (float) Math.exp(d / (0.05f * tile));
                    float r = fill.r + wall.r * 0.35f * inner;
                    float g = fill.g + wall.g * 0.35f * inner;
                    float b = fill.b + wall.b * 0.35f * inner;
                    // Deep inside a block the fill fades out, so wide areas
                    // (like the frame) do not read as a flat panel.
                    float body = 0.35f + 0.65f * (float) Math.exp(d / (0.35f * tile));
                    p.blend(i, r, g, b, Painter.clamp01(0.5f - d) * body);
                } else {
                    float a = 0.45f * (float) Math.exp(-d / glow);
                    p.blend(i, wall.r, wall.g, wall.b, a);
                }
                float lineCover = Painter.clamp01(line + 0.5f - Math.abs(d));
                if (lineCover > 0f) {
                    p.blend(i, edge.r, edge.g, edge.b, lineCover);
                }
            }
        }
        Pixmap pixmap = p.toPixmap();
        Texture texture = new Texture(pixmap);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pixmap.dispose();
        return texture;
    }

    /** @return signed distance in tiles from the point to the rounded wall area */
    static float wallDistance(TileMap map, float fx, float fy, float inset, float round) {
        int cx = (int) Math.floor(fx);
        int cy = (int) Math.floor(fy);
        float best = Float.MAX_VALUE;
        for (int ty = cy - 1; ty <= cy + 1; ty++) {
            for (int tx = cx - 1; tx <= cx + 1; tx++) {
                if (!isWall(map, tx, ty)) {
                    continue;
                }
                float x0 = isWall(map, tx - 1, ty) ? tx - round : tx + inset;
                float x1 = isWall(map, tx + 1, ty) ? tx + 1 + round : tx + 1 - inset;
                float y0 = isWall(map, tx, ty - 1) ? ty - round : ty + inset;
                float y1 = isWall(map, tx, ty + 1) ? ty + 1 + round : ty + 1 - inset;
                float d = Painter.boxDistance(fx - (x0 + x1) / 2f, fy - (y0 + y1) / 2f,
                        (x1 - x0) / 2f, (y1 - y0) / 2f, round);
                best = Math.min(best, d);
            }
        }
        return best == Float.MAX_VALUE ? 1f : best;
    }

    private static boolean isWall(TileMap map, int x, int y) {
        if (!map.contains(x, y)) {
            return true;
        }
        switch (map.tileAt(x, y)) {
            case WALL:
            case GATE:
                return true;
            default:
                return false;
        }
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
