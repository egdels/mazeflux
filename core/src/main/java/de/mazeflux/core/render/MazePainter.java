package de.mazeflux.core.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;

import de.mazeflux.core.level.TileMap;
import de.mazeflux.core.level.TileType;

/**
 * Paints a maze as raised, rounded blocks: a solid body in the level's
 * color, a lit bevel on the upper left, a dark one on the lower right and
 * a soft shadow on the floor. The floor stays transparent.
 *
 * <p>The wall shape is everything that is not a corridor. Corridors are
 * thick lines between the centers of neighbouring open tiles. The walls'
 * outer corners are rounded with a morphological opening, computed with
 * exact distance transforms, so blocks of any shape get smooth corners
 * and no tile steps.
 */
public final class MazePainter {

    /** Extra space around the map, in tiles, so outer walls get round corners too. */
    public static final float MARGIN = 0.45f;

    /** Half width of a corridor, in tiles. */
    private static final float CORRIDOR = 0.5f;
    /** Radius of the walls' rounded outer corners, in tiles. */
    private static final float ROUND = 0.3f;
    /** Width of the bevel, in tiles. */
    private static final float BEVEL = 0.17f;

    private static final float INF = 1e20f;

    private MazePainter() {
    }

    /**
     * @param tile pixels per tile of the texture
     * @return a texture of {@code (width + 2*MARGIN) * tile} by
     *         {@code (height + 2*MARGIN) * tile} pixels with premultiplied alpha
     */
    public static Texture paint(TileMap map, int tile, Color wall) {
        Color color = new Color(wall);
        Texture texture = new Texture(new PaintedTextureData(
                () -> paintPixmap(map, tile, color), false));
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        return texture;
    }

    static Pixmap paintPixmap(TileMap map, int tile, Color wall) {
        int margin = Math.round(MARGIN * tile);
        int width = map.width() * tile + 2 * margin;
        int height = map.height() * tile + 2 * margin;
        float[] s = wallDistance(map, tile, margin, width, height);

        Color face = new Color(Palette.BACKGROUND).lerp(wall, 0.6f);
        Color top = new Color(wall).lerp(Color.WHITE, 0.45f);
        Color dark = new Color(Palette.BACKGROUND).lerp(wall, 0.3f);
        Color neon = new Color(wall).lerp(Color.WHITE, 0.5f);
        float bevel = BEVEL * tile;
        float shadowOffset = 0.09f * tile;
        int off = Math.max(1, Math.round(shadowOffset));
        // Light comes from the upper left (y grows downwards here).
        float lx = -0.5f;
        float ly = -0.86f;

        Pixmap pixmap = new Pixmap(width, height, Pixmap.Format.RGBA8888);
        byte[] bytes = new byte[width * height * 4];
        float[] rgba = new float[4];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int i = y * width + x;
                float d = s[i];
                rgba[0] = 0f;
                rgba[1] = 0f;
                rgba[2] = 0f;
                rgba[3] = 0f;
                if (d > -0.5f) {
                    // Floor: shadow cast down and right, and a faint colored bounce.
                    int sx = Math.max(0, x - off);
                    int sy = Math.max(0, y - off);
                    float cast = s[sy * width + sx];
                    float shadow = 0.55f * Painter.clamp01(0.5f - cast / (0.12f * tile));
                    float bounce = 0.22f * (float) Math.exp(-Math.max(0f, d) / (0.22f * tile));
                    over(rgba, wall.r, wall.g, wall.b, bounce);
                    over(rgba, 0f, 0f, 0.02f, shadow);
                }
                float cover = Painter.clamp01(0.5f - d);
                if (cover > 0f) {
                    float depth = Math.max(0f, -d);
                    float nx = s[i + (x + 1 < width ? 1 : 0)] - s[i - (x > 0 ? 1 : 0)];
                    float ny = s[i + (y + 1 < height ? width : 0)] - s[i - (y > 0 ? width : 0)];
                    float len = (float) Math.sqrt(nx * nx + ny * ny);
                    float lit = len > 1e-4f ? (nx * lx + ny * ly) / len : 0f;
                    float edge = Painter.clamp01(1f - depth / bevel);
                    edge = edge * edge * (3f - 2f * edge);
                    float r = face.r;
                    float g = face.g;
                    float b = face.b;
                    // A gentle dome: the middle of wide blocks is a bit lighter.
                    float dome = 0.16f * Painter.clamp01(depth / (0.45f * tile));
                    r += (top.r - r) * dome;
                    g += (top.g - g) * dome;
                    b += (top.b - b) * dome;
                    if (lit > 0f) {
                        float k = edge * lit * 0.85f;
                        r += (top.r - r) * k;
                        g += (top.g - g) * k;
                        b += (top.b - b) * k;
                    } else {
                        float k = edge * -lit * 0.8f;
                        r += (dark.r - r) * k;
                        g += (dark.g - g) * k;
                        b += (dark.b - b) * k;
                    }
                    // Thin bright rim where the light hits the edge.
                    float rim = Painter.clamp01(1f - depth / Math.max(1.2f, 0.03f * tile))
                            * Math.max(0f, lit);
                    r += (1f - r) * rim * 0.5f;
                    g += (1f - g) * rim * 0.5f;
                    b += (1f - b) * rim * 0.5f;
                    // A bright line along every edge gives the blocks an arcade glow.
                    float line = Painter.clamp01(1.5f - depth / Math.max(1f, 0.035f * tile))
                            * 0.75f;
                    r += (neon.r - r) * line;
                    g += (neon.g - g) * line;
                    b += (neon.b - b) * line;
                    over(rgba, r, g, b, cover);
                }
                float a = Painter.clamp01(rgba[3]);
                bytes[4 * i] = (byte) Math.round(Painter.clamp01(rgba[0]) * a * 255f);
                bytes[4 * i + 1] = (byte) Math.round(Painter.clamp01(rgba[1]) * a * 255f);
                bytes[4 * i + 2] = (byte) Math.round(Painter.clamp01(rgba[2]) * a * 255f);
                bytes[4 * i + 3] = (byte) Math.round(a * 255f);
            }
        }
        java.nio.ByteBuffer pixels = pixmap.getPixels();
        pixels.clear();
        pixels.put(bytes);
        pixels.flip();
        return pixmap;
    }

    /** Source-over in straight alpha. */
    private static void over(float[] dst, float r, float g, float b, float a) {
        if (a <= 0f) {
            return;
        }
        float da = dst[3];
        float outA = a + da * (1f - a);
        float keep = da * (1f - a);
        dst[0] = (r * a + dst[0] * keep) / outA;
        dst[1] = (g * a + dst[1] * keep) / outA;
        dst[2] = (b * a + dst[2] * keep) / outA;
        dst[3] = outA;
    }

    /**
     * @return per pixel the signed distance to the wall's edge in pixels:
     *         negative inside walls, positive on the floor
     */
    static float[] wallDistance(TileMap map, int tile, int margin, int width, int height) {
        float reach = (CORRIDOR + ROUND) * tile;
        float round = ROUND * tile;
        // The outer frame is a band from 0.3 tiles inside the map edge to the
        // first corridor; the frame must stay thicker than 2 * ROUND.
        int frame = margin + Math.round((0.3f + ROUND) * tile);
        // 1. The walls shrunk by the rounding radius: far from every corridor
        //    and inside the frame around the map.
        boolean[] core = new boolean[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                boolean inside = x >= frame && y >= frame && x < width - frame
                        && y < height - frame;
                float fx = (x + 0.5f - margin) / tile;
                float fy = (y + 0.5f - margin) / tile;
                core[y * width + x] = inside && corridorDistance(map, fx, fy) * tile > reach;
            }
        }
        // 2. Grow it back by the rounding radius: outer corners become round.
        float[] toCore = distanceTransform(core, width, height, true);
        float[] toFloor = distanceTransform(core, width, height, false);
        float[] s = new float[width * height];
        for (int i = 0; i < s.length; i++) {
            s[i] = core[i] ? -(toFloor[i] + round) : toCore[i] - round;
        }
        return s;
    }

    /** @return distance in tiles from the point to the nearest corridor center line */
    static float corridorDistance(TileMap map, float fx, float fy) {
        int cx = (int) Math.floor(fx);
        int cy = (int) Math.floor(fy);
        float best = Float.MAX_VALUE;
        for (int ty = cy - 1; ty <= cy + 1; ty++) {
            for (int tx = cx - 1; tx <= cx + 1; tx++) {
                if (!isOpen(map, tx, ty)) {
                    continue;
                }
                float ax = tx + 0.5f;
                float ay = ty + 0.5f;
                best = Math.min(best, (float) Math.hypot(fx - ax, fy - ay));
                if (isOpen(map, tx + 1, ty) || leadsOut(map, tx, ty, 1)) {
                    best = Math.min(best, segment(fx, fy, ax, ay, ax + 1f, ay));
                }
                if (leadsOut(map, tx, ty, -1)) {
                    best = Math.min(best, segment(fx, fy, ax, ay, ax - 1f, ay));
                }
                if (isOpen(map, tx, ty + 1)) {
                    best = Math.min(best, segment(fx, fy, ax, ay, ax, ay + 1f));
                }
            }
        }
        return best;
    }

    /** Tunnels: an open tile on the left or right border leads out of the map. */
    private static boolean leadsOut(TileMap map, int x, int y, int side) {
        return side > 0 ? x == map.width() - 1 && isOpen(map, x, y)
                : x == 0 && isOpen(map, x, y);
    }

    private static float segment(float px, float py, float ax, float ay, float bx, float by) {
        float vx = bx - ax;
        float vy = by - ay;
        float t = Painter.clamp01(((px - ax) * vx + (py - ay) * vy) / (vx * vx + vy * vy));
        return (float) Math.hypot(px - ax - vx * t, py - ay - vy * t);
    }

    private static boolean isOpen(TileMap map, int x, int y) {
        return map.contains(x, y) && map.tileAt(x, y) != TileType.WALL;
    }

    /**
     * Exact Euclidean distance transform (Felzenszwalb and Huttenlocher).
     *
     * @param target pixels whose distance is measured to
     * @param to     true: distance to the nearest pixel with {@code target == true};
     *               false: to the nearest pixel with {@code target == false}
     */
    static float[] distanceTransform(boolean[] target, int width, int height, boolean to) {
        float[] f = new float[width * height];
        for (int i = 0; i < f.length; i++) {
            f[i] = target[i] == to ? 0f : INF;
        }
        int n = Math.max(width, height);
        float[] line = new float[n];
        float[] out = new float[n];
        int[] v = new int[n];
        float[] z = new float[n + 1];
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                line[y] = f[y * width + x];
            }
            transform1d(line, height, out, v, z);
            for (int y = 0; y < height; y++) {
                f[y * width + x] = out[y];
            }
        }
        for (int y = 0; y < height; y++) {
            System.arraycopy(f, y * width, line, 0, width);
            transform1d(line, width, out, v, z);
            for (int x = 0; x < width; x++) {
                f[y * width + x] = (float) Math.sqrt(out[x]);
            }
        }
        return f;
    }

    private static void transform1d(float[] f, int n, float[] d, int[] v, float[] z) {
        int k = 0;
        v[0] = 0;
        z[0] = -INF;
        z[1] = INF;
        for (int q = 1; q < n; q++) {
            float s;
            while (true) {
                int p = v[k];
                s = ((f[q] + q * (float) q) - (f[p] + p * (float) p)) / (2f * q - 2f * p);
                if (s <= z[k] && k > 0) {
                    k--;
                } else {
                    break;
                }
            }
            if (s <= z[k]) {
                // k == 0 and the new parabola is lower everywhere.
                v[0] = q;
                z[0] = -INF;
                z[1] = INF;
                continue;
            }
            k++;
            v[k] = q;
            z[k] = s;
            z[k + 1] = INF;
        }
        k = 0;
        for (int q = 0; q < n; q++) {
            while (z[k + 1] < q) {
                k++;
            }
            int p = v[k];
            d[q] = (q - p) * (float) (q - p) + f[p];
        }
    }
}
