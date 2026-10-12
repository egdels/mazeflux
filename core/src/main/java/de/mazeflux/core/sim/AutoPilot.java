package de.mazeflux.core.sim;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;

import de.mazeflux.core.level.GridPosition;
import de.mazeflux.core.level.Level;
import de.mazeflux.core.level.TileMap;

/**
 * Automatic player controller ("solver"). At every tile center it
 * plans a time-aware safe route to the nearest remaining collectible
 * or energy item (teleport links included): a tile at walking depth d
 * is only entered when every dangerous enemy needs longer than d steps
 * to reach it, so the pilot does not run into interceptions or dead
 * ends. When no safe route exists it flees, maximizing the distance to
 * the closest dangerous enemy. Used by the desktop solver run and by
 * the automated playthrough test to demonstrate that every shipped
 * level can actually be completed.
 *
 * The pilot is fully deterministic: given the same simulation state it
 * always makes the same decision, so together with the seeded
 * {@link GameSimulation} whole runs are reproducible.
 */
public final class AutoPilot {

    /** Enemy speed relative to the player assumed by the route planner. */
    public static final float ENEMY_SPEED_RATIO = 1.0f;

    /** Extra safety margin in tiles kept towards dangerous enemies. */
    public static final float SAFETY_MARGIN = 2.0f;

    /** Threat distance that triggers an emergency reversal mid-corridor. */
    public static final int EMERGENCY_DISTANCE = 2;

    /**
     * When a dangerous enemy is closer than this, the pilot goes for
     * an energy item first to turn the pursuers vulnerable, instead of
     * risking being trapped while collecting normal items.
     */
    public static final int ALERT_DISTANCE = 8;

    /** Steps of guaranteed onward escape required after grabbing an item. */
    public static final int ESCAPE_HORIZON = 5;

    /** Simulation steps between two emergency reversals (anti-oscillation). */
    public static final int REVERSAL_COOLDOWN_STEPS = 30;

    /**
     * Vulnerable enemies within this Manhattan distance are hunted for
     * points and to clear the maze; farther ones are ignored so the
     * vulnerability window is spent collecting instead of chasing.
     */
    public static final int HUNT_DISTANCE = 6;

    /**
     * Minimal threat distance of the best reachable tile for the
     * current area to count as "open". When every safely reachable
     * tile is closer than this to a pursuer, the area is about to be
     * sealed and the pilot retreats immediately instead of collecting.
     */
    public static final int OPEN_DISTANCE = 8;

    private final TileMap map;
    private final Map<GridPosition, GridPosition> teleportLinks;
    private final float enemySpeedRatio;
    private final float safetyMargin;
    private final int alertDistance;
    private final int escapeHorizon;
    private final int huntDistance;

    /**
     * Whether energy items are kept as a tactical reserve (only eaten
     * under alert) instead of being swept along with the collectibles.
     * Both strategies win on different maps, so retry attempts try
     * both via the caution profiles.
     */
    private final boolean reserveEnergy;

    /**
     * Whether dead-end pocket items are prioritized whenever a safe
     * round trip exists ("hard items first") instead of only during
     * vulnerability windows. Again both strategies win on different
     * maps, so retries alternate between them.
     */
    private final boolean hardItemsFirst;

    /**
     * Steps needed to walk out of a dead-end branch back to the cyclic
     * "core" of the maze; 0 for tiles that lie on a cycle. Fleeing
     * into a dead end is suicidal, and items inside one are only
     * grabbed when the round trip is guaranteed to stay ahead of all
     * dangerous enemies.
     */
    private final int[][] exitCost;

    /** Steps since the last emergency reversal, to prevent oscillation. */
    private int stepsSinceReversal = Integer.MAX_VALUE / 2;

    /** Threat distance of the tile chosen by the last escape planning. */
    private long lastEscapeSafety;

    /** Distinct first steps towards open space seen by the last escape planning. */
    private final java.util.Set<Direction> lastOpenDirections =
            java.util.EnumSet.noneOf(Direction.class);

    /**
     * Seeded tie-breaker for equivalent directions. Most enemies move
     * without randomness, so identical retries would fail identically;
     * this deterministic-per-variant noise makes every attempt explore
     * a genuinely different run while staying reproducible.
     */
    private final java.util.Random tieBreaker;

    public AutoPilot(Level level) {
        this(level, 0L);
    }

    /**
     * Creates a pilot with a deterministic caution profile derived
     * from the given variant number. Since most enemies move without
     * randomness, a failed attempt would repeat identically; a
     * different variant changes the pilot's caution parameters and
     * therefore the whole run, giving retries a real chance.
     */
    public AutoPilot(Level level, long variant) {
        this(level,
                PROFILES[(int) (Math.abs(variant) % PROFILES.length)][0],
                PROFILES[(int) (Math.abs(variant) % PROFILES.length)][1],
                (int) PROFILES[(int) (Math.abs(variant) % PROFILES.length)][2],
                (int) PROFILES[(int) (Math.abs(variant) % PROFILES.length)][3],
                (int) PROFILES[(int) (Math.abs(variant) % PROFILES.length)][4],
                (Math.abs(variant) / PROFILES.length) % 2 == 1,
                (Math.abs(variant) / PROFILES.length / 2) % 2 == 1,
                variant);
    }

    /**
     * Curated caution profiles used by the variant constructor:
     * {enemy speed ratio, safety margin, alert distance, escape
     * horizon}. Ordered from balanced to extreme so that early retries
     * stay close to the default behavior.
     */
    private static final float[][] PROFILES = {
            {1.0f, 2.0f, 8, 5, 6},
            {0.9f, 1.5f, 8, 5, 6},
            {1.0f, 1.5f, 10, 6, 10},
            {0.9f, 2.0f, 6, 4, 4},
            {0.95f, 1.75f, 8, 7, 8},
            {1.05f, 2.5f, 12, 6, 12},
            {0.9f, 1.5f, 14, 8, 10},
            {1.0f, 2.0f, 14, 4, 8},
            {0.85f, 1.25f, 8, 5, 12},
            {1.1f, 3.0f, 10, 5, 6},
    };

    /** Fully parameterized pilot, used by tuning experiments. */
    AutoPilot(Level level, float enemySpeedRatio, float safetyMargin,
              int alertDistance, int escapeHorizon) {
        this(level, enemySpeedRatio, safetyMargin, alertDistance, escapeHorizon,
                HUNT_DISTANCE, false, false, 0L);
    }

    private AutoPilot(Level level, float enemySpeedRatio, float safetyMargin,
                      int alertDistance, int escapeHorizon, int huntDistance,
                      boolean reserveEnergy, boolean hardItemsFirst, long noiseSeed) {
        this.map = level.tileMap();
        this.teleportLinks = level.teleportLinks();
        this.enemySpeedRatio = enemySpeedRatio;
        this.safetyMargin = safetyMargin;
        this.alertDistance = alertDistance;
        this.escapeHorizon = escapeHorizon;
        this.huntDistance = huntDistance;
        this.reserveEnergy = reserveEnergy;
        this.hardItemsFirst = hardItemsFirst;
        this.exitCost = computeExitCosts();
        this.tieBreaker = new java.util.Random(noiseSeed);
    }

    /**
     * Iteratively prunes dead-end tiles (walkable degree 1, teleport
     * links included) from the maze graph. The pruning round in which
     * a tile is removed is the number of steps needed to leave its
     * dead-end branch; tiles that survive lie on a cycle and get 0.
     */
    private int[][] computeExitCosts() {
        int width = map.width();
        int height = map.height();
        boolean[][] alive = new boolean[height][width];
        int[][] costs = new int[height][width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                alive[y][x] = map.isWalkable(x, y);
            }
        }
        boolean pruned = true;
        while (pruned) {
            pruned = false;
            List<GridPosition> leaves = new ArrayList<>();
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    if (alive[y][x] && countLiveNeighbors(alive, x, y) <= 1) {
                        leaves.add(new GridPosition(x, y));
                    }
                }
            }
            for (GridPosition leaf : leaves) {
                alive[leaf.y()][leaf.x()] = false;
                pruned = true;
            }
        }
        // BFS from the surviving core across the pruned branches: the
        // cost of a branch tile is its walking distance back to the core.
        Deque<GridPosition> queue = new ArrayDeque<>();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (map.isWalkable(x, y)) {
                    costs[y][x] = alive[y][x] ? 0 : -1;
                    if (alive[y][x]) {
                        queue.add(new GridPosition(x, y));
                    }
                }
            }
        }
        while (!queue.isEmpty()) {
            GridPosition tile = queue.poll();
            int next = costs[tile.y()][tile.x()] + 1;
            for (Direction direction : Direction.values()) {
                int nx = tile.x() + direction.dx();
                int ny = tile.y() + direction.dy();
                if (map.isWalkable(nx, ny) && costs[ny][nx] == -1) {
                    costs[ny][nx] = next;
                    queue.add(new GridPosition(nx, ny));
                }
            }
        }
        // An acyclic maze has no core; treat everything as core then.
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (costs[y][x] == -1) {
                    costs[y][x] = 0;
                }
            }
        }
        return costs;
    }

    private int countLiveNeighbors(boolean[][] alive, int x, int y) {
        int count = 0;
        for (Direction direction : Direction.values()) {
            int nx = x + direction.dx();
            int ny = y + direction.dy();
            if (ny >= 0 && ny < alive.length && nx >= 0 && nx < alive[0].length
                    && alive[ny][nx]) {
                count++;
            }
        }
        GridPosition linked = teleportLinks.get(new GridPosition(x, y));
        if (linked != null && alive[linked.y()][linked.x()]) {
            count++;
        }
        return count;
    }

    /**
     * Feeds the next direction wish into the simulation. Call once
     * before every fixed simulation step; between tile centers the
     * pilot keeps the current movement unchanged. Does nothing outside
     * of {@link GameState#RUNNING}, so the READY countdown does not
     * influence the pilot's internal step counting.
     */
    public void steer(GameSimulation simulation) {
        if (simulation.state() != GameState.RUNNING) {
            return;
        }
        if (stepsSinceReversal < Integer.MAX_VALUE / 2) {
            stepsSinceReversal++;
        }
        Direction direction = decide(simulation);
        if (direction != null) {
            simulation.requestDirection(direction);
        }
    }

    /** @return the direction to request next, or null to keep the current one */
    Direction decide(GameSimulation simulation) {
        PlayerActor player = simulation.player();
        List<int[][]> threats = threatFields(simulation);
        if (player.currentDirection() != null && !player.atTileCenter()) {
            return emergencyReversal(player, threats);
        }
        GridPosition tile = player.tile();
        Direction current = player.currentDirection();
        java.util.Set<GridPosition> huntTargets = vulnerableEnemyTiles(simulation);
        if (!huntTargets.isEmpty()) {
            Direction toEnemy = planNonReversing(tile, huntTargets, threats, false, current);
            if (toEnemy != null) {
                return toEnemy;
            }
        }
        if (!threats.isEmpty()) {
            // Early warning: when at most one route towards open space
            // is left (or none), the area is being sealed. Retreat
            // through the remaining corridor before it closes too.
            Direction reverse = current == null ? null : current.opposite();
            Direction escape = planEscapeRoute(tile, threats, reverse,
                    simulation.remainingCollectibles());
            if (escape != null && lastEscapeSafety < OPEN_DISTANCE) {
                return escape;
            }
        }
        if (!simulation.remainingEnergyItems().isEmpty()
                && minThreatDistance(threats, tile.x(), tile.y()) < alertDistance) {
            Direction toEnergy = planNonReversing(tile,
                    simulation.remainingEnergyItems(), threats, true, current);
            if (toEnergy != null) {
                return toEnergy;
            }
        }
        // Only the collectibles are required to finish a level; with
        // the reserve strategy the energy items are saved as a tool
        // and only consumed via the alert rule above.
        java.util.Set<GridPosition> items = new java.util.HashSet<>(
                simulation.remainingCollectibles());
        if (!reserveEnergy) {
            items.addAll(simulation.remainingEnergyItems());
        }
        int windowSteps;
        if (threats.isEmpty()) {
            windowSteps = safeWindowTiles(simulation);
        } else {
            windowSteps = hardItemsFirst ? Integer.MAX_VALUE : 0;
        }
        java.util.Set<GridPosition> pocketItems = new java.util.HashSet<>();
        for (GridPosition item : items) {
            int branch = exitCost[item.y()][item.x()];
            int estimate = Math.abs(item.x() - tile.x())
                    + Math.abs(item.y() - tile.y()) + branch;
            if (branch > 0 && estimate <= windowSteps) {
                pocketItems.add(item);
            }
        }
        if (!pocketItems.isEmpty()) {
            // Hard items first: dead-end pockets are deadly to grab
            // under pressure, so they are cleared whenever a safe
            // round trip exists (the round-trip check inside the
            // planner keeps this honest); the open items can be swept
            // any time later. During vulnerability windows only the
            // pockets reachable before the window closes are chased.
            Direction toPocket = planNonReversing(tile, pocketItems,
                    threats, true, current);
            if (toPocket != null) {
                return toPocket;
            }
        }
        Direction planned = planNonReversing(tile, items, threats, true, current);
        if (planned != null) {
            return planned;
        }
        return flee(player, threats, items);
    }

    /**
     * Route planning that avoids starting with a reversal: constantly
     * flipping between a route and its opposite lets pursuers seal the
     * corridor. Turning around is only allowed when no forward route
     * exists at all.
     */
    private Direction planNonReversing(GridPosition tile, java.util.Set<GridPosition> targets,
                                       List<int[][]> threats, boolean requireContinuation,
                                       Direction current) {
        Direction reverse = current == null ? null : current.opposite();
        Direction planned = planSafeRoute(tile, targets, threats, requireContinuation,
                current, reverse);
        if (planned == null && reverse != null) {
            planned = planSafeRoute(tile, targets, threats, requireContinuation,
                    current, null);
        }
        return planned;
    }

    /**
     * Tiles of walkable distance the player can cover before the
     * first vulnerability expires (with half a second of reserve), or
     * 0 when no enemy is vulnerable right now.
     */
    private static int safeWindowTiles(GameSimulation simulation) {
        float window = Float.MAX_VALUE;
        boolean anyVulnerable = false;
        for (EnemyActor enemy : simulation.enemies()) {
            if (enemy.state() == EnemyState.VULNERABLE) {
                anyVulnerable = true;
                window = Math.min(window, enemy.vulnerableSecondsLeft());
            }
        }
        if (!anyVulnerable) {
            return 0;
        }
        return Math.max(0, (int) ((window - 0.5f) * PlayerActor.SPEED_TILES_PER_SECOND));
    }

    /**
     * Tiles of nearby enemies that are vulnerable for more than one
     * second: defeating them clears the maze for a while (they return
     * to their start and respawn), which is the safest way to reach
     * items in guarded dead-end pockets.
     */
    private java.util.Set<GridPosition> vulnerableEnemyTiles(GameSimulation simulation) {
        java.util.Set<GridPosition> targets = new java.util.HashSet<>();
        GridPosition player = simulation.player().tile();
        for (EnemyActor enemy : simulation.enemies()) {
            GridPosition tile = enemy.tile();
            int manhattan = Math.abs(tile.x() - player.x())
                    + Math.abs(tile.y() - player.y());
            if (enemy.state() == EnemyState.VULNERABLE
                    && enemy.vulnerableSecondsLeft() > 1f
                    && manhattan <= huntDistance) {
                targets.add(tile);
            }
        }
        return targets;
    }

    /**
     * Breadth-first route search from the player's tile over walkable
     * neighbors and teleport links. A tile at depth d is only entered
     * when the closest dangerous enemy needs more than
     * {@code d * ENEMY_SPEED_RATIO + SAFETY_MARGIN} tiles to reach it.
     *
     * @return the first step of the safe route to the nearest target
     *         tile, or null when no target is safely reachable right now
     */
    private Direction planSafeRoute(GridPosition start, java.util.Set<GridPosition> targets,
                                    List<int[][]> threats, boolean requireContinuation,
                                    Direction preferred, Direction bannedFirstStep) {
        int width = map.width();
        int height = map.height();
        int[][] depth = new int[height][width];
        Direction[][] firstStep = new Direction[height][width];
        for (int[] row : depth) {
            java.util.Arrays.fill(row, -1);
        }
        Deque<GridPosition> queue = new ArrayDeque<>();
        depth[start.y()][start.x()] = 0;
        queue.add(start);
        while (!queue.isEmpty()) {
            GridPosition tile = queue.poll();
            int d = depth[tile.y()][tile.x()];
            Direction step = firstStep[tile.y()][tile.x()];
            if (d > 0 && targets.contains(tile)
                    && (!requireContinuation
                        || (roundTripIsSafe(threats, tile, d)
                            && hasSafeContinuation(threats, tile, d)))) {
                return step;
            }
            GridPosition linked = teleportLinks.get(tile);
            if (linked != null && depth[linked.y()][linked.x()] < 0
                    && isSafeAtDepth(threats, linked, d)) {
                depth[linked.y()][linked.x()] = d;
                firstStep[linked.y()][linked.x()] = step;
                queue.add(linked);
            }
            for (Direction direction : directionsPreferring(preferred)) {
                if (d == 0 && direction == bannedFirstStep) {
                    continue;
                }
                int nx = tile.x() + direction.dx();
                int ny = tile.y() + direction.dy();
                if (!map.isWalkable(nx, ny) || depth[ny][nx] >= 0) {
                    continue;
                }
                GridPosition next = new GridPosition(nx, ny);
                if (!isSafeAtDepth(threats, next, d + 1)) {
                    continue;
                }
                depth[ny][nx] = d + 1;
                firstStep[ny][nx] = step == null ? direction : step;
                queue.add(next);
            }
        }
        return null;
    }

    /**
     * Direction order with the preferred (current) one first, so equal
     * length routes keep the player moving straight instead of
     * flip-flopping between equivalent alternatives.
     */
    private Direction[] directionsPreferring(Direction preferred) {
        Direction[] order = Direction.values();
        // Deterministic-per-variant shuffle of the base order.
        for (int i = order.length - 1; i > 0; i--) {
            int j = tieBreaker.nextInt(i + 1);
            Direction swap = order[i];
            order[i] = order[j];
            order[j] = swap;
        }
        if (preferred == null) {
            return order;
        }
        Direction[] preferredFirst = new Direction[4];
        preferredFirst[0] = preferred;
        int index = 1;
        for (Direction direction : order) {
            if (direction != preferred) {
                preferredFirst[index++] = direction;
            }
        }
        return preferredFirst;
    }

    /** @return whether the tile is out of enemy reach for the given walking depth */
    private boolean isSafeAtDepth(List<int[][]> threats, GridPosition tile, int depth) {
        long threat = minThreatDistance(threats, tile.x(), tile.y());
        return threat > depth * enemySpeedRatio + safetyMargin;
    }

    /**
     * For items inside a dead-end branch the pilot must get in AND out
     * before an enemy can seal the branch: the tile must still be out
     * of enemy reach after the full round trip through the branch.
     */
    private boolean roundTripIsSafe(List<int[][]> threats, GridPosition tile, int depth) {
        int branch = exitCost[tile.y()][tile.x()];
        if (branch == 0) {
            return true;
        }
        return isSafeAtDepth(threats, tile, depth + 2 * branch);
    }

    /**
     * A tile is only worth entering for an item when the pilot can
     * still keep escaping for the configured escape horizon of steps
     * afterwards; otherwise items sitting in dead-end pockets would
     * lure the player into a trap while being chased.
     */
    private boolean hasSafeContinuation(List<int[][]> threats, GridPosition tile, int depth) {
        if (threats.isEmpty()) {
            return true;
        }
        java.util.Set<GridPosition> visited = new java.util.HashSet<>();
        visited.add(tile);
        List<GridPosition> frontier = new ArrayList<>();
        frontier.add(tile);
        for (int ahead = 1; ahead <= escapeHorizon; ahead++) {
            List<GridPosition> next = new ArrayList<>();
            for (GridPosition current : frontier) {
                GridPosition linked = teleportLinks.get(current);
                if (linked != null && visited.add(linked)
                        && isSafeAtDepth(threats, linked, depth + ahead)) {
                    next.add(linked);
                }
                for (Direction direction : Direction.values()) {
                    int nx = current.x() + direction.dx();
                    int ny = current.y() + direction.dy();
                    GridPosition neighbor = new GridPosition(nx, ny);
                    if (map.isWalkable(nx, ny) && visited.add(neighbor)
                            && isSafeAtDepth(threats, neighbor, depth + ahead)) {
                        next.add(neighbor);
                    }
                }
            }
            if (next.isEmpty()) {
                return false;
            }
            frontier = next;
        }
        return true;
    }

    /**
     * No safe route to an item exists: plan an escape instead. The
     * same time-aware BFS explores every tile the player can reach
     * before the enemies do; the pilot heads for the reachable tile
     * with the largest distance to the closest dangerous enemy, which
     * avoids being pinced in a corridor. When even that fails (the
     * player is already boxed in) it greedily steps onto the neighbor
     * with the largest threat distance.
     */
    private Direction flee(PlayerActor player, List<int[][]> threats,
                           java.util.Set<GridPosition> items) {
        Direction reverse = player.currentDirection() == null
                ? null : player.currentDirection().opposite();
        Direction planned = planEscapeRoute(player.tile(), threats, reverse, items);
        if (planned == null && reverse != null) {
            planned = planEscapeRoute(player.tile(), threats, null, items);
        }
        if (planned != null) {
            return planned;
        }
        GridPosition tile = player.tile();
        Direction best = null;
        long bestSafety = Long.MIN_VALUE;
        int bestExitCost = Integer.MAX_VALUE;
        for (Direction direction : Direction.values()) {
            int nx = tile.x() + direction.dx();
            int ny = tile.y() + direction.dy();
            if (!map.isWalkable(nx, ny)) {
                continue;
            }
            long safety = minThreatDistance(threats, nx, ny);
            int cost = exitCost[ny][nx];
            // Never flee deeper into a dead end when an alternative exists.
            boolean better = cost < bestExitCost
                    || (cost == bestExitCost && (safety > bestSafety
                        || (safety == bestSafety && best == reverse && direction != reverse)));
            if (better) {
                best = direction;
                bestSafety = safety;
                bestExitCost = cost;
            }
        }
        return best;
    }

    /**
     * Time-aware BFS like {@link #planSafeRoute}, but aiming for the
     * safest reachable tile instead of an item.
     *
     * @return the first step towards the reachable tile with the
     *         largest threat distance, or null when no neighbor is safe
     */
    private Direction planEscapeRoute(GridPosition start, List<int[][]> threats,
                                      Direction bannedFirstStep,
                                      java.util.Set<GridPosition> items) {
        int width = map.width();
        int height = map.height();
        int[][] itemDistances = distancesFrom(items);
        int[][] depth = new int[height][width];
        Direction[][] firstStep = new Direction[height][width];
        for (int[] row : depth) {
            java.util.Arrays.fill(row, -1);
        }
        Deque<GridPosition> queue = new ArrayDeque<>();
        depth[start.y()][start.x()] = 0;
        queue.add(start);
        Direction best = null;
        int bestDepth = -1;
        long bestSafety = Long.MIN_VALUE;
        Direction bestOpen = null;
        int bestOpenItemDistance = Integer.MAX_VALUE;
        lastEscapeSafety = Long.MIN_VALUE;
        lastOpenDirections.clear();
        while (!queue.isEmpty()) {
            GridPosition tile = queue.poll();
            int d = depth[tile.y()][tile.x()];
            Direction step = firstStep[tile.y()][tile.x()];
            if (step != null && exitCost[tile.y()][tile.x()] == 0) {
                long safety = minThreatDistance(threats, tile.x(), tile.y());
                lastEscapeSafety = Math.max(lastEscapeSafety, safety);
                if (safety >= OPEN_DISTANCE) {
                    lastOpenDirections.add(step);
                    // Prefer lurking close to the remaining items, so
                    // the pilot can strike the moment a window opens.
                    int itemDistance = itemDistances[tile.y()][tile.x()];
                    if (itemDistance < bestOpenItemDistance) {
                        bestOpenItemDistance = itemDistance;
                        bestOpen = step;
                    }
                }
                if (d > bestDepth || (d == bestDepth && safety > bestSafety)) {
                    bestDepth = d;
                    bestSafety = safety;
                    best = step;
                }
            }
            GridPosition linked = teleportLinks.get(tile);
            if (linked != null && depth[linked.y()][linked.x()] < 0
                    && isSafeAtDepth(threats, linked, d)) {
                depth[linked.y()][linked.x()] = d;
                firstStep[linked.y()][linked.x()] = step;
                queue.add(linked);
            }
            for (Direction direction : Direction.values()) {
                if (d == 0 && direction == bannedFirstStep) {
                    continue;
                }
                int nx = tile.x() + direction.dx();
                int ny = tile.y() + direction.dy();
                if (!map.isWalkable(nx, ny) || depth[ny][nx] >= 0) {
                    continue;
                }
                GridPosition next = new GridPosition(nx, ny);
                if (!isSafeAtDepth(threats, next, d + 1)) {
                    continue;
                }
                depth[ny][nx] = d + 1;
                firstStep[ny][nx] = step == null ? direction : step;
                queue.add(next);
            }
        }
        return bestOpen != null ? bestOpen : best;
    }

    /**
     * Multi-source BFS distances from the given tiles over walkable
     * neighbors and teleport links.
     */
    private int[][] distancesFrom(java.util.Set<GridPosition> sources) {
        int[][] distances = new int[map.height()][map.width()];
        for (int[] row : distances) {
            java.util.Arrays.fill(row, Integer.MAX_VALUE);
        }
        Deque<GridPosition> queue = new ArrayDeque<>();
        for (GridPosition source : sources) {
            distances[source.y()][source.x()] = 0;
            queue.add(source);
        }
        while (!queue.isEmpty()) {
            GridPosition tile = queue.poll();
            int next = distances[tile.y()][tile.x()] + 1;
            GridPosition linked = teleportLinks.get(tile);
            if (linked != null && distances[linked.y()][linked.x()] > next) {
                distances[linked.y()][linked.x()] = next;
                queue.add(linked);
            }
            for (Direction direction : Direction.values()) {
                int nx = tile.x() + direction.dx();
                int ny = tile.y() + direction.dy();
                if (map.isWalkable(nx, ny) && distances[ny][nx] > next) {
                    distances[ny][nx] = next;
                    queue.add(new GridPosition(nx, ny));
                }
            }
        }
        return distances;
    }

    /**
     * Between tile centers the only possible correction is an
     * immediate reversal. It is taken when a dangerous enemy is about
     * to block the tile ahead while the way back is clearly safer.
     */
    private Direction emergencyReversal(PlayerActor player, List<int[][]> threats) {
        Direction direction = player.currentDirection();
        GridPosition tile = player.tile();
        int aheadX = tile.x() + direction.dx();
        int aheadY = tile.y() + direction.dy();
        int backX = tile.x() - direction.dx();
        int backY = tile.y() - direction.dy();
        if (!map.isWalkable(aheadX, aheadY) || !map.isWalkable(backX, backY)) {
            return null;
        }
        long ahead = minThreatDistance(threats, aheadX, aheadY);
        long back = minThreatDistance(threats, backX, backY);
        if (ahead <= EMERGENCY_DISTANCE && back > ahead + 1
                && stepsSinceReversal >= REVERSAL_COOLDOWN_STEPS) {
            stepsSinceReversal = 0;
            return direction.opposite();
        }
        return null;
    }

    /** BFS distance fields from every currently dangerous enemy. */
    private List<int[][]> threatFields(GameSimulation simulation) {
        List<int[][]> threats = new ArrayList<>();
        for (EnemyActor enemy : simulation.enemies()) {
            if (enemy.state().isDangerous()) {
                threats.add(DistanceField.fromTarget(map, enemy.tile()));
            }
        }
        return threats;
    }

    private static long minThreatDistance(List<int[][]> threats, int x, int y) {
        long minimum = Long.MAX_VALUE;
        for (int[][] threat : threats) {
            if (threat[y][x] != DistanceField.UNREACHABLE) {
                minimum = Math.min(minimum, threat[y][x]);
            }
        }
        return minimum;
    }
}
