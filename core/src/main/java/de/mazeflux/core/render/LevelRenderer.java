package de.mazeflux.core.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.HdpiUtils;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Disposable;

import de.mazeflux.core.level.GridPosition;
import de.mazeflux.core.level.Level;
import de.mazeflux.core.level.TileMap;
import de.mazeflux.core.level.TileType;
import de.mazeflux.core.sim.Direction;
import de.mazeflux.core.sim.EnemyActor;
import de.mazeflux.core.sim.EnemyState;
import de.mazeflux.core.sim.EnemyType;
import de.mazeflux.core.sim.GameSimulation;
import de.mazeflux.core.sim.PlayerActor;

/**
 * Renders a parsed level, the moving player and the enemies using
 * procedurally drawn filled shapes in a "digital network" style:
 * the maze looks like a circuit board. Walls are dark panels whose
 * edges facing a corridor glow like conductor traces, corridors
 * carry faint data-bus lines and teleporters are rotating ports.
 * Collectibles are small pulsing data bits (diamonds), energy items
 * are larger energy cores with a glow. The player is a bright light
 * pulse (data packet) with a white-hot core, a leading spark in the
 * movement direction and a fading trail while moving. Enemies are
 * corrupted process nodes: smooth, slowly rotating hexagons with a
 * soft glow, a dark core and a sensor bar that looks into their
 * movement direction; a subtle rotation wobble makes them feel
 * unstable without looking pixelated. Enemy states are not
 * distinguished by color alone: vulnerable processes turn blue,
 * wobble nervously, shrink slightly and show flickering static
 * sparks (and flash white shortly before the effect ends), defeated
 * processes collapse to a small sensor spark that streams back to
 * the start tile.
 *
 * Level coordinates use a top-left origin (as in the level files);
 * this renderer flips the y axis so that the maze appears upright in
 * libGDX screen coordinates.
 */
public final class LevelRenderer implements Disposable {

    private static final Color WALL = new Color(0.06f, 0.09f, 0.20f, 1f); // #0F1733 (approx #121A33)
    private static final Color WALL_EDGE = new Color(0.17f, 0.73f, 0.95f, 1f); // #2CB9F3
    private static final Color WALL_EDGE_SOFT = new Color(0.09f, 0.54f, 0.78f, 0.22f); // #1889C7 with Alpha
    private static final Color WALL_EDGE_BRIGHT = new Color(0.49f, 0.89f, 1.00f, 0.78f); // #7DE4FF with Alpha
    private static final Color WALL_NODE = new Color(0.40f, 0.85f, 1.00f, 1f); // #65D9FF
    private static final Color WALL_NODE_GLOW = new Color(0.09f, 0.30f, 0.45f, 0.65f); // #164D72 with Alpha
    private static final Color FLOOR = new Color(0.02f, 0.03f, 0.07f, 1f);
    private static final Color FLOOR_TRACE = new Color(0.05f, 0.10f, 0.18f, 1f);
    private static final Color TELEPORT = new Color(0.72f, 0.30f, 1.00f, 1f); // #B74CFF
    private static final Color TELEPORT_GLOW = new Color(0.44f, 0.13f, 0.66f, 0.45f); // #7020A8 with Alpha
    private static final Color TELEPORT_CORE = new Color(0.91f, 0.54f, 1.00f, 1f); // #E88AFF
    private static final Color TELEPORT_HOT = new Color(1.00f, 0.88f, 1.00f, 1f); // #FFE0FF
    private static final Color COLLECTIBLE = new Color(0.45f, 0.85f, 1.00f, 1f);
    private static final Color COLLECTIBLE_GLOW = new Color(0.15f, 0.35f, 0.55f, 1f);
    private static final Color ENERGY = new Color(1.00f, 0.85f, 0.30f, 1f);
    private static final Color ENERGY_GLOW = new Color(0.45f, 0.35f, 0.10f, 1f);
    private static final Color PLAYER = new Color(0.14f, 0.89f, 0.54f, 1f); // #23E28A
    private static final Color PLAYER_GLOW = new Color(0.03f, 0.24f, 0.19f, 0.75f); // #083D31 with Alpha
    private static final Color PLAYER_BODY_BRIGHT = new Color(0.21f, 0.96f, 0.61f, 1f); // #36F49B
    private static final Color PLAYER_CORE = new Color(0.78f, 1.00f, 0.89f, 1f); // #C8FFE4
    private static final Color PLAYER_TRAIL = new Color(0.15f, 0.65f, 0.45f, 1f);
    private static final Color ENEMY_HUNTER = new Color(1.00f, 0.29f, 0.39f, 1f); // #FF4B63
    private static final Color ENEMY_HUNTER_GLOW = new Color(0.60f, 0.11f, 0.21f, 0.55f); // #981D35 with Alpha
    private static final Color ENEMY_PREDICTOR = new Color(0.16f, 0.88f, 0.90f, 1f); // #28E1E5
    private static final Color ENEMY_PREDICTOR_GLOW = new Color(0.03f, 0.49f, 0.52f, 0.55f); // #087D85 with Alpha
    private static final Color ENEMY_INTERCEPTOR = new Color(0.30f, 0.85f, 0.90f, 1f);
    private static final Color ENEMY_WANDERER = new Color(0.98f, 0.65f, 0.25f, 1f);
    private static final Color ENEMY_VULNERABLE = new Color(0.25f, 0.35f, 0.90f, 1f);
    private static final Color ENEMY_FLASH = new Color(0.92f, 0.92f, 0.98f, 1f);
    private static final Color ENEMY_CORE = new Color(0.08f, 0.11f, 0.21f, 1f); // #151B35
    private static final Color SENSOR = new Color(1.00f, 0.95f, 0.83f, 1f); // #FFF2D4

    /** Seconds before the vulnerability ends at which ghosts start flashing. */
    private static final float FLASH_WARNING_SECONDS = 2f;

    private final ShapeRenderer shapes = new ShapeRenderer();

    /** Accumulated time driving all animations, in seconds. */
    private float animationTime;

    /** Last non-null player direction, so the mouth keeps facing somewhere. */
    private Direction playerFacing = Direction.RIGHT;

    /**
     * Draws the given level into the given screen area. Small mazes
     * are scaled to fit and centered; large mazes keep a minimum tile
     * size and scroll along one axis with the player (see
     * {@link MazeViewport}), with edge markers for enemies outside the
     * visible part.
     * Collectibles and energy items are taken from the simulation so
     * that collected items disappear.
     *
     * @param level      level to draw
     * @param simulation running simulation (player, remaining items)
     * @param delta      seconds since the last frame, drives animations
     * @param areaX      left edge of the drawing area in pixels
     * @param areaY      bottom edge of the drawing area in pixels
     * @param areaWidth  available width in pixels
     * @param areaHeight available height in pixels
     */
    public void render(Level level, GameSimulation simulation, float delta,
                       float areaX, float areaY, float areaWidth, float areaHeight) {
        animationTime += delta;
        TileMap map = level.tileMap();
        PlayerActor player = simulation.player();
        // Actors are drawn between their last two fixed-step positions,
        // so movement stays smooth when the display refresh rate does
        // not match the simulation rate.
        float alpha = simulation.interpolationAlpha();
        MazeViewport viewport = MazeViewport.compute(areaX, areaY, areaWidth, areaHeight,
                map.width(), map.height(), MazeViewport.MIN_TILE_DP * UiScale.factor(),
                player.renderX(alpha), player.renderY(alpha));
        float tileSize = viewport.tileSize;
        float offsetX = viewport.offsetX;
        float offsetY = viewport.offsetY;
        boolean scrolls = viewport.scrolls(areaWidth, areaHeight, map.width(), map.height());

        // The projection matrix is only initialized with the screen size
        // at construction time; refresh it every frame so the maze stays
        // intact when the device is rotated while the screen is open.
        shapes.getProjectionMatrix().setToOrtho2D(0, 0,
                Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        shapes.updateMatrices();

        if (scrolls) {
            // Keep the scrolled maze out of the HUD bars. HdpiUtils
            // converts logical to backbuffer pixels (macOS Retina).
            Gdx.gl.glEnable(GL20.GL_SCISSOR_TEST);
            HdpiUtils.glScissor(Math.round(areaX), Math.round(areaY),
                    Math.round(areaWidth), Math.round(areaHeight));
        }
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        drawTiles(map, tileSize, offsetX, offsetY);
        for (GridPosition pos : simulation.remainingCollectibles()) {
            drawCollectible(map, pos, tileSize, offsetX, offsetY);
        }
        for (GridPosition pos : simulation.remainingEnergyItems()) {
            drawEnergyItem(map, pos, tileSize, offsetX, offsetY);
        }
        drawPlayer(map, player, alpha, tileSize, offsetX, offsetY);
        int enemyIndex = 0;
        for (EnemyActor enemy : simulation.enemies()) {
            drawEnemy(map, enemy, enemyIndex++, alpha, tileSize, offsetX, offsetY);
        }
        if (scrolls) {
            for (EnemyActor enemy : simulation.enemies()) {
                drawEdgeMarker(map, enemy, alpha, tileSize, offsetX, offsetY,
                        areaX, areaY, areaWidth, areaHeight);
            }
        }
        shapes.end();
        if (scrolls) {
            Gdx.gl.glDisable(GL20.GL_SCISSOR_TEST);
        }
    }

    /**
     * Marks an enemy outside the visible part of a scrolled maze with
     * a small triangle at the play area edge, pointing towards it, so
     * the player is never surprised by an enemy they could not see.
     */
    private void drawEdgeMarker(TileMap map, EnemyActor enemy, float alpha, float tileSize,
                                float offsetX, float offsetY, float areaX, float areaY,
                                float areaWidth, float areaHeight) {
        EnemyState state = enemy.state();
        if (!state.isDangerous() && state != EnemyState.VULNERABLE) {
            return;
        }
        float centerX = offsetX + (enemy.renderX(alpha) + 0.5f) * tileSize;
        float centerY = offsetY + (map.height() - 1 - enemy.renderY(alpha) + 0.5f) * tileSize;
        float size = tileSize * 0.35f;
        float minX = areaX + size;
        float maxX = areaX + areaWidth - size;
        float minY = areaY + size;
        float maxY = areaY + areaHeight - size;
        boolean left = centerX < areaX;
        boolean right = centerX > areaX + areaWidth;
        boolean below = centerY < areaY;
        boolean above = centerY > areaY + areaHeight;
        if (!left && !right && !below && !above) {
            return;
        }
        float x = Math.max(minX, Math.min(maxX, centerX));
        float y = Math.max(minY, Math.min(maxY, centerY));
        shapes.setColor(state == EnemyState.VULNERABLE ? ENEMY_VULNERABLE : bodyColor(enemy.type()));
        if (left) {
            shapes.triangle(areaX, y, areaX + size, y + size * 0.8f, areaX + size, y - size * 0.8f);
        } else if (right) {
            float edge = areaX + areaWidth;
            shapes.triangle(edge, y, edge - size, y + size * 0.8f, edge - size, y - size * 0.8f);
        } else if (below) {
            shapes.triangle(x, areaY, x - size * 0.8f, areaY + size, x + size * 0.8f, areaY + size);
        } else {
            float edge = areaY + areaHeight;
            shapes.triangle(x, edge, x - size * 0.8f, edge - size, x + size * 0.8f, edge - size);
        }
    }

    /**
     * Draws all maze tiles in circuit-board style. Corridors are
     * almost black with faint data-bus traces running along their
     * centers towards walkable neighbors. Walls are dark panels; the
     * faces adjacent to a corridor receive a glowing conductor edge
     * and every other wall tile carries a small node (via) so larger
     * wall areas read as circuitry. Teleporters are drawn as rotating
     * ports with a pulsing core.
     */
    private void drawTiles(TileMap map, float tileSize, float offsetX, float offsetY) {
        float edge = tileSize * 0.10f;
        float trace = tileSize * 0.07f;
        for (int y = 0; y < map.height(); y++) {
            for (int x = 0; x < map.width(); x++) {
                TileType tile = map.tileAt(x, y);
                float px = offsetX + x * tileSize;
                float py = offsetY + (map.height() - 1 - y) * tileSize;
                if (tile == TileType.WALL) {
                    shapes.setColor(WALL);
                    shapes.rect(px, py, tileSize, tileSize);
                    // Glowing conductor edges on faces adjacent to corridors.
                    if (isOpen(map, x, y - 1)) {
                        drawGlowEdge(px, py + tileSize - edge, tileSize, edge, true);
                    }
                    if (isOpen(map, x, y + 1)) {
                        drawGlowEdge(px, py, tileSize, edge, true);
                    }
                    if (isOpen(map, x - 1, y)) {
                        drawGlowEdge(px, py, edge, tileSize, false);
                    }
                    if (isOpen(map, x + 1, y)) {
                        drawGlowEdge(px + tileSize - edge, py, edge, tileSize, false);
                    }
                    // Small vias on every other wall tile suggest circuitry.
                    if ((x + y) % 2 == 0) {
                        float node = tileSize * 0.12f;
                        float glow = tileSize * 0.18f;
                        shapes.setColor(WALL_NODE_GLOW);
                        shapes.rect(px + (tileSize - glow) / 2f,
                                py + (tileSize - glow) / 2f, glow, glow);
                        shapes.setColor(WALL_NODE);
                        shapes.rect(px + (tileSize - node) / 2f,
                                py + (tileSize - node) / 2f, node, node);
                    }
                } else {
                    shapes.setColor(FLOOR);
                    shapes.rect(px, py, tileSize, tileSize);
                    // Data-bus traces towards walkable neighbors.
                    float cx = px + tileSize / 2f;
                    float cy = py + tileSize / 2f;
                    shapes.setColor(FLOOR_TRACE);
                    if (isOpen(map, x, y - 1)) {
                        shapes.rect(cx - trace / 2f, cy, trace, tileSize / 2f);
                    }
                    if (isOpen(map, x, y + 1)) {
                        shapes.rect(cx - trace / 2f, py, trace, tileSize / 2f);
                    }
                    if (isOpen(map, x - 1, y)) {
                        shapes.rect(px, cy - trace / 2f, tileSize / 2f, trace);
                    }
                    if (isOpen(map, x + 1, y)) {
                        shapes.rect(cx, cy - trace / 2f, tileSize / 2f, trace);
                    }
                    if (tile == TileType.TELEPORT) {
                        // Rotating port ring with a pulsing core.
                        float spin = animationTime * 60f;
                        float outerSize = tileSize * 0.44f;
                        float innerSize = tileSize * 0.35f;
                        float coreSize = tileSize * 0.20f;
                        float hotSize = tileSize * 0.08f;
                        
                        shapes.setColor(TELEPORT_GLOW);
                        drawDiamond(cx, cy, outerSize / 2f, spin, TELEPORT_GLOW);
                        
                        shapes.setColor(TELEPORT);
                        drawDiamond(cx, cy, innerSize / 2f, spin, TELEPORT);
                        
                        shapes.setColor(TELEPORT_CORE);
                        drawDiamond(cx, cy, coreSize / 2f, -spin * 0.5f, TELEPORT_CORE);
                        
                        shapes.setColor(TELEPORT_HOT);
                        drawDiamond(cx, cy, hotSize / 2f, spin * 1.5f, TELEPORT_HOT);
                    }
                }
            }
        }
    }

    private void drawGlowEdge(float x, float y, float w, float h, boolean horizontal) {
        float thick = horizontal ? h : w;
        // Outer glow
        shapes.setColor(WALL_EDGE_SOFT);
        shapes.rect(x, y, w, h);
        // Middle trace
        shapes.setColor(WALL_EDGE);
        if (horizontal) {
            shapes.rect(x, y + thick * 0.3f, w, thick * 0.4f);
        } else {
            shapes.rect(x + thick * 0.3f, y, thick * 0.4f, h);
        }
        // Inner bright line
        shapes.setColor(WALL_EDGE_BRIGHT);
        if (horizontal) {
            shapes.rect(x, y + thick * 0.45f, w, thick * 0.1f);
        } else {
            shapes.rect(x + thick * 0.45f, y, thick * 0.1f, h);
        }
    }

    /** True if the tile exists and is not a wall. */
    private static boolean isOpen(TileMap map, int x, int y) {
        return x >= 0 && y >= 0 && x < map.width() && y < map.height()
                && map.tileAt(x, y) != TileType.WALL;
    }

    /** A small pulsing data bit: a soft glow disc with a bright diamond. */
    private void drawCollectible(TileMap map, GridPosition pos, float tileSize,
                                 float offsetX, float offsetY) {
        float cx = offsetX + (pos.x() + 0.5f) * tileSize;
        float cy = offsetY + (map.height() - 1 - pos.y() + 0.5f) * tileSize;
        // Each bit pulses with its own phase derived from its position.
        float phase = (pos.x() * 7 + pos.y() * 13) * 0.37f;
        float pulse = (float) Math.sin(animationTime * 3f + phase);
        shapes.setColor(COLLECTIBLE_GLOW);
        shapes.circle(cx, cy, tileSize * (0.17f + 0.02f * pulse));
        drawDiamond(cx, cy, tileSize * (0.10f + 0.015f * pulse), 0f, COLLECTIBLE);
    }

    /** An energy core: a wide glow, a rotating diamond and a hot center. */
    private void drawEnergyItem(TileMap map, GridPosition pos, float tileSize,
                                float offsetX, float offsetY) {
        float cx = offsetX + (pos.x() + 0.5f) * tileSize;
        float cy = offsetY + (map.height() - 1 - pos.y() + 0.5f) * tileSize;
        float pulse = (float) Math.sin(animationTime * 4f);
        shapes.setColor(ENERGY_GLOW);
        shapes.circle(cx, cy, tileSize * (0.34f + 0.04f * pulse));
        drawDiamond(cx, cy, tileSize * (0.24f + 0.02f * pulse),
                animationTime * 45f, ENERGY);
        shapes.setColor(SENSOR);
        shapes.circle(cx, cy, tileSize * 0.06f);
    }

    /**
     * Draws the player as a bright light pulse (data packet): a soft
     * outer glow, a colored body and a white-hot core. While moving
     * the pulse leaves a short trail of fading light dots behind it
     * and a spark leads at its front edge; while standing the pulse
     * breathes with a slow, calm rhythm.
     */
    private void drawPlayer(TileMap map, PlayerActor player, float alpha, float tileSize,
                            float offsetX, float offsetY) {
        float centerX = offsetX + (player.renderX(alpha) + 0.5f) * tileSize;
        float centerY = offsetY + (map.height() - 1 - player.renderY(alpha) + 0.5f) * tileSize;
        Direction direction = player.currentDirection();
        if (direction != null) {
            playerFacing = direction;
        }
        boolean moving = direction != null;
        float pulse = (float) Math.sin(animationTime * (moving ? 10f : 4f));
        float baseRadius = tileSize * 0.23f;
        
        // Fading trail
        if (moving) {
            float facingDegrees = degreesOf(playerFacing);
            double facing = Math.toRadians(facingDegrees);
            float dirX = (float) Math.cos(facing);
            float dirY = (float) Math.sin(facing);
            shapes.setColor(PLAYER_TRAIL);
            for (int i = 1; i <= 3; i++) {
                float distance = tileSize * 0.26f * i;
                shapes.circle(centerX - dirX * distance,
                        centerY - dirY * distance,
                        baseRadius * (0.50f - 0.12f * i));
            }
        }
        
        // 1. Soft Glow (PLAYER_GLOW)
        shapes.setColor(PLAYER_GLOW);
        shapes.circle(centerX, centerY, baseRadius * 1.5f + 0.02f * pulse * tileSize);
        
        // 2. Main Body (PLAYER)
        shapes.setColor(PLAYER);
        shapes.circle(centerX, centerY, baseRadius + 0.01f * pulse * tileSize);
        
        // 3. Bright Body Layer (PLAYER_BODY_BRIGHT)
        shapes.setColor(PLAYER_BODY_BRIGHT);
        shapes.circle(centerX, centerY, baseRadius * 0.7f);
        
        // 4. White-hot core (PLAYER_CORE)
        shapes.setColor(PLAYER_CORE);
        shapes.circle(centerX, centerY, baseRadius * 0.4f);
        
        // 5. Leading spark (Pointing right in icon, here in movement direction)
        float facingDegrees = degreesOf(playerFacing);
        double facing = Math.toRadians(facingDegrees);
        float dirX = (float) Math.cos(facing);
        float dirY = (float) Math.sin(facing);
        
        float tipX = centerX + dirX * baseRadius * 1.6f;
        float tipY = centerY + dirY * baseRadius * 1.6f;
        float baseX = centerX + dirX * baseRadius * 0.9f;
        float baseY = centerY + dirY * baseRadius * 0.9f;
        float sideX = -dirY * baseRadius * 0.4f;
        float sideY = dirX * baseRadius * 0.4f;
        shapes.setColor(PLAYER_CORE);
        shapes.triangle(tipX, tipY,
                baseX + sideX, baseY + sideY,
                baseX - sideX, baseY - sideY);
    }

    /** Screen angle of a grid direction in degrees (y axis flipped). */
    private static float degreesOf(Direction direction) {
        switch (direction) {
            case UP:
                return 90f;
            case DOWN:
                return 270f;
            case LEFT:
                return 180f;
            default:
                return 0f;
        }
    }

    private void drawEnemy(TileMap map, EnemyActor enemy, int index, float alpha,
                           float tileSize, float offsetX, float offsetY) {
        float phase = index * 1.7f;
        float centerX = offsetX + (enemy.renderX(alpha) + 0.5f) * tileSize;
        float centerY = offsetY + (map.height() - 1 - enemy.renderY(alpha) + 0.5f) * tileSize;
        EnemyState state = enemy.state();
        if (state == EnemyState.VULNERABLE) {
            boolean flashing = enemy.vulnerableSecondsLeft() < FLASH_WARNING_SECONDS
                    && ((int) (animationTime * 8f)) % 2 == 0;
            Color body = flashing ? ENEMY_FLASH : ENEMY_VULNERABLE;
            drawProcessBody(centerX, centerY, tileSize, phase, body, enemy.type(), 2.2f);
            drawStaticNoise(centerX, centerY, tileSize, phase,
                    flashing ? ENEMY_VULNERABLE : PLAYER_CORE);
        } else if (state.isDangerous()) {
            drawProcessBody(centerX, centerY, tileSize, phase,
                    bodyColor(enemy.type()), enemy.type(), 1f);
            drawSensor(centerX, centerY, tileSize, enemy.currentDirection());
        } else {
            drawSensor(centerX, centerY, tileSize, enemy.currentDirection());
        }
    }

    private static Color bodyColor(EnemyType type) {
        switch (type) {
            case HUNTER:
                return ENEMY_HUNTER;
            case PREDICTOR:
                return ENEMY_PREDICTOR;
            case INTERCEPTOR:
                return ENEMY_INTERCEPTOR;
            default:
                return ENEMY_WANDERER;
        }
    }

    /**
     * Draws a corrupted process node: a smooth, slowly rotating
     * hexagon over a soft round glow, with a dark circular core (the
     * corrupted payload). Instead of pixel-like jitter the whole node
     * wobbles around its rotation and "breathes" slightly, which reads
     * as unstable but stays crisp at any resolution. The
     * {@code jitterScale} lets vulnerable processes wobble harder.
     */
    private void drawProcessBody(float centerX, float centerY, float tileSize,
                                 float phase, Color color, EnemyType type, float jitterScale) {
        float wobble = (float) Math.sin(animationTime * 7f + phase) * 8f * jitterScale;
        float rotation = animationTime * 30f + phase * 40f + wobble;
        float breath = (float) Math.sin(animationTime * (4f + jitterScale) + phase);
        float radius = tileSize * (0.32f + 0.012f * breath * jitterScale);
        
        // Soft Glow
        shapes.setColor(glowColor(type));
        shapes.circle(centerX, centerY, radius * 1.35f);
        
        // Hexagon Body
        drawHexagon(centerX, centerY, radius, rotation, color);
    }

    private static Color glowColor(EnemyType type) {
        switch (type) {
            case HUNTER:
                return ENEMY_HUNTER_GLOW;
            case PREDICTOR:
                return ENEMY_PREDICTOR_GLOW;
            default:
                return ENEMY_HUNTER_GLOW; // Fallback
        }
    }

    /** A filled regular hexagon built from six smooth triangles. */
    private void drawHexagon(float centerX, float centerY, float radius,
                             float rotationDegrees, Color color) {
        shapes.setColor(color);
        double base = Math.toRadians(rotationDegrees);
        float prevX = centerX + (float) Math.cos(base) * radius;
        float prevY = centerY + (float) Math.sin(base) * radius;
        for (int i = 1; i <= 6; i++) {
            double angle = base + i * Math.PI / 3.0;
            float x = centerX + (float) Math.cos(angle) * radius;
            float y = centerY + (float) Math.sin(angle) * radius;
            shapes.triangle(centerX, centerY, prevX, prevY, x, y);
            prevX = x;
            prevY = y;
        }
    }

    /**
     * Bright sensor bar with a dark scanning slit that shifts into the
     * current movement direction; also drawn alone for defeated
     * processes streaming back to their start tile.
     */
    private void drawSensor(float centerX, float centerY, float tileSize,
                            Direction direction) {
        float barWidth = tileSize * 0.38f;
        float barHeight = tileSize * 0.08f;
        // Icon has eyes/sensor slightly above center
        float barY = centerY + tileSize * 0.05f;
        
        shapes.setColor(SENSOR);
        shapes.rect(centerX - barWidth / 2f, barY - barHeight / 2f,
                barWidth, barHeight);
        
        float lookX = direction == null ? 0f : direction.dx() * barWidth * 0.25f;
        float slit = tileSize * 0.12f;
        shapes.setColor(ENEMY_CORE);
        shapes.rect(centerX + lookX - slit / 2f, barY - barHeight / 2f,
                slit, barHeight);
    }

    /** Flickering static sparks for the vulnerable, unstable process. */
    private void drawStaticNoise(float centerX, float centerY, float tileSize,
                                 float phase, Color color) {
        shapes.setColor(color);
        for (int i = 0; i < 4; i++) {
            // Pseudo-random flicker positions derived from time and phase.
            float t = animationTime * 7f + phase + i * 1.9f;
            float dx = (float) Math.sin(t * 1.7f) * tileSize * 0.20f;
            float dy = (float) Math.cos(t * 2.3f) * tileSize * 0.16f;
            // Round sparks with a gently pulsing size stay smooth.
            float spark = tileSize * (0.035f + 0.015f * (float) Math.sin(t * 3.1f));
            shapes.circle(centerX + dx, centerY + dy, spark);
        }
    }

    /** A filled square rotated by the given angle around its center. */
    private void drawDiamond(float centerX, float centerY, float half,
                             float rotationDegrees, Color color) {
        shapes.setColor(color);
        shapes.rect(centerX - half, centerY - half, half, half,
                half * 2f, half * 2f, 1f, 1f, rotationDegrees + 45f);
    }

    @Override
    public void dispose() {
        shapes.dispose();
    }
}
