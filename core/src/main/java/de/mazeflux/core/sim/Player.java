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
 * <li>Corners turn by themselves: in a tile where the way ahead is
 * closed and exactly one side is open, the figure takes that side
 * without a swipe and without stopping.</li>
 * <li>A wish is kept for {@link #WISH_SECONDS}, so a swipe made well
 * before a junction still turns there. It is meant for the next real
 * junction (three or more exits) only: once the figure passes the
 * center of a junction where the wish could not be taken, the wish is
 * dropped, so a stale swipe never turns two junctions later. Plain
 * corridor tiles keep the wish; a corner drops a wish for its closed
 * side, which would otherwise turn the figure back right after the
 * corner.</li>
 * <li>A turn is taken anywhere within the tile of the junction, before
 * or after its center. The figure then cuts the corner: it moves in the
 * new direction and slides back onto the corridor's center line at the
 * same time, which makes turning feel quick rather than sticky.</li>
 * <li>A late swipe up to {@link #LATE_TURN_TILES} past a junction's
 * center still turns there: the figure snaps back onto the junction's
 * line at twice its speed while it already runs in the new direction.</li>
 * <li>Reversing is always immediate.</li>
 * </ul>
 */
public final class Player {

    /** A direction wish that could not be applied expires after this time. */
    public static final float WISH_SECONDS = 0.6f;
    /** How far past a junction's center a late swipe still turns there, in tiles. */
    public static final float LATE_TURN_TILES = 0.7f;

    private float x;
    private float y;
    private float previousX;
    private float previousY;
    /** Direction of travel; kept when stopped at a wall, so the figure keeps facing it. */
    private Direction direction;
    private boolean moving;
    private Direction wish;
    private float wishAge;
    /** Center line across the direction of travel the figure slides onto after a turn, NaN if none. */
    private float lane = Float.NaN;
    /** Whether the slide onto {@link #lane} belongs to a late turn and runs at double speed. */
    private boolean lateTurn;
    /** The last tile center passed in the current direction, null if none. */
    private GridPosition lastCenter;
    /** Distance travelled since {@link #lastCenter}, in tiles. */
    private float sinceCenter;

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
        copy.lane = lane;
        copy.lateTurn = lateTurn;
        copy.lastCenter = lastCenter;
        copy.sinceCenter = sinceCenter;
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
        clearTurnState();
    }

    private void clearTurnState() {
        lane = Float.NaN;
        lateTurn = false;
        lastCenter = null;
        sinceCenter = 0f;
    }

    /** Keeps the figure where it is for rendering, in steps in which it does not move. */
    void hold() {
        previousX = x;
        previousY = y;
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
        turnCorner(map);
        moving = false;
        if (direction == null) {
            return;
        }
        float distance = speed * dt;
        boolean horizontal = direction.isHorizontal();
        float cross = horizontal ? y : x;
        float crossTarget = Float.isNaN(lane) ? Math.round(cross) : lane;
        // Slide back onto the center line of the corridor (cornering).
        cross = approach(cross, crossTarget, lateTurn ? 2f * distance : distance);
        if (cross == crossTarget) {
            lane = Float.NaN;
            lateTurn = false;
        }
        if (horizontal) {
            y = cross;
        } else {
            x = cross;
        }
        int tileX = horizontal ? Math.round(x) : Math.round(crossTarget);
        int tileY = horizontal ? Math.round(crossTarget) : Math.round(y);
        float along = horizontal ? x : y;
        int center = horizontal ? tileX : tileY;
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
        if (horizontal) {
            x = next;
        } else {
            y = next;
        }
        trackCenters(map, along, next, sign, tileX, tileY);
        teleportIfArrived(map, teleports, sign, center);
    }

    /** Remembers the tile centers passed, for late turns, and drops wishes meant for them. */
    private void trackCenters(TileMap map, float before, float after, int sign, int tileX,
                              int tileY) {
        if (lastCenter != null) {
            sinceCenter += Math.abs(after - before);
        }
        int crossed = sign > 0 ? (int) Math.floor(after) : (int) Math.ceil(after);
        if (sign * (crossed - before) <= 0f || sign * (after - crossed) < 0f) {
            return;
        }
        boolean horizontal = direction.isHorizontal();
        GridPosition centerTile = horizontal ? new GridPosition(crossed, tileY)
                : new GridPosition(tileX, crossed);
        lastCenter = centerTile;
        sinceCenter = Math.abs(after - crossed);
        if (wish != null && !isOpen(map, centerTile, wish) && exits(map, centerTile) >= 3) {
            // The wish was meant for this junction and could not be taken here.
            wish = null;
        }
    }

    private static int exits(TileMap map, GridPosition tile) {
        int count = 0;
        for (Direction towards : Direction.values()) {
            if (isOpen(map, tile, towards)) {
                count++;
            }
        }
        return count;
    }

    /** @return the tile the figure is in, measured on the line it slides onto after a turn */
    private GridPosition currentTile() {
        boolean horizontal = direction.isHorizontal();
        float along = horizontal ? x : y;
        int crossTile = Math.round(Float.isNaN(lane) ? (horizontal ? y : x) : lane);
        int alongTile = Math.round(along);
        return horizontal ? new GridPosition(alongTile, crossTile)
                : new GridPosition(crossTile, alongTile);
    }

    /**
     * Takes a corner by itself: in a tile whose way ahead is closed and
     * which has exactly one side exit, the figure turns into it like a
     * swipe would (cutting the corner), without stopping. A pending wish
     * survives the corner unless it points at the corner's closed side.
     */
    private void turnCorner(TileMap map) {
        if (direction == null) {
            return;
        }
        GridPosition here = currentTile();
        if (isOpen(map, here, direction)) {
            return;
        }
        Direction exit = null;
        for (Direction side : Direction.values()) {
            if (side.isHorizontal() == direction.isHorizontal() || !isOpen(map, here, side)) {
                continue;
            }
            if (exit != null) {
                return;  // A T-junction facing a wall: the player decides.
            }
            exit = side;
        }
        if (exit == null) {
            return;
        }
        Direction pending = wish;
        wish = exit;
        turn(here, false);
        if (pending != null && pending != exit && pending != exit.opposite()) {
            wish = pending;
        }
    }

    private static boolean isOpen(TileMap map, GridPosition tile, Direction towards) {
        return map.isWalkable(tile.x() + towards.dx(), tile.y() + towards.dy());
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
            lastCenter = null;
            return;
        }
        if (direction == null) {
            GridPosition tile = tile();
            if (isOpen(map, tile, wish)) {
                turn(tile, false);
            }
            return;
        }
        float along = direction.isHorizontal() ? x : y;
        GridPosition here = currentTile();
        float hereOffset = Math.abs(along - Math.round(along));
        boolean hereOpen = isOpen(map, here, wish);
        boolean lateOpen = lastCenter != null && sinceCenter <= LATE_TURN_TILES
                && !lastCenter.equals(here) && isOpen(map, lastCenter, wish);
        if (hereOpen && (!lateOpen || hereOffset <= sinceCenter)) {
            turn(here, false);
        } else if (lateOpen) {
            turn(lastCenter, true);
        }
    }

    /** Turns into the wished direction at the given tile, sliding onto its center line. */
    private void turn(GridPosition at, boolean late) {
        boolean wasHorizontal = direction == null || direction.isHorizontal();
        direction = wish;
        wish = null;
        lane = direction.isHorizontal() ? at.y() : at.x();
        lateTurn = late && wasHorizontal != direction.isHorizontal();
        lastCenter = null;
        sinceCenter = 0f;
    }

    private void teleportIfArrived(TileMap map, Map<GridPosition, GridPosition> teleports,
                                   int sign, int center) {
        GridPosition tile = tile();
        // Only a figure heading off the border goes through; one that just
        // arrived walks away from it, and turning back takes it through again.
        if (map.tileAt(tile.x(), tile.y()) != TileType.TELEPORT
                || map.isWalkable(tile.x() + direction.dx(), tile.y() + direction.dy())) {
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
        clearTurnState();
    }

    private static float approach(float value, float target, float maxStep) {
        if (value < target) {
            return Math.min(target, value + maxStep);
        }
        return Math.max(target, value - maxStep);
    }
}
