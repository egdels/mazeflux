package de.mazeflux.core.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;

import de.mazeflux.core.level.GridPosition;
import de.mazeflux.core.level.TileMap;
import de.mazeflux.core.level.TileType;
import de.mazeflux.core.sim.Direction;
import de.mazeflux.core.sim.Enemy;
import de.mazeflux.core.sim.GameSimulation;
import de.mazeflux.core.sim.GameState;
import de.mazeflux.core.sim.Player;

/**
 * Draws the maze and everything in it: dots, orbs, the gem, the spawn
 * portal, the tunnel gates, the chasers, the player's figure and the
 * effects.
 */
public final class WorldRenderer implements Disposable {

    /** Dots left from which the last ones glow. */
    private static final int LAST_DOTS = 15;

    private final Brush brush;
    private final Effects effects;
    private final Figures figures;
    private final Color scratch = new Color();
    private final Color scratch2 = new Color();

    private Texture mazeTexture;
    private TextureRegion mazeRegion;
    private int mazeKey;

    /** Pixel layout of the maze on screen. */
    private float originX;
    private float originY;
    private float tile;
    private int mapWidth;
    private int mapHeight;

    /** Animation state of the player's figure, in simulation clock seconds. */
    private float lastDotTime = -10f;
    private float blinkAt = 2.5f;

    public WorldRenderer(Brush brush, Effects effects) {
        this.brush = brush;
        this.effects = effects;
        this.figures = new Figures(brush);
    }

    /** Called when the player eats a dot, to open the mouth. */
    public void onDotEaten(float clock) {
        lastDotTime = clock;
    }

    /** Forgets animation timing; call when a new simulation (with a new clock) starts. */
    public void resetAnimation() {
        lastDotTime = -10f;
        blinkAt = 2.5f;
    }

    /** @return the tile size in pixels used for the last layout */
    public float tileSize() {
        return tile;
    }

    /** @return bottom edge of the maze including its frame, in pixels (y up) */
    public float mazeBottom() {
        return originY - MazePainter.MARGIN * tile;
    }

    /** @return left edge of the maze including its frame */
    public float mazeLeft() {
        return originX - MazePainter.MARGIN * tile;
    }

    /** @return width of the maze including its frame */
    public float mazeWidth() {
        return (mapWidth + 2f * MazePainter.MARGIN) * tile;
    }

    /**
     * Fits the maze with its frame into the given area (pixels, y up):
     * as large as possible, centered horizontally, at the top.
     */
    public void layout(TileMap map, float x, float y, float width, float height) {
        float outerW = map.width() + 2f * MazePainter.MARGIN;
        float outerH = map.height() + 2f * MazePainter.MARGIN;
        tile = Math.max(4f, Math.min(width / outerW, height / outerH));
        mapWidth = map.width();
        mapHeight = map.height();
        originX = x + (width - tile * outerW) / 2f + MazePainter.MARGIN * tile;
        originY = y + height - tile * outerH + MazePainter.MARGIN * tile;
    }

    /** @return screen x of a tile-unit x position (tile centers at integers) */
    public float screenX(float tileX) {
        return originX + (tileX + 0.5f) * tile;
    }

    /** @return screen y of a tile-unit y position */
    public float screenY(float tileY) {
        return originY + (mapHeight - tileY - 0.5f) * tile;
    }

    /** From this many dots left on, an arrow points to the nearest one. */
    static final int POINTER_DOTS = 12;
    /** The gem's ring is full while at least this much time is left. */
    private static final float GEM_RING_SECONDS = 9f;

    public void render(GameSimulation sim, BitmapFont font, float time) {
        TileMap map = sim.level().tileMap();
        int level = sim.difficulty().level();
        ensureMaze(map, level);
        float shakeX = effects.shakeX(time) * tile;
        float shakeY = effects.shakeY(time) * tile;
        float savedX = originX;
        float savedY = originY;
        originX += shakeX;
        originY += shakeY;
        float alpha = sim.alpha();
        float clock = sim.clock();
        Color wall = Palette.wall(level);

        brush.glow(Art.Sprite.GLOW, originX + tile * mapWidth / 2f,
                originY + tile * mapHeight / 2f, tile * mapWidth * 1.7f,
                tile * mapHeight * 1.3f, 0f, wall, 0.12f);
        float margin = MazePainter.MARGIN * tile;
        brush.region(mazeRegion, originX - margin, originY - margin,
                tile * mapWidth + 2f * margin, tile * mapHeight + 2f * margin, Color.WHITE, 1f);
        if (sim.state() == GameState.LEVEL_CLEAR && sim.stateTime() < 0.9f) {
            // The walls light up twice.
            float pulse = (float) Math.max(0.0, Math.sin(sim.stateTime() * Math.PI / 0.45f));
            brush.glowRegion(mazeRegion, originX - margin, originY - margin,
                    tile * mapWidth + 2f * margin, tile * mapHeight + 2f * margin, Color.WHITE,
                    0.6f * pulse);
        }
        drawTunnels(map, wall, clock);
        drawPortal(sim, map, wall, clock);
        drawDots(sim, wall, clock);
        drawGem(sim, clock);
        drawTrails();

        boolean showActors = sim.state() != GameState.LEVEL_CLEAR || sim.stateTime() < 0.4f;
        boolean hideChasers = sim.state() == GameState.DYING && sim.stateTime() > 0.5f;
        if (showActors && !hideChasers) {
            for (Enemy enemy : sim.enemies()) {
                if (enemy.mode() != Enemy.Mode.EATEN) {
                    figures.shadow(screenX(enemy.renderX(alpha)), screenY(enemy.renderY(alpha)),
                            tile, 1f);
                }
            }
            for (Enemy enemy : sim.enemies()) {
                drawEnemy(sim, enemy, alpha, clock);
            }
        }
        drawDotPointer(sim, alpha, clock);
        if (sim.state() != GameState.GAME_OVER) {
            drawPlayer(sim, alpha, clock);
        }
        drawEffects(font);
        drawReadyMessage(sim, font, wall);
        originX = savedX;
        originY = savedY;
    }

    private void ensureMaze(TileMap map, int level) {
        // Painting costs time and memory; above this size the GPU scales.
        int size = Math.min(64, Math.round(tile));
        int key = 31 * (31 * mapKey(map) + size) + Palette.wall(level).hashCode();
        if (mazeTexture != null && mazeKey == key) {
            return;
        }
        if (mazeTexture != null) {
            mazeTexture.dispose();
        }
        mazeTexture = MazePainter.paint(map, size, Palette.wall(level));
        mazeRegion = new TextureRegion(mazeTexture);
        mazeKey = key;
    }

    /** @return a hash of the maze's walls, so a reloaded equal maze is not repainted */
    private static int mapKey(TileMap map) {
        int hash = map.width() * 977 + map.height();
        for (int y = 0; y < map.height(); y++) {
            for (int x = 0; x < map.width(); x++) {
                hash = hash * 31 + map.tileAt(x, y).ordinal();
            }
        }
        return hash;
    }

    /** Tunnel mouths on the border are glowing gates. */
    private void drawTunnels(TileMap map, Color wall, float clock) {
        for (int y = 0; y < map.height(); y++) {
            for (int x = 0; x < map.width(); x += map.width() - 1) {
                if (map.tileAt(x, y) != TileType.TELEPORT) {
                    continue;
                }
                float side = x == 0 ? -1f : 1f;
                float gx = screenX(x) + side * tile * 0.6f;
                float gy = screenY(y);
                scratch.set(wall).lerp(Color.WHITE, 0.35f);
                brush.glow(Art.Sprite.GLOW, gx, gy, tile * 1.2f, tile * 2.2f, 0f, scratch, 0.5f);
                for (int i = 0; i < 3; i++) {
                    float phase = (clock * 0.8f + i / 3f) % 1f;
                    brush.glow(Art.Sprite.RING, gx - side * phase * tile * 0.6f, gy,
                            tile * 0.4f * (1f - phase * 0.5f), tile * 1.1f * (1f - phase * 0.4f),
                            0f, scratch, 0.8f * (1f - phase));
                }
            }
        }
    }

    /** The chasers' home: a slowly turning vortex instead of a house with a door. */
    private void drawPortal(GameSimulation sim, TileMap map, Color wall, float clock) {
        if (sim.pen().isEmpty()) {
            return;
        }
        float minX = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        for (GridPosition p : sim.pen()) {
            minX = Math.min(minX, p.x());
            maxX = Math.max(maxX, p.x());
            minY = Math.min(minY, p.y());
            maxY = Math.max(maxY, p.y());
        }
        float cx = screenX((minX + maxX) / 2f);
        float cy = screenY((minY + maxY) / 2f);
        float w = (maxX - minX + 1f) * tile;
        float h = (maxY - minY + 1f) * tile;
        scratch.set(wall).lerp(Color.WHITE, 0.3f);
        brush.glow(Art.Sprite.GLOW, cx, cy, w * 1.1f, h * 1.8f, 0f, scratch, 0.35f);
        for (int i = 0; i < 3; i++) {
            float phase = (clock * 0.35f + i / 3f) % 1f;
            brush.glow(Art.Sprite.RING, cx, cy, w * (1f - phase * 0.8f),
                    h * (1.1f - phase * 0.7f), 0f, scratch, 0.45f * phase);
        }
        for (int i = 0; i < 6; i++) {
            double a = clock * 1.4f + i * Math.PI / 3;
            float px = cx + (float) Math.cos(a) * w * 0.42f;
            float py = cy + (float) Math.sin(a) * h * 0.3f;
            brush.glow(Art.Sprite.SPARK, px, py, tile * 0.3f, tile * 0.3f, clock * 200f, scratch,
                    0.7f);
        }
        // The way out: a faint shimmer, passable only for chasers.
        for (int y = 0; y < map.height(); y++) {
            for (int x = 0; x < map.width(); x++) {
                if (map.tileAt(x, y) != TileType.GATE) {
                    continue;
                }
                for (int i = 0; i < 3; i++) {
                    float phase = (clock * 0.9f + i / 3f) % 1f;
                    brush.glow(Art.Sprite.DISC, screenX(x) + (phase - 0.5f) * tile * 0.9f,
                            screenY(y) + (float) Math.sin(phase * 6.28f) * tile * 0.08f,
                            tile * 0.12f, scratch, 0.6f * (float) Math.sin(phase * Math.PI));
                }
            }
        }
    }

    private void drawDots(GameSimulation sim, Color wall, float clock) {
        scratch.set(Palette.DOT).lerp(wall, 0.18f);
        boolean last = sim.dots().size() <= LAST_DOTS;
        float pulse = 0.5f + 0.5f * (float) Math.sin(clock * 6f);
        for (GridPosition dot : sim.dots()) {
            float x = screenX(dot.x());
            float y = screenY(dot.y());
            if (last) {
                brush.glow(Art.Sprite.GLOW, x, y, tile * (1f + 0.4f * pulse), scratch,
                        0.4f + 0.3f * pulse);
            }
            brush.draw(Art.Sprite.DISC, x, y, tile * (last ? 0.25f : 0.19f), scratch, 1f);
        }
        Color orb = Palette.orb(sim.difficulty().level());
        float beat = 0.5f + 0.5f * (float) Math.sin(clock * 9.4f);
        for (GridPosition p : sim.orbs()) {
            float x = screenX(p.x());
            float y = screenY(p.y());
            brush.glow(Art.Sprite.GLOW, x, y, tile * (1.6f + 0.4f * beat), orb, 0.4f + 0.3f * beat);
            float ring = (clock * 1.5f) % 1f;
            float rs = tile * (0.5f + 0.7f * ring);
            brush.glow(Art.Sprite.RING, x, y, rs, rs, 0f, orb, 0.8f * (1f - ring));
            brush.draw(Art.Sprite.BALL, x, y, tile * (0.5f + 0.08f * beat), orb, 1f);
            brush.glow(Art.Sprite.SPARK, x, y, tile * 0.55f, tile * 0.55f, clock * 120f,
                    Palette.ORB_CORE, 0.9f);
        }
    }

    private void drawGem(GameSimulation sim, float clock) {
        GridPosition gem = sim.gem();
        if (gem == null) {
            return;
        }
        if (sim.gemLeft() < 2f && ((int) (clock * 8f)) % 2 == 0) {
            return;
        }
        float x = screenX(gem.x());
        float y = screenY(gem.y()) + (float) Math.sin(clock * 6.28f) * tile * 0.08f;
        scratch.fromHsv((clock * 90f) % 360f, 0.5f, 1f);
        scratch.a = 1f;
        float halo = 0.5f + 0.5f * (float) Math.sin(clock * 5f);
        brush.glow(Art.Sprite.GLOW, x, y, tile * (2f + 0.5f * halo), scratch, 0.45f + 0.2f * halo);
        brush.draw(Art.Sprite.GEM, x, y, tile * 0.95f, scratch, 1f);
        // A ring around it shrinks with the time left.
        float left = Math.min(1f, sim.gemLeft() / GEM_RING_SECONDS);
        brush.glow(Art.Sprite.RING, x, y, tile * (1.3f + 0.9f * left), scratch, 0.25f + 0.35f * left);
        for (int i = 0; i < 2; i++) {
            double a = clock * 2.5f + i * Math.PI;
            float sx = x + (float) Math.cos(a) * tile * 0.5f;
            float sy = y + (float) Math.sin(a) * tile * 0.5f;
            float s = tile * 0.4f * (0.6f + 0.4f * (float) Math.sin(clock * 9f + i));
            brush.glow(Art.Sprite.SPARK, sx, sy, s, s, clock * 90f, Color.WHITE, 0.9f);
        }
    }

    /**
     * Near the end of a level a small arrow next to the player points
     * towards the nearest dot, so the last few are not a search.
     */
    private void drawDotPointer(GameSimulation sim, float alpha, float clock) {
        if (sim.state() != GameState.RUNNING || sim.dotsLeft() > POINTER_DOTS) {
            return;
        }
        GridPosition dot = sim.nearestDot();
        if (dot == null) {
            return;
        }
        Player player = sim.player();
        float px = player.renderX(alpha);
        float py = player.renderY(alpha);
        float dx = dot.x() - px;
        float dy = dot.y() - py;
        float distance = (float) Math.sqrt(dx * dx + dy * dy);
        if (distance < 2.5f) {
            return;
        }
        // Grid y grows downwards, screen y upwards.
        float angle = (float) Math.toDegrees(Math.atan2(-dy, dx));
        float reach = tile * (0.95f + 0.1f * (float) Math.sin(clock * 6f));
        float cos = (float) Math.cos(Math.toRadians(angle));
        float sin = (float) Math.sin(Math.toRadians(angle));
        float x = screenX(px) + cos * reach;
        float y = screenY(py) + sin * reach;
        float a = 0.8f + 0.2f * (float) Math.sin(clock * 6f);
        brush.glow(Art.Sprite.GLOW, x, y, tile * 1.3f, Palette.ACCENT, 0.45f * a);
        brush.draw(Art.Sprite.DART, x, y, tile * 0.62f, tile * 0.62f, angle, Palette.ACCENT, a);
    }

    // ---------------------------------------------------------------- player

    private void drawPlayer(GameSimulation sim, float alpha, float clock) {
        Player player = sim.player();
        float x = screenX(player.renderX(alpha));
        float y = screenY(player.renderY(alpha));
        Direction direction = player.direction();
        float dx = direction == null ? 0f : direction.dx();
        float dy = direction == null ? 0f : -direction.dy();
        float size = tile * 1.12f;
        float scale = 1f;
        float rotation = 0f;
        float squash = 0f;
        Figures.Mood mood = isBlinking(clock) ? Figures.Mood.BLINK : Figures.Mood.NORMAL;
        if (sim.state() == GameState.DYING) {
            float t = sim.stateTime();
            mood = Figures.Mood.HURT;
            if (t < 0.3f) {
                // Hit: squashed flat, then springs back.
                squash = -0.22f * (float) Math.cos(t * 26f) * (1f - t / 0.3f);
            } else {
                scale = Math.max(0f, 1f - (t - 0.3f) / 0.3f);
                rotation = (t - 0.3f) * 700f;
            }
            if (scale <= 0f) {
                return;
            }
        } else if (sim.state() == GameState.LEVEL_CLEAR) {
            mood = Figures.Mood.HAPPY;
            y += Math.abs((float) Math.sin(sim.stateTime() * 7f)) * tile * 0.35f;
        } else if (player.isMoving()) {
            squash = 0.07f * (float) Math.sin(clock * 22f);
        }
        float sinceDot = clock - lastDotTime;
        float open = sinceDot >= 0f && sinceDot < 0.22f
                ? Math.abs((float) Math.sin(sinceDot * 14f)) : 0f;
        if (open > 0f) {
            squash += 0.08f * open;
        }
        int flow = sim.flowLevel();
        brush.glow(Art.Sprite.GLOW, x, y, tile * (1.5f + 0.3f * flow), Palette.PLAYER_GLOW,
                0.2f + 0.1f * flow);
        figures.shadow(x, y, size * scale, 1f);
        figures.player(x, y, size, dx, dy, mood, open, squash, scale, rotation, clock);
    }

    private boolean isBlinking(float clock) {
        if (clock > blinkAt + 0.12f) {
            // Irregular but deterministic gaps between 2.5 and 5 seconds.
            blinkAt = clock + 2.5f + (clock * 7.3f) % 2.5f;
        }
        return clock >= blinkAt && clock <= blinkAt + 0.12f;
    }

    // ---------------------------------------------------------------- chasers

    private void drawEnemy(GameSimulation sim, Enemy enemy, float alpha, float clock) {
        float x = screenX(enemy.renderX(alpha));
        float y = screenY(enemy.renderY(alpha));
        Direction direction = enemy.direction();
        float dx = direction == null ? 0f : direction.dx();
        float dy = direction == null ? 0f : -direction.dy();
        Color body = Palette.enemy(enemy.type());
        if (enemy.mode() == Enemy.Mode.EATEN) {
            brush.glow(Art.Sprite.GLOW, x, y, tile * 1.0f, body, 0.6f);
            brush.glow(Art.Sprite.SPARK, x, y, tile * 0.7f, tile * 0.7f, clock * 720f,
                    Color.WHITE, 0.9f);
            return;
        }
        float bob = (float) Math.sin(clock * 7f + enemy.index() * 1.7f)
                * tile * (enemy.mode() == Enemy.Mode.IN_PEN ? 0.12f : 0.035f);
        y += bob;
        Figures.Look look = Figures.Look.NORMAL;
        float warn = 0f;
        boolean blink = ((int) (clock * 8f)) % 2 == 0;
        if (enemy.isScared()) {
            float total = sim.scaredSecondsForOrb();
            float ending = Math.max(0.8f, total * 0.3f);
            if (enemy.scaredLeft() < ending) {
                look = Figures.Look.SCARED_ENDING;
                warn = blink ? 1f : 0f;
            } else {
                look = Figures.Look.SCARED;
            }
        } else if (enemy.isCharging()) {
            look = Figures.Look.CHARGING;
        } else if (enemy.isWindingUp()) {
            look = Figures.Look.WINDUP;
        } else if (enemy.mode() == Enemy.Mode.IN_PEN && enemy.releaseIn() < 0.6f
                && sim.state() == GameState.RUNNING) {
            // About to come out.
            warn = blink ? 1f : 0f;
        }
        if (look == Figures.Look.CHARGING) {
            brush.glow(Art.Sprite.GLOW, x, y, tile * 2.0f, body, 0.55f);
        } else if (!enemy.isScared()) {
            brush.glow(Art.Sprite.GLOW, x, y, tile * 1.4f, body, 0.2f);
        }
        figures.chaser(enemy.type(), x, y, tile * 1.1f, dx, dy, look, warn, clock, enemy.index());
    }

    /** "Level n" / "Bereit?" and "Los!" under the portal, where the eye already is. */
    private void drawReadyMessage(GameSimulation sim, BitmapFont font, Color wall) {
        if (sim.state() != GameState.READY) {
            return;
        }
        float t = sim.stateTime();
        boolean go = t > GameSimulation.READY_SECONDS - 0.5f;
        String text = go ? "Los!" : (sim.round() == 1 ? "Level " + sim.difficulty().level()
                : "Bereit?");
        GridPosition anchor = sim.messageTile();
        float x = screenX(anchor.x());
        float y = screenY(anchor.y());
        float size = tile * 0.6f;
        if (go) {
            size *= 1f + 0.4f * Math.max(0f, 1f - (t - GameSimulation.READY_SECONDS + 0.5f) * 5f);
        }
        float width = brush.measure(font, text, size) + size * 2.2f;
        float height = size * 2.4f;
        scratch2.set(Palette.BACKGROUND).lerp(wall, 0.5f);
        brush.pill(x, y, width, height, scratch2, 1f);
        scratch2.set(Palette.BACKGROUND).lerp(wall, 0.12f);
        float edge = Math.max(2f, size * 0.1f);
        brush.pill(x, y, width - 2f * edge, height - 2f * edge, scratch2, 1f);
        brush.text(font, text, x, y, size, go ? Palette.ACCENT : Palette.TEXT, 1f, 0);
    }

    // ---------------------------------------------------------------- effects

    /** Light trails go under the figures. */
    private void drawTrails() {
        for (Effects.Particle p : effects.particles()) {
            if (p.sprite == Art.Sprite.GLOW) {
                drawParticle(p);
            }
        }
    }

    private void drawParticle(Effects.Particle p) {
        float life = 1f - p.age / p.life;
        float size = p.size * tile * (0.5f + 0.5f * life);
        if (p.additive) {
            brush.glow(p.sprite, screenX(p.x), screenY(p.y), size, size, p.age * 300f,
                    p.color, life);
        } else {
            brush.draw(p.sprite, screenX(p.x), screenY(p.y), size, size, p.age * 300f,
                    p.color, life);
        }
    }

    private void drawEffects(BitmapFont font) {
        for (Effects.Particle p : effects.particles()) {
            if (p.sprite != Art.Sprite.GLOW) {
                drawParticle(p);
            }
        }
        float left = originX;
        float right = originX + tile * mapWidth;
        for (Effects.Popup p : effects.popups()) {
            float life = 1f - p.age / p.life;
            float grow = Math.min(1f, p.age * 8f);
            float size = tile * 0.6f * p.scale * grow;
            if (size < 1f) {
                continue;
            }
            float half = brush.measure(font, p.text, size) / 2f;
            float x = Math.max(left + half, Math.min(right - half, screenX(p.x)));
            float y = screenY(p.y) + tile * 0.9f;
            float a = Math.min(1f, life * 2f);
            brush.outlinedText(font, p.text, x, y, size, p.color, a);
        }
    }

    @Override
    public void dispose() {
        if (mazeTexture != null) {
            mazeTexture.dispose();
            mazeTexture = null;
        }
    }
}
