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
import de.mazeflux.core.sim.EnemyType;
import de.mazeflux.core.sim.GameSimulation;
import de.mazeflux.core.sim.GameState;
import de.mazeflux.core.sim.Player;

/**
 * Draws the maze and everything in it: dots, orbs, the gem, the chasers,
 * the player's figure and the effects.
 */
public final class WorldRenderer implements Disposable {

    private final Brush brush;
    private final Effects effects;
    private final Color scratch = new Color();
    private final Color scratch2 = new Color();

    private Texture mazeTexture;
    private TextureRegion mazeRegion;
    private TileMap mazeMap;
    private int mazeTile;
    private int mazeLevel;

    /** Pixel layout of the maze on screen. */
    private float originX;
    private float originY;
    private float tile;
    private int mapHeight;

    /** Animation state of the player's figure. */
    private float lastDotTime = -10f;
    private float blinkAt = 2.5f;

    public WorldRenderer(Brush brush, Effects effects) {
        this.brush = brush;
        this.effects = effects;
    }

    /** Called when the player eats a dot, to open the mouth. */
    public void onDotEaten(float clock) {
        lastDotTime = clock;
    }

    /** @return the tile size in pixels used for the last layout */
    public float tileSize() {
        return tile;
    }

    /** Fits the maze into the given area (pixels, y up). */
    public void layout(TileMap map, float x, float y, float width, float height) {
        int size = (int) Math.floor(Math.min(width / map.width(), height / map.height()));
        tile = Math.max(4, size);
        mapHeight = map.height();
        originX = (float) Math.floor(x + (width - tile * map.width()) / 2f);
        originY = (float) Math.floor(y + (height - tile * map.height()) / 2f);
    }

    /** @return screen x of a tile-unit x position (tile centers at integers) */
    public float screenX(float tileX) {
        return originX + (tileX + 0.5f) * tile;
    }

    /** @return screen y of a tile-unit y position */
    public float screenY(float tileY) {
        return originY + (mapHeight - tileY - 0.5f) * tile;
    }

    public void render(GameSimulation sim, BitmapFont font, float time) {
        TileMap map = sim.level().tileMap();
        ensureMaze(map, sim.difficulty().level());
        float shakeX = effects.shakeX(time) * tile;
        float shakeY = effects.shakeY(time) * tile;
        float savedX = originX;
        float savedY = originY;
        originX += shakeX;
        originY += shakeY;
        float alpha = sim.alpha();
        float clock = sim.clock();

        Color wall = Palette.wall(sim.difficulty().level());
        brush.glow(Art.Sprite.GLOW, originX + tile * map.width() / 2f,
                originY + tile * map.height() / 2f, tile * map.width() * 1.6f,
                tile * map.height() * 1.3f, 0f, wall, 0.10f);
        float mazeAlpha = 1f;
        Color mazeTint = Color.WHITE;
        if (sim.state() == GameState.LEVEL_CLEAR) {
            boolean bright = ((int) (sim.stateTime() * 6f)) % 2 == 0;
            mazeTint = bright ? Color.WHITE : scratch.set(0.55f, 0.55f, 0.7f, 1f);
        }
        brush.region(mazeRegion, originX, originY, tile * map.width(), tile * map.height(),
                mazeTint, mazeAlpha);
        drawGate(map, clock);
        drawDots(sim, clock);
        drawGem(sim, clock);
        boolean showActors = sim.state() != GameState.LEVEL_CLEAR || sim.stateTime() < 0.4f;
        if (showActors) {
            for (Enemy enemy : sim.enemies()) {
                if (sim.state() == GameState.DYING && sim.stateTime() > 0.5f) {
                    continue;
                }
                drawEnemy(sim, enemy, alpha, clock);
            }
        }
        if (sim.state() != GameState.GAME_OVER) {
            drawPlayer(sim, alpha, clock);
        }
        drawEffects(font);
        drawReadyMessage(sim, font);
        originX = savedX;
        originY = savedY;
    }

    private void ensureMaze(TileMap map, int level) {
        int size = Math.round(tile);
        if (mazeTexture != null && mazeMap == map && mazeTile == size && mazeLevel == level) {
            return;
        }
        if (mazeTexture != null) {
            mazeTexture.dispose();
        }
        mazeTexture = Art.paintMaze(map, size, Palette.wall(level));
        mazeRegion = new TextureRegion(mazeTexture);
        mazeMap = map;
        mazeTile = size;
        mazeLevel = level;
    }

    private void drawGate(TileMap map, float clock) {
        for (int y = 0; y < map.height(); y++) {
            for (int x = 0; x < map.width(); x++) {
                if (map.tileAt(x, y) == TileType.GATE) {
                    float pulse = 0.75f + 0.25f * (float) Math.sin(clock * 3f);
                    brush.glow(Art.Sprite.GLOW, screenX(x), screenY(y), tile * 1.6f,
                            tile * 0.8f, 0f, Palette.GATE, 0.35f * pulse);
                    brush.draw(Art.Sprite.BROW, screenX(x), screenY(y), tile * 1.2f,
                            tile * 0.26f, 0f, Palette.GATE, pulse);
                }
            }
        }
    }

    private void drawDots(GameSimulation sim, float clock) {
        for (GridPosition dot : sim.dots()) {
            brush.draw(Art.Sprite.DISC, screenX(dot.x()), screenY(dot.y()), tile * 0.19f,
                    Palette.DOT, 1f);
        }
        float pulse = 0.5f + 0.5f * (float) Math.sin(clock * 5f);
        for (GridPosition orb : sim.orbs()) {
            float x = screenX(orb.x());
            float y = screenY(orb.y());
            brush.glow(Art.Sprite.GLOW, x, y, tile * (1.5f + 0.3f * pulse), Palette.ORB,
                    0.45f + 0.25f * pulse);
            brush.draw(Art.Sprite.BALL, x, y, tile * (0.5f + 0.06f * pulse), Palette.ORB, 1f);
            brush.draw(Art.Sprite.DISC, x - tile * 0.06f, y + tile * 0.06f, tile * 0.14f,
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
        float y = screenY(gem.y()) + (float) Math.sin(clock * 4f) * tile * 0.06f;
        scratch.fromHsv((clock * 90f) % 360f, 0.55f, 1f);
        scratch.a = 1f;
        brush.glow(Art.Sprite.GLOW, x, y, tile * 1.8f, scratch, 0.5f);
        brush.draw(Art.Sprite.GEM, x, y, tile * 0.8f, scratch, 1f);
        brush.glow(Art.Sprite.SPARK, x + tile * 0.2f, y + tile * 0.25f,
                tile * 0.5f * (0.6f + 0.4f * (float) Math.sin(clock * 9f)),
                tile * 0.5f * (0.6f + 0.4f * (float) Math.sin(clock * 9f)),
                clock * 90f, Color.WHITE, 0.9f);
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
        if (sim.state() == GameState.DYING) {
            float t = sim.stateTime();
            if (t > 0.25f) {
                scale = Math.max(0f, 1f - (t - 0.25f) / 0.35f);
                rotation = (t - 0.25f) * 900f;
            } else {
                scale = 1f + 0.15f * (float) Math.sin(t * 60f);
            }
            if (scale <= 0f) {
                return;
            }
        }
        int flow = sim.flowLevel();
        float squash = 0f;
        if (player.isMoving()) {
            squash = 0.07f * (float) Math.sin(clock * 22f);
        }
        float sx = scale * (1f + (dx != 0f ? squash : -squash));
        float sy = scale * (1f + (dy != 0f ? squash : -squash));

        brush.glow(Art.Sprite.GLOW, x, y, tile * (1.5f + 0.25f * flow),
                Palette.PLAYER_GLOW, 0.22f + 0.1f * flow);
        brush.draw(Art.Sprite.DISC, x, y, size * sx, size * sy, rotation, Palette.PLAYER_RIM, 1f);
        brush.draw(Art.Sprite.BALL, x, y, size * sx * 0.86f, size * sy * 0.86f, rotation,
                Palette.PLAYER, 1f);
        if (scale < 1f && sim.state() == GameState.DYING && sim.stateTime() > 0.25f) {
            return;
        }
        // The face looks where the figure goes.
        float faceX = x + dx * tile * 0.13f;
        float faceY = y + dy * tile * 0.1f + tile * 0.03f;
        float open = clock - lastDotTime < 0.22f
                ? Math.abs((float) Math.sin((clock - lastDotTime) * 14f)) : 0f;
        boolean blink = isBlinking(clock);
        float eyeSize = tile * 0.3f * scale;
        float eyeGap = tile * 0.18f * scale;
        float eyeY = faceY + tile * 0.1f * scale;
        for (int side = -1; side <= 1; side += 2) {
            float ex = faceX + side * eyeGap;
            brush.draw(Art.Sprite.DISC, ex, eyeY, eyeSize, blink ? eyeSize * 0.18f : eyeSize,
                    0f, Palette.EYE_WHITE, 1f);
            if (!blink) {
                brush.draw(Art.Sprite.DISC, ex + dx * tile * 0.045f, eyeY + dy * tile * 0.045f,
                        eyeSize * 0.52f, Palette.PUPIL, 1f);
            }
        }
        float mouthW = tile * (0.24f + 0.07f * open) * scale;
        float mouthH = tile * (0.07f + 0.22f * open) * scale;
        brush.draw(Art.Sprite.DISC, faceX, faceY - tile * 0.18f * scale, mouthW, mouthH, 0f,
                Palette.MOUTH, 1f);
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
        boolean scared = enemy.isScared();
        Color tint = body;
        Color rim = scratch2.set(Palette.rim(body));
        if (scared) {
            boolean flashing = enemy.scaredLeft() < 2f && ((int) (clock * 8f)) % 2 == 0;
            tint = flashing ? Palette.SCARED_FLASH : Palette.SCARED;
            rim = scratch2.set(Palette.SCARED_RIM);
        }
        float size = tile * 1.08f;
        float wobble = scared ? 0.06f * (float) Math.sin(clock * 30f + enemy.index()) : 0f;
        float sx = 1f + wobble;
        float sy = 1f - wobble;
        Art.Sprite sprite = spriteOf(enemy.type());
        float rotation = 0f;
        if (enemy.type() == EnemyType.DART && !scared) {
            rotation = (float) Math.toDegrees(Math.atan2(dy, dx));
        } else if (enemy.type() == EnemyType.DRIFTER) {
            rotation = clock * (enemy.isCharging() ? 540f : 50f);
        }
        if (!scared) {
            brush.glow(Art.Sprite.GLOW, x, y, tile * (enemy.isCharging() ? 2.0f : 1.4f), body,
                    enemy.isCharging() ? 0.55f : 0.22f);
        }
        brush.draw(sprite, x, y, size * sx, size * sy, rotation, rim, 1f);
        brush.draw(sprite, x, y, size * sx * 0.8f, size * sy * 0.8f, rotation, tint, 1f);
        drawEnemyFace(enemy, x, y, dx, dy, scared);
    }

    private void drawEnemyFace(Enemy enemy, float x, float y, float dx, float dy,
                               boolean scared) {
        float faceY = y + (enemy.type() == EnemyType.PINCER ? -tile * 0.07f : tile * 0.02f);
        float eyeGap = tile * 0.16f;
        if (scared) {
            for (int side = -1; side <= 1; side += 2) {
                brush.draw(Art.Sprite.DISC, x + side * eyeGap, faceY + tile * 0.06f,
                        tile * 0.18f, Palette.EYE_WHITE, 1f);
                brush.draw(Art.Sprite.DISC, x + side * eyeGap, faceY + tile * 0.06f,
                        tile * 0.06f, Palette.PUPIL, 1f);
            }
            brush.draw(Art.Sprite.DISC, x, faceY - tile * 0.13f, tile * 0.12f, tile * 0.1f, 0f,
                    Palette.MOUTH, 1f);
            return;
        }
        float lookX = dx * tile * 0.06f;
        float lookY = dy * tile * 0.06f;
        for (int side = -1; side <= 1; side += 2) {
            float ex = x + side * eyeGap + lookX;
            float ey = faceY + tile * 0.04f + lookY;
            brush.draw(Art.Sprite.DISC, ex, ey, tile * 0.28f, Palette.EYE_WHITE, 1f);
            brush.draw(Art.Sprite.DISC, ex + dx * tile * 0.04f, ey + dy * tile * 0.04f,
                    tile * 0.14f, Palette.PUPIL, 1f);
            if (enemy.type() == EnemyType.BRUTE) {
                brush.draw(Art.Sprite.BROW, ex - side * tile * 0.01f, ey + tile * 0.13f,
                        tile * 0.22f, tile * 0.07f, side * -22f, Palette.PUPIL, 1f);
            }
        }
    }

    private static Art.Sprite spriteOf(EnemyType type) {
        switch (type) {
            case BRUTE:
                return Art.Sprite.BOX;
            case DART:
                return Art.Sprite.DART;
            case PINCER:
                return Art.Sprite.CRAB;
            default:
                return Art.Sprite.STAR;
        }
    }

    /** "LEVEL n" / "BEREIT?" and "LOS!" under the pen, where the eye already is. */
    private void drawReadyMessage(GameSimulation sim, BitmapFont font) {
        if (sim.state() != GameState.READY) {
            return;
        }
        float t = sim.stateTime();
        boolean go = t > GameSimulation.READY_SECONDS - 0.5f;
        String text = go ? "LOS!" : (sim.round() == 1 ? "LEVEL " + sim.difficulty().level()
                : "BEREIT?");
        GridPosition anchor = sim.messageTile();
        float x = screenX(anchor.x());
        float y = screenY(anchor.y());
        float size = tile * 0.55f;
        if (go) {
            size *= 1f + 0.4f * Math.max(0f, 1f - (t - GameSimulation.READY_SECONDS + 0.5f) * 5f);
        }
        float width = brush.measure(font, text, size);
        brush.draw(Art.Sprite.BROW, x, y, width + size * 2f, size * 2.3f, 0f,
                Palette.BACKGROUND, 0.85f);
        brush.text(font, text, x, y, size, go ? Palette.ACCENT : Palette.TEXT, 1f, 0);
    }

    // ---------------------------------------------------------------- effects

    private void drawEffects(BitmapFont font) {
        for (Effects.Particle p : effects.particles()) {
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
        for (Effects.Popup p : effects.popups()) {
            float life = 1f - p.age / p.life;
            float grow = Math.min(1f, p.age * 8f);
            brush.text(font, p.text, screenX(p.x), screenY(p.y), tile * 0.42f * p.scale * grow,
                    p.color, Math.min(1f, life * 2f), 0);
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
