import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * Draws the app's icon for all systems from one drawing: Flux, the
 * player figure, eating its way along a neon maze corridor. Run from the
 * project folder: {@code java tools/Icon.java}
 *
 * <p>Writes the Android adaptive icon layers (background, foreground,
 * monochrome) for every density, the desktop icons (PNG, ICO, ICNS),
 * the window icons and the store icon and feature graphic.
 */
public class Icon {

    private static final Color BACKGROUND = new Color(0x0A0B1E);
    private static final Color BACKGROUND_GLOW = new Color(0x2A1850);
    private static final Color WALL = new Color(0xE84393);
    private static final Color PLAYER = new Color(0x46F0B4);
    private static final Color PLAYER_LIGHT = new Color(0xA8FFE0);
    private static final Color PLAYER_DARK = new Color(0x22B585);
    private static final Color PLAYER_RIM = new Color(0x0E4D3D);
    private static final Color LEAF = new Color(0x9BF56A);
    private static final Color LEAF_RIM = new Color(0x1F5A2A);
    private static final Color PUPIL = new Color(0x151530);
    private static final Color MOUTH = new Color(0x2A0F2A);
    private static final Color CHEEK = new Color(0xFF8FA8);
    private static final Color DOT = new Color(0xFFE6C4);
    private static final Color TEXT = new Color(0xF4F1FF);

    /** What to draw: the whole icon or one layer of Android's adaptive icon. */
    private enum Layer { FULL, BACK, FRONT, MONO }

    /** Android densities and their scale against 1 dp. */
    private static final Map<String, Double> DENSITIES = new LinkedHashMap<>();

    static {
        DENSITIES.put("mdpi", 1.0);
        DENSITIES.put("hdpi", 1.5);
        DENSITIES.put("xhdpi", 2.0);
        DENSITIES.put("xxhdpi", 3.0);
        DENSITIES.put("xxxhdpi", 4.0);
    }

    public static void main(String[] args) throws IOException {
        Path packaging = Path.of("desktop/packaging");
        Files.createDirectories(packaging);
        Files.write(packaging.resolve("icon.png"), png(full(512)));
        Files.write(packaging.resolve("icon.ico"), ico(16, 24, 32, 48, 64, 256));
        Files.write(packaging.resolve("icon.icns"), icns());

        Path window = Path.of("desktop/src/main/resources/icons");
        Files.createDirectories(window);
        for (int size : new int[] {16, 32, 48, 128, 256}) {
            Files.write(window.resolve("icon-" + size + ".png"), png(full(size)));
        }

        Path res = Path.of("android/src/main/res");
        for (Map.Entry<String, Double> density : DENSITIES.entrySet()) {
            Path folder = res.resolve("mipmap-" + density.getKey());
            Files.createDirectories(folder);
            int size = (int) Math.round(108 * density.getValue());
            Files.write(folder.resolve("ic_launcher_background.png"), png(layer(Layer.BACK, size)));
            Files.write(folder.resolve("ic_launcher_foreground.png"), png(layer(Layer.FRONT, size)));
            Files.write(folder.resolve("ic_launcher_monochrome.png"), png(layer(Layer.MONO, size)));
        }

        for (String language : new String[] {"de-DE", "en-US"}) {
            Path images = Path.of("fastlane/metadata/android", language, "images");
            Files.createDirectories(images);
            Files.write(images.resolve("icon.png"), png(full(512)));
            Files.write(images.resolve("featureGraphic.png"), png(feature()));
        }
    }

    // ---- The drawing

    /** The whole icon on a rounded tile, for desktop and store. */
    private static BufferedImage full(int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = graphics(image);
        g.scale(size / 100.0, size / 100.0);
        Shape tile = new RoundRectangle2D.Double(4, 4, 92, 92, 30, 30);
        g.setClip(tile);
        background(g, 50, 50, 92);
        // Small sizes get bolder shapes and fewer details.
        boolean small = size <= 32;
        corridor(g, 50, 50, 0.92, small);
        flux(g, 56, 54, 22, small, false);
        g.dispose();
        return image;
    }

    /** One layer of the adaptive icon: 108 dp, of which the middle 66 dp are always shown. */
    private static BufferedImage layer(Layer layer, int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = graphics(image);
        g.scale(size / 108.0, size / 108.0);
        switch (layer) {
            case BACK:
                background(g, 54, 54, 108);
                break;
            case FRONT:
                corridor(g, 54, 54, 0.66, false);
                flux(g, 59, 57, 17, false, false);
                break;
            default:
                flux(g, 55, 58, 22, false, true);
                break;
        }
        g.dispose();
        return image;
    }

    /** The game's own font, so the banner looks the same on every machine. */
    private static Font lato(float size) {
        try {
            return Font.createFont(Font.TRUETYPE_FONT,
                    Path.of("assets/fonts/Lato-Regular.ttf").toFile()).deriveFont(size);
        } catch (java.awt.FontFormatException | IOException e) {
            throw new IllegalStateException("assets/fonts/Lato-Regular.ttf", e);
        }
    }

    /** The store's wide banner: the icon's scene and the name. */
    private static BufferedImage feature() {
        int w = 1024;
        int h = 500;
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = graphics(image);
        g.setPaint(new GradientPaint(0, 0, BACKGROUND, w, h, new Color(0x161033)));
        g.fillRect(0, 0, w, h);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(300, 250), 420,
                new float[] {0f, 1f}, new Color[] {alpha(BACKGROUND_GLOW, 200), alpha(BACKGROUND, 0)}));
        g.fillRect(0, 0, w, h);
        // A row of dots through the banner, eaten up to Flux.
        for (int x = 330; x < w + 20; x += 56) {
            diamond(g, x, 250, 9, DOT, 255);
        }
        neonLine(g, new java.awt.geom.Line2D.Double(-20, 175, w + 20, 175), 10);
        neonLine(g, new java.awt.geom.Line2D.Double(-20, 325, w + 20, 325), 10);
        flux(g, 230, 250, 95, false, false);
        g.setFont(lato(116f).deriveFont(Font.BOLD));
        String name = "MazeFlux";
        int textW = g.getFontMetrics().stringWidth(name);
        int tx = 640 - textW / 2 + 60;
        g.setColor(alpha(PLAYER, 70));
        for (int i = 6; i > 0; i -= 2) {
            g.drawString(name, tx - i, 120 - i);
            g.drawString(name, tx + i, 120 + i);
        }
        g.setPaint(new GradientPaint(tx, 40, PLAYER_LIGHT, tx + textW, 120, PLAYER));
        g.drawString(name, tx, 120);
        g.setFont(lato(40f));
        g.setColor(TEXT);
        String claim = "Flow ×5";
        g.drawString(claim, tx + textW - g.getFontMetrics().stringWidth(claim), 420);
        g.dispose();
        return image;
    }

    private static void background(Graphics2D g, double cx, double cy, double size) {
        g.setColor(BACKGROUND);
        g.fill(new java.awt.geom.Rectangle2D.Double(cx - size / 2, cy - size / 2, size, size));
        g.setPaint(new RadialGradientPaint(new Point2D.Double(cx + size * 0.05, cy + size * 0.02),
                (float) (size * 0.62), new float[] {0f, 1f},
                new Color[] {BACKGROUND_GLOW, alpha(BACKGROUND, 0)}));
        g.fill(new java.awt.geom.Rectangle2D.Double(cx - size / 2, cy - size / 2, size, size));
    }

    /**
     * A neon maze corridor bending around Flux, with the dots it has not
     * eaten yet. Scaled around the centre.
     */
    private static void corridor(Graphics2D g, double cx, double cy, double scale, boolean small) {
        AffineTransform saved = g.getTransform();
        g.translate(cx, cy);
        g.scale(scale, scale);
        double width = small ? 7 : 5;
        // Upper wall: from the left edge across, then down on the right.
        Path2D upper = new Path2D.Double();
        upper.moveTo(-60, -24);
        upper.lineTo(22, -24);
        upper.quadTo(36, -24, 36, -10);
        upper.lineTo(36, 60);
        // Lower wall: the inner side of the bend.
        Path2D lower = new Path2D.Double();
        lower.moveTo(-60, 24);
        lower.lineTo(-30, 24);
        neonLine(g, upper, width);
        neonLine(g, lower, width);
        if (!small) {
            Path2D stub = new Path2D.Double();
            stub.moveTo(-60, 40);
            stub.lineTo(-14, 40);
            stub.quadTo(-6, 40, -6, 48);
            stub.lineTo(-6, 60);
            neonLine(g, stub, width * 0.8);
        }
        // Dots in the corridor, leading to Flux.
        double dot = small ? 6 : 4.2;
        for (int i = 0; i < (small ? 2 : 3); i++) {
            diamond(g, -38 + i * 13, 4, dot, DOT, 255);
        }
        g.setTransform(saved);
    }

    private static void neonLine(Graphics2D g, Shape path, double width) {
        for (int i = 8; i >= 1; i--) {
            g.setStroke(new BasicStroke((float) (width * (1 + i * 0.35)), BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            g.setColor(alpha(WALL, 12));
            g.draw(path);
        }
        g.setStroke(new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(WALL);
        g.draw(path);
        g.setStroke(new BasicStroke((float) (width * 0.3), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        g.setColor(alpha(Color.WHITE, 150));
        g.draw(path);
    }

    private static void diamond(Graphics2D g, double x, double y, double size, Color color,
                                int alpha) {
        Path2D d = new Path2D.Double();
        d.moveTo(x, y - size);
        d.lineTo(x + size, y);
        d.lineTo(x, y + size);
        d.lineTo(x - size, y);
        d.closePath();
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) (size * 2),
                new float[] {0f, 1f}, new Color[] {alpha(color, alpha / 3), alpha(color, 0)}));
        g.fill(new Ellipse2D.Double(x - size * 2, y - size * 2, size * 4, size * 4));
        g.setColor(alpha(color, alpha));
        g.fill(d);
    }

    /**
     * Flux: a mint ball with a leaf, big eyes and a smile, looking ahead
     * to the right. {@code mono} draws only its silhouette in white.
     */
    private static void flux(Graphics2D g, double cx, double cy, double r, boolean small,
                             boolean mono) {
        if (mono) {
            g.setColor(Color.WHITE);
            g.fill(leaf(cx, cy, r));
            g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
            // Eyes and smile cut out, so the silhouette stays a face when
            // the launcher tints it.
            g.setComposite(java.awt.AlphaComposite.Clear);
            for (int side = -1; side <= 1; side += 2) {
                double ex = cx + side * r * 0.3 + r * 0.08;
                double ey = cy - r * 0.08;
                g.fill(new Ellipse2D.Double(ex - r * 0.2, ey - r * 0.27, r * 0.4, r * 0.54));
            }
            g.setStroke(new BasicStroke((float) (r * 0.12), BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            g.draw(new Arc2D.Double(cx - r * 0.2, cy + r * 0.02, r * 0.5, r * 0.42, 200, 140,
                    Arc2D.OPEN));
            g.setComposite(java.awt.AlphaComposite.SrcOver);
            return;
        }
        // Glow.
        g.setPaint(new RadialGradientPaint(new Point2D.Double(cx, cy), (float) (r * 1.7),
                new float[] {0.5f, 1f}, new Color[] {alpha(PLAYER, 110), alpha(PLAYER, 0)}));
        g.fill(new Ellipse2D.Double(cx - r * 1.7, cy - r * 1.7, r * 3.4, r * 3.4));
        // Leaf behind the head.
        Shape leaf = leaf(cx, cy, r);
        g.setColor(LEAF);
        g.fill(leaf);
        g.setColor(LEAF_RIM);
        g.setStroke(new BasicStroke((float) (r * 0.07)));
        g.draw(leaf);
        // Head.
        g.setColor(PLAYER_RIM);
        g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
        double inner = r * 0.9;
        g.setPaint(new RadialGradientPaint(new Point2D.Double(cx - r * 0.35, cy - r * 0.4),
                (float) (r * 1.5), new float[] {0f, 0.55f, 1f},
                new Color[] {PLAYER_LIGHT, PLAYER, PLAYER_DARK}));
        g.fill(new Ellipse2D.Double(cx - inner, cy - inner, 2 * inner, 2 * inner));
        if (!small) {
            g.setColor(alpha(Color.WHITE, 90));
            g.fill(new Ellipse2D.Double(cx - r * 0.62, cy - r * 0.72, r * 0.62, r * 0.36));
        }
        // Eyes, looking right.
        for (int side = -1; side <= 1; side += 2) {
            double ex = cx + side * r * 0.3 + r * 0.08;
            double ey = cy - r * 0.08;
            double ew = r * (small ? 0.34 : 0.28);
            double eh = r * (small ? 0.4 : 0.36);
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(ex - ew, ey - eh, 2 * ew, 2 * eh));
            double pr = ew * 0.62;
            double px = ex + ew * 0.3;
            double py = ey + eh * 0.12;
            g.setColor(PUPIL);
            g.fill(new Ellipse2D.Double(px - pr, py - pr, 2 * pr, 2 * pr));
            if (!small) {
                g.setColor(Color.WHITE);
                double gl = pr * 0.38;
                g.fill(new Ellipse2D.Double(px - pr * 0.35 - gl, py - pr * 0.4 - gl, 2 * gl, 2 * gl));
            }
        }
        if (!small) {
            // Cheeks and smile.
            for (int side = -1; side <= 1; side += 2) {
                g.setColor(alpha(CHEEK, 120));
                double chx = cx + side * r * 0.55 + r * 0.06;
                g.fill(new Ellipse2D.Double(chx - r * 0.15, cy + r * 0.24, r * 0.3, r * 0.17));
            }
            g.setColor(MOUTH);
            g.setStroke(new BasicStroke((float) (r * 0.09), BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            g.draw(new Arc2D.Double(cx - r * 0.2, cy + r * 0.02, r * 0.5, r * 0.42, 200, 140,
                    Arc2D.OPEN));
        }
    }

    private static Shape leaf(double cx, double cy, double r) {
        Path2D leaf = new Path2D.Double();
        double bx = cx + r * 0.05;
        double by = cy - r * 0.85;
        leaf.moveTo(bx, by);
        leaf.curveTo(bx + r * 0.05, by - r * 0.55, bx + r * 0.55, by - r * 0.6, bx + r * 0.62,
                by - r * 0.62);
        leaf.curveTo(bx + r * 0.6, by - r * 0.2, bx + r * 0.3, by + r * 0.02, bx, by);
        leaf.closePath();
        return leaf;
    }

    private static Color alpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }

    private static Graphics2D graphics(BufferedImage image) {
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return g;
    }

    // ---- File formats

    private static byte[] png(BufferedImage image) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private static byte[] ico(int... sizes) throws IOException {
        ByteArrayOutputStream images = new ByteArrayOutputStream();
        ByteBuffer index =
                ByteBuffer.allocate(6 + 16 * sizes.length).order(ByteOrder.LITTLE_ENDIAN);
        index.putShort((short) 0).putShort((short) 1).putShort((short) sizes.length);
        for (int size : sizes) {
            byte[] png = png(full(size));
            index.put((byte) size).put((byte) size).putShort((short) 0); // 256 is written as 0
            index.putShort((short) 1).putShort((short) 32);
            index.putInt(png.length).putInt(index.capacity() + images.size());
            images.writeBytes(png);
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes(index.array());
        images.writeTo(out);
        return out.toByteArray();
    }

    /**
     * The sizes as Apple's iconutil writes them. The two smallest are not
     * PNG: the Finder shows a PNG in "icp4" and "icp5" as noise in its lists.
     */
    private static byte[] icns() throws IOException {
        Map<String, Integer> kinds = new LinkedHashMap<>();
        kinds.put("ic11", 32);
        kinds.put("ic12", 64);
        kinds.put("ic07", 128);
        kinds.put("ic13", 256);
        kinds.put("ic08", 256);
        kinds.put("ic14", 512);
        kinds.put("ic09", 512);
        kinds.put("ic10", 1024);
        ByteArrayOutputStream images = new ByteArrayOutputStream();
        images.writeBytes(block("ic04", argb(16)));
        images.writeBytes(block("ic05", argb(32)));
        for (Map.Entry<String, Integer> kind : kinds.entrySet()) {
            images.writeBytes(block(kind.getKey(), png(full(kind.getValue()))));
        }
        return block("icns", images.toByteArray());
    }

    /** "ARGB", then alpha, red, green and blue of all pixels, each in runs of up to 128 bytes. */
    private static byte[] argb(int size) {
        int[] pixels = full(size).getRGB(0, 0, size, size, null, 0, size);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes("ARGB".getBytes(StandardCharsets.US_ASCII));
        for (int shift = 24; shift >= 0; shift -= 8) {
            for (int start = 0; start < pixels.length; start += 128) {
                int count = Math.min(128, pixels.length - start);
                out.write(count - 1); // a run of bytes as they are
                for (int i = start; i < start + count; i++) {
                    out.write(pixels[i] >>> shift & 0xFF);
                }
            }
        }
        return out.toByteArray();
    }

    private static byte[] block(String name, byte[] content) {
        return ByteBuffer.allocate(8 + content.length)
                .put(name.getBytes(StandardCharsets.US_ASCII))
                .putInt(8 + content.length)
                .put(content)
                .array();
    }
}
