package de.mazeflux.core.sim;

import java.util.Map;

import de.mazeflux.core.level.GridPosition;
import de.mazeflux.core.level.TileMap;
import de.mazeflux.core.level.TileType;

/**
 * The player's figure. Positions are in tile units, the center of
 * tile (x,y) is at (x,y).
 *
 * The controls are built to forgive imprecise touches:
 * <ul>
 * <li>A wish is kept for {@link #WISH_SECONDS}, so a swipe made well
 * before a junction still turns there.</li>
 * <li>A turn is taken anywhere within the tile of the junction, before
 * or after its center. The figure then cuts the corner: it moves in the
 * new direction and slides back onto the corridor's center line at the
 * same time, which makes turning feel quick rather than sticky.</li>
 * <li>Reversing is always immediate.</li>
 * </ul>
 */
public final class Player {

    /** A direction wish that could not be applied expires after this time. */
    public static final float WISH_SECONDS = 0.5f;

    private float x;
    private float y;
    private float previousX;
    private float previousY;
    /** Direction of travel; kept when stopped at a wall, so the figure keeps facing it. */
    private Direction direction;
    private boolean moving;
    private Direction wish;
    private float wishAge;
    /** The teleport tile the player arrived on, so it does not jump straight back. */
    private GridPosition arrivedOn;

    Player(GridPosition start) {
        reset(start);
    }

    private Player() {
    }

    Player copy() {
        Player copy = new Player();
        copy.x = x;
        copy.y = y;
        copy.previousX = previousX;
        copy.previousY = previousY;
        copy.direction = direction;
        copy.moving = moving;
        copy.wish = wish;
        copy.wishAge = wishAge;
        copy.arrivedOn = arrivedOn;
        return copy;
    }

    void reset(GridPosition start) {
        x = start.x();
        y = start.y();
        previousX = x;
        previousY = y;
        direction = null;
        moving = false;
        wish = null;
        wishAge = 0f;
        arrivedOn = null;
    }

    public float x() {
        return x;
    }

    public float y() {
        return y;
    }

    /** @return x interpolated between the last two simulation steps */
    public float renderX(float alpha) {
        return previousX + (x - previousX) * alpha;
    }

    /** @return y interpolated between the last two simulation steps */
    public float renderY(float alpha) {
        return previousY + (y - previousY) * alpha;
    }

    /** @return the direction the figure faces, null before the first move */
    public Direction direction() {
        return direction;
    }

    /** @return whether the figure moved in the last step */
    public boolean isMoving() {
        return moving;
    }

    /** @return the pending direction wish, or null */
    public Direction wish() {
        return wish;
    }

    /** @return the tile the figure is in */
    public GridPosition tile() {
        return new GridPosition(Math.round(x), Math.round(y));
    }

    void request(Direction requested) {
        wish = requested;
        wishAge = 0f;
    }

    /**
     * Applies a pending wish without moving, during the countdown, so the
     * first move starts the moment play begins.
     */
    void applyWishOnly(TileMap map) {
        applyWish(map);
    }

    void step(TileMap map, Map<GridPosition, GridPosition> teleports, float speed, float dt) {
        previousX = x;
        previousY = y;
        if (wish != null) {
            wishAge += dt;
        }
        applyWish(map);
        if (wish != null && wishAge > WISH_SECONDS) {
            wish = null;
        }
        moving = false;
        if (direction == null) {
            return;
        }
        float distance = speed * dt;
        int tileX = Math.round(x);
        int tileY = Math.round(y);
        // Slide back onto the center line of the corridor (cornering).
        if (direction.isHorizontal()) {
            y = approach(y, tileY, distance);
        } else {
            x = approach(x, tileX, distance);
        }
        float along = direction.isHorizontal() ? x : y;
        int center = direction.isHorizontal() ? tileX : tileY;
        int sign = direction.dx() + direction.dy();
        boolean centerAhead = sign * (center - along) >= 0f;
        boolean blockedAhead = !map.isWalkable(tileX + direction.dx(), tileY + direction.dy());
        float next = along + sign * distance;
        if (blockedAhead && centerAhead) {
            next = sign > 0 ? Math.min(next, center) : Math.max(next, center);
        } else if (blockedAhead) {
            // Overshot into a dead end (only after a turn); stay on the center.
            next = center;
        }
        if (Math.abs(next - along) > 1e-5f) {
            moving = true;
        }
        if (direction.isHorizontal()) {
            x = next;
        } else {
            y = next;
        }
        teleportIfArrived(map, teleports, sign, center);
    }

    private void applyWish(TileMap map) {
        if (wish == null) {
            return;
        }
        if (direction != null && wish == direction) {
            wish = null;
            return;
        }
        if (direction != null && wish == direction.opposite()) {
            direction = wish;
            wish = null;
            return;
        }
        int tileX = Math.round(x);
        int tileY = Math.round(y);
        if (map.isWalkable(tileX + wish.dx(), tileY + wish.dy())) {
            direction = wish;
            wish = null;
        }
    }

    private void teleportIfArrived(TileMap map, Map<GridPosition, GridPosition> teleports,
                                   int sign, int center) {
        GridPosition tile = tile();
        if (arrivedOn != null && !arrivedOn.equals(tile)) {
            arrivedOn = null;
        }
        if (map.tileAt(tile.x(), tile.y()) != TileType.TELEPORT || tile.equals(arrivedOn)) {
            return;
        }
        float along = direction.isHorizontal() ? x : y;
        if (sign * (along - center) < 0f) {
            return;
        }
        GridPosition target = teleports.get(tile);
        if (target == null) {
            return;
        }
        x = target.x();
        y = target.y();
        previousX = x;
        previousY = y;
        arrivedOn = target;
    }

    private static float approach(float value, float target, float maxStep) {
        if (value < target) {
            return Math.min(target, value + maxStep);
        }
        return Math.max(target, value - maxStep);
    }
}
