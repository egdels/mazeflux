package de.mazeflux.core.render;

import com.badlogic.gdx.graphics.Pixmap;

/**
 * A tiny software painter that fills shapes given as signed distance
 * functions, with smooth (anti-aliased) edges. All game art is drawn
 * with it once at startup, so no image files are needed and the art
 * stays sharp at every screen size.
 *
 * <p>Coordinates are in pixels with the origin at the top left. Colors
 * are blended "source over" in floating point and written to a
 * {@link Pixmap} at the end.
 */
public final class Painter {

    /** A signed distance: negative inside the shape, in pixels. */
    public interface Shape {
        float distance(float x, float y);
    }

    /** A color that may change across the shape, e.g. for shading. */
    public interface Paint {
        /** Writes r, g, b, a (0..1) for the pixel into {@code out}. */
        void color(float x, float y, float[] out);
    }

    private final int width;
    private final int height;
    private final float[] red;
    private final float[] green;
    private final float[] blue;
    private final float[] alpha;
    private final float[] scratch = new float[4];

    public Painter(int width, int height) {
        this.width = width;
        this.height = height;
        int size = width * height;
        red = new float[size];
        green = new float[size];
        blue = new float[size];
        alpha = new float[size];
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    /** Fills the shape in one color. */
    public void fill(Shape shape, float r, float g, float b, float a) {
        fill(shape, (x, y, out) -> {
            out[0] = r;
            out[1] = g;
            out[2] = b;
            out[3] = a;
        }, 0, 0, width, height);
    }

    /** Fills the shape with a paint, only looking at the given pixel box. */
    public void fill(Shape shape, Paint paint, int minX, int minY, int maxX, int maxY) {
        int x0 = Math.max(0, minX);
        int y0 = Math.max(0, minY);
        int x1 = Math.min(width, maxX);
        int y1 = Math.min(height, maxY);
        for (int py = y0; py < y1; py++) {
            for (int px = x0; px < x1; px++) {
                float cx = px + 0.5f;
                float cy = py + 0.5f;
                float coverage = clamp01(0.5f - shape.distance(cx, cy));
                if (coverage <= 0f) {
                    continue;
                }
                paint.color(cx, cy, scratch);
                blend(py * width + px, scratch[0], scratch[1], scratch[2],
                        scratch[3] * coverage);
            }
        }
    }

    /** Fills the shape with a paint over the whole canvas. */
    public void fill(Shape shape, Paint paint) {
        fill(shape, paint, 0, 0, width, height);
    }

    /** Blends one pixel directly. */
    public void blend(int index, float r, float g, float b, float a) {
        if (a <= 0f) {
            return;
        }
        float da = alpha[index];
        float outA = a + da * (1f - a);
        if (outA <= 0f) {
            return;
        }
        float keep = da * (1f - a);
        red[index] = (r * a + red[index] * keep) / outA;
        green[index] = (g * a + green[index] * keep) / outA;
        blue[index] = (b * a + blue[index] * keep) / outA;
        alpha[index] = outA;
    }

    /**
     * @return the painting as an RGBA pixmap with premultiplied alpha
     *         (so edges stay clean when textures are scaled down); the
     *         caller disposes it
     */
    public Pixmap toPixmap() {
        Pixmap pixmap = new Pixmap(width, height, Pixmap.Format.RGBA8888);
        java.nio.ByteBuffer pixels = pixmap.getPixels();
        byte[] bytes = new byte[width * height * 4];
        for (int i = 0, n = width * height; i < n; i++) {
            float a = clamp01(alpha[i]);
            bytes[4 * i] = (byte) Math.round(clamp01(red[i]) * a * 255f);
            bytes[4 * i + 1] = (byte) Math.round(clamp01(green[i]) * a * 255f);
            bytes[4 * i + 2] = (byte) Math.round(clamp01(blue[i]) * a * 255f);
            bytes[4 * i + 3] = (byte) Math.round(a * 255f);
        }
        pixels.clear();
        pixels.put(bytes);
        pixels.flip();
        return pixmap;
    }

    // ---------------------------------------------------------------- shapes

    public static Shape circle(float cx, float cy, float radius) {
        return (x, y) -> (float) Math.hypot(x - cx, y - cy) - radius;
    }

    public static Shape ellipse(float cx, float cy, float rx, float ry) {
        // Approximation that is exact enough for anti-aliasing.
        return (x, y) -> {
            float nx = (x - cx) / rx;
            float ny = (y - cy) / ry;
            float k = (float) Math.hypot(nx, ny);
            return (k - 1f) * Math.min(rx, ry);
        };
    }

    /** Axis-aligned box with rounded corners, given by its center and half sizes. */
    public static Shape roundBox(float cx, float cy, float halfW, float halfH, float radius) {
        return (x, y) -> boxDistance(x - cx, y - cy, halfW, halfH, radius);
    }

    /** Signed distance of a rounded box centered at the origin. */
    public static float boxDistance(float px, float py, float halfW, float halfH, float radius) {
        float qx = Math.abs(px) - halfW + radius;
        float qy = Math.abs(py) - halfH + radius;
        float outside = (float) Math.hypot(Math.max(qx, 0f), Math.max(qy, 0f));
        float inside = Math.min(Math.max(qx, qy), 0f);
        return outside + inside - radius;
    }

    /** A capsule (thick line with round ends). */
    public static Shape capsule(float ax, float ay, float bx, float by, float radius) {
        return (x, y) -> {
            float pax = x - ax;
            float pay = y - ay;
            float bax = bx - ax;
            float bay = by - ay;
            float h = clamp01((pax * bax + pay * bay) / (bax * bax + bay * bay));
            return (float) Math.hypot(pax - bax * h, pay - bay * h) - radius;
        };
    }

    /** A polygon (points as x0,y0,x1,y1,...), rounded by {@code radius}. */
    public static Shape polygon(float radius, float... points) {
        int n = points.length / 2;
        return (x, y) -> {
            float d = Float.MAX_VALUE;
            boolean inside = false;
            for (int i = 0, j = n - 1; i < n; j = i++) {
                float xi = points[2 * i];
                float yi = points[2 * i + 1];
                float xj = points[2 * j];
                float yj = points[2 * j + 1];
                float ex = xj - xi;
                float ey = yj - yi;
                float wx = x - xi;
                float wy = y - yi;
                float h = clamp01((wx * ex + wy * ey) / (ex * ex + ey * ey));
                float dx = wx - ex * h;
                float dy = wy - ey * h;
                d = Math.min(d, dx * dx + dy * dy);
                if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) {
                    inside = !inside;
                }
            }
            float distance = (float) Math.sqrt(d);
            return (inside ? -distance : distance) - radius;
        };
    }

    public static Shape union(Shape a, Shape b) {
        return (x, y) -> Math.min(a.distance(x, y), b.distance(x, y));
    }

    public static Shape intersect(Shape a, Shape b) {
        return (x, y) -> Math.max(a.distance(x, y), b.distance(x, y));
    }

    public static Shape subtract(Shape a, Shape b) {
        return (x, y) -> Math.max(a.distance(x, y), -b.distance(x, y));
    }

    /** The band of the given width around the shape's edge. */
    public static Shape outline(Shape a, float halfWidth) {
        return (x, y) -> Math.abs(a.distance(x, y)) - halfWidth;
    }

    public static float clamp01(float value) {
        return value < 0f ? 0f : (value > 1f ? 1f : value);
    }
}
