package de.mazeflux.core.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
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

    private static final Color WALL = new Color(0.07f, 0.10f, 0.20f, 1f);
    private static final Color WALL_EDGE = new Color(0.16f, 0.55f, 0.85f, 1f);
    private static final Color WALL_NODE = new Color(0.10f, 0.30f, 0.50f, 1f);
    private static final Color FLOOR = new Color(0.02f, 0.03f, 0.07f, 1f);
    private static final Color FLOOR_TRACE = new Color(0.05f, 0.10f, 0.18f, 1f);
    private static final Color TELEPORT = new Color(0.55f, 0.25f, 0.85f, 1f);
    private static final Color TELEPORT_CORE = new Color(0.80f, 0.55f, 1.00f, 1f);
    private static final Color COLLECTIBLE = new Color(0.45f, 0.85f, 1.00f, 1f);
    private static final Color COLLECTIBLE_GLOW = new Color(0.15f, 0.35f, 0.55f, 1f);
    private static final Color ENERGY = new Color(1.00f, 0.85f, 0.30f, 1f);
    private static final Color ENERGY_GLOW = new Color(0.45f, 0.35f, 0.10f, 1f);
    private static final Color PLAYER = new Color(0.25f, 1.00f, 0.70f, 1f);
    private static final Color PLAYER_GLOW = new Color(0.08f, 0.40f, 0.28f, 1f);
    private static final Color PLAYER_CORE = new Color(0.85f, 1.00f, 0.95f, 1f);
    private static final Color PLAYER_TRAIL = new Color(0.15f, 0.65f, 0.45f, 1f);
    private static final Color ENEMY_HUNTER = new Color(0.95f, 0.30f, 0.30f, 1f);
    private static final Color ENEMY_PREDICTOR = new Color(0.98f, 0.55f, 0.80f, 1f);
    private static final Color ENEMY_INTERCEPTOR = new Color(0.30f, 0.85f, 0.90f, 1f);
    private static final Color ENEMY_WANDERER = new Color(0.98f, 0.65f, 0.25f, 1f);
    private static final Color ENEMY_VULNERABLE = new Color(0.25f, 0.35f, 0.90f, 1f);
    private static final Color ENEMY_FLASH = new Color(0.92f, 0.92f, 0.98f, 1f);
    private static final Color ENEMY_CORE = new Color(0.10f, 0.06f, 0.10f, 1f);
    private static final Color ENEMY_GLOW = new Color(0.16f, 0.08f, 0.12f, 1f);
    private static final Color SENSOR = new Color(0.98f, 0.98f, 1.00f, 1f);
    private static final Color VULNERABLE_CORE = new Color(0.60f, 0.70f, 1.00f, 1f);

    /** Seconds before the vulnerability ends at which ghosts start flashing. */
    private static final float FLASH_WARNING_SECONDS = 2f;

    private final ShapeRenderer shapes = new ShapeRenderer();

    /** Accumulated time driving all animations, in seconds. */
    private float animationTime;

    /** Last non-null player direction, so the mouth keeps facing somewhere. */
    private Direction playerFacing = Direction.RIGHT;

    /**
     * Draws the given level scaled and centered into the given screen area.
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
        float tileSize = Math.min(areaWidth / map.width(), areaHeight / map.height());
        float offsetX = areaX + (areaWidth - tileSize * map.width()) / 2f;
        float offsetY = areaY + (areaHeight - tileSize * map.height()) / 2f;

        // The projection matrix is only initialized with the screen size
        // at construction time; refresh it every frame so the maze stays
        // intact when the device is rotated while the screen is open.
        shapes.getProjectionMatrix().setToOrtho2D(0, 0,
                Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        shapes.updateMatrices();

        shapes.begin(ShapeRenderer.ShapeType.Filled);
        drawTiles(map, tileSize, offsetX, offsetY);
        for (GridPosition pos : simulation.remainingCollectibles()) {
            drawCollectible(map, pos, tileSize, offsetX, offsetY);
        }
        for (GridPosition pos : simulation.remainingEnergyItems()) {
            drawEnergyItem(map, pos, tileSize, offsetX, offsetY);
        }
        drawPlayer(map, player, tileSize, offsetX, offsetY);
        int enemyIndex = 0;
        for (EnemyActor enemy : simulation.enemies()) {
            drawEnemy(map, enemy, enemyIndex++, tileSize, offsetX, offsetY);
        }
        shapes.end();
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
                    shapes.setColor(WALL_EDGE);
                    if (isOpen(map, x, y - 1)) {
                        shapes.rect(px, py + tileSize - edge, tileSize, edge);
                    }
                    if (isOpen(map, x, y + 1)) {
                        shapes.rect(px, py, tileSize, edge);
                    }
                    if (isOpen(map, x - 1, y)) {
                        shapes.rect(px, py, edge, tileSize);
                    }
                    if (isOpen(map, x + 1, y)) {
                        shapes.rect(px + tileSize - edge, py, edge, tileSize);
                    }
                    // Small vias on every other wall tile suggest circuitry.
                    if ((x + y) % 2 == 0) {
                        float node = tileSize * 0.14f;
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
                        float outer = tileSize * 0.36f;
                        float inner = tileSize * 0.22f;
                        drawDiamond(cx, cy, outer, spin, TELEPORT);
                        drawDiamond(cx, cy, inner, spin, FLOOR);
                        float core = tileSize * (0.10f
                                + 0.03f * (float) Math.sin(animationTime * 6f));
                        drawDiamond(cx, cy, core, -spin, TELEPORT_CORE);
                    }
                }
            }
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
    private void drawPlayer(TileMap map, PlayerActor player, float tileSize,
                            float offsetX, float offsetY) {
        float centerX = offsetX + (player.x() + 0.5f) * tileSize;
        float centerY = offsetY + (map.height() - 1 - player.y() + 0.5f) * tileSize;
        Direction direction = player.currentDirection();
        if (direction != null) {
            playerFacing = direction;
        }
        boolean moving = direction != null;
        // Gentle breathing pulse, slightly stronger while standing still.
        float pulse = (float) Math.sin(animationTime * (moving ? 10f : 4f));
        float radius = tileSize * (0.30f + (moving ? 0.010f : 0.018f) * pulse);
        // The renderer flips the y axis, so grid "down" points down on screen.
        float facingDegrees = degreesOf(playerFacing);
        double facing = Math.toRadians(facingDegrees);
        float dirX = (float) Math.cos(facing);
        float dirY = (float) Math.sin(facing);
        // Fading trail of light dots behind the pulse while moving.
        if (moving) {
            shapes.setColor(PLAYER_TRAIL);
            for (int i = 1; i <= 3; i++) {
                float distance = tileSize * 0.26f * i;
                shapes.circle(centerX - dirX * distance,
                        centerY - dirY * distance,
                        radius * (0.50f - 0.12f * i));
            }
        }
        // Soft glow, body and white-hot core.
        shapes.setColor(PLAYER_GLOW);
        shapes.circle(centerX, centerY, radius * 1.45f);
        shapes.setColor(PLAYER);
        shapes.circle(centerX, centerY, radius);
        shapes.setColor(PLAYER_CORE);
        shapes.circle(centerX, centerY, radius * (0.45f + 0.04f * pulse));
        // Leading spark: a small triangle at the front edge.
        float tipX = centerX + dirX * radius * 1.55f;
        float tipY = centerY + dirY * radius * 1.55f;
        float baseX = centerX + dirX * radius * 0.85f;
        float baseY = centerY + dirY * radius * 0.85f;
        float sideX = -dirY * radius * 0.40f;
        float sideY = dirX * radius * 0.40f;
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

    private void drawEnemy(TileMap map, EnemyActor enemy, int index, float tileSize,
                           float offsetX, float offsetY) {
        // Each process gets its own animation phase so they do not glitch in lockstep.
        float phase = index * 1.7f;
        float centerX = offsetX + (enemy.x() + 0.5f) * tileSize;
        float centerY = offsetY + (map.height() - 1 - enemy.y() + 0.5f) * tileSize;
        EnemyState state = enemy.state();
        if (state == EnemyState.VULNERABLE) {
            boolean flashing = enemy.vulnerableSecondsLeft() < FLASH_WARNING_SECONDS
                    && ((int) (animationTime * 8f)) % 2 == 0;
            Color body = flashing ? ENEMY_FLASH : ENEMY_VULNERABLE;
            // Nervous, faster wobble while vulnerable, plus static sparks.
            drawProcessBody(centerX, centerY, tileSize, phase, body, 2.2f);
            drawStaticNoise(centerX, centerY, tileSize, phase,
                    flashing ? ENEMY_VULNERABLE : VULNERABLE_CORE);
        } else if (state.isDangerous()) {
            drawProcessBody(centerX, centerY, tileSize, phase,
                    bodyColor(enemy.type()), 1f);
            drawSensor(centerX, centerY, tileSize, enemy.currentDirection());
        } else {
            // Defeated: only the sensor spark streams back to the start tile.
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
                                 float phase, Color color, float jitterScale) {
        // Slow base spin plus an unstable wobble on top.
        float wobble = (float) Math.sin(animationTime * 7f + phase)
                * 8f * jitterScale;
        float rotation = animationTime * 30f + phase * 40f + wobble;
        // Subtle breathing so the node feels alive.
        float breath = (float) Math.sin(animationTime * (4f + jitterScale) + phase);
        float radius = tileSize * (0.34f + 0.012f * breath * jitterScale);
        // Soft round glow behind the body.
        shapes.setColor(ENEMY_GLOW);
        shapes.circle(centerX, centerY, radius * 1.18f);
        // Smooth hexagonal shell.
        drawHexagon(centerX, centerY, radius, rotation, color);
        // Dark circular core: the corrupted payload.
        shapes.setColor(ENEMY_CORE);
        shapes.circle(centerX, centerY, tileSize * 0.12f);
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
        float barWidth = tileSize * 0.36f;
        float barHeight = tileSize * 0.10f;
        float barY = centerY + tileSize * 0.12f;
        shapes.setColor(SENSOR);
        shapes.rect(centerX - barWidth / 2f, barY - barHeight / 2f,
                barWidth, barHeight);
        // The renderer flips the y axis, so a grid "down" points down on screen.
        float lookX = direction == null ? 0f : direction.dx() * barWidth * 0.22f;
        float lookY = direction == null ? 0f : -direction.dy() * barHeight * 0.35f;
        float slit = tileSize * 0.08f;
        shapes.setColor(ENEMY_CORE);
        shapes.rect(centerX + lookX - slit / 2f, barY + lookY - barHeight / 2f,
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
