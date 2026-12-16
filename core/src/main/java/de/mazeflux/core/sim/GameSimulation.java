package de.mazeflux.core.sim;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import de.mazeflux.core.level.GridPosition;
import de.mazeflux.core.level.Level;
import de.mazeflux.core.level.TileMap;
import de.mazeflux.core.level.TileType;

/**
 * The rules of one level, independent of rendering and input. The
 * simulation runs in fixed steps of {@link #STEP} seconds, so it plays
 * the same on every device and can be replayed in tests.
 *
 * <p>Besides the genre's usual rules (eat every dot, energy orbs make
 * the chasers edible for a while) the game has <em>flow</em>: dots
 * eaten without a pause raise the flow level, which multiplies the
 * points per dot and lets the figure run a little faster. Each gap of
 * {@link #FLOW_WINDOW} seconds without a dot costs one flow level; the
 * speed bonus fades out over {@link #FLOW_SPEED_FADE_SECONDS} per level
 * instead of stopping the figure short. At the top flow level an energy
 * orb scares the chasers {@link #MAX_FLOW_ORB_BONUS} seconds longer.
 *
 * <p>When only {@link #HUNTING_DOTS} dots are left, the endgame starts:
 * the {@link EnemyType#BRUTE} <em>hunts</em> (no more scatter phases,
 * faster, see {@link DifficultySettings#huntingSpeed()}), each dot
 * is worth a flat {@link #ENDGAME_DOT_POINTS}, the player runs at least
 * at the speed of flow level {@link #ENDGAME_FLOW_SPEED}, picks up
 * dots in the tiles next to its own when passing them and sweeps up the
 * rest of a corridor stretch (up to the next junction) with its first
 * dot, so the last dots do not turn into a slow search. After a lost
 * life the hunt waits {@link #HUNT_DELAY_AFTER_DEATH} seconds of play.
 *
 * <p>No dangerous chaser is ever faster than {@link #ENEMY_SPEED_CAP}
 * times the player's base speed (tunnels slow them further).
 */
public final class GameSimulation {

    /** Length of one simulation step in seconds. */
    public static final float STEP = 1f / 120f;

    public static final int STARTING_LIVES = 3;
    public static final int MAX_LIVES = 5;

    /** Highest flow level. */
    public static final int MAX_FLOW = 4;
    /** Dots in a row needed for each flow level. */
    public static final int DOTS_PER_FLOW_LEVEL = 8;
    /** Seconds without a dot after which one flow level is lost. */
    public static final float FLOW_WINDOW = 0.7f;
    /** Seconds over which the speed bonus of one lost flow level fades out. */
    public static final float FLOW_SPEED_FADE_SECONDS = 1.0f;
    /** Speed bonus per flow level, relative to the base speed. */
    public static final float FLOW_SPEED_BONUS = 0.06f;
    /** Extra scared seconds of an orb eaten at the top flow level. */
    public static final float MAX_FLOW_ORB_BONUS = 1.5f;

    /** At this many dots left the BRUTE starts hunting. */
    public static final int HUNTING_DOTS = 20;
    /** No dangerous chaser is ever faster than this times the player's base speed. */
    public static final float ENEMY_SPEED_CAP = DifficultySettings.ENEMY_SPEED_CAP;
    /** Seconds of play after a lost life before the BRUTE hunts again. */
    public static final float HUNT_DELAY_AFTER_DEATH = 4f;
    /**
     * In the endgame the player runs at least as fast as at this flow
     * level, since scattered dots hardly allow a flow streak.
     */
    public static final int ENDGAME_FLOW_SPEED = 2;
    /** Points of each of the last {@link #HUNTING_DOTS} dots, whatever the flow. */
    public static final int ENDGAME_DOT_POINTS = 50;
    /**
     * In the endgame a dot this close to the player (tile centers, in
     * tiles) in a neighbouring tile is picked up in passing. A bit more
     * than one tile, so a side dot is caught within about a third of a
     * tile around the junction's center, whatever the step length.
     */
    static final float MAGNET_DISTANCE = 1.06f;
    /** A player standing still this long is hunted by every chaser along the shortest path. */
    static final float STALL_SECONDS = 1.5f;

    /** Countdown at the start of a level. */
    public static final float READY_SECONDS = 1.8f;
    /** Shorter countdown after a lost life; see {@link #readySeconds()}. */
    public static final float READY_AFTER_DEATH_SECONDS = 1.2f;
    public static final float DYING_SECONDS = 1.6f;
    /** The simulation halts this long after a chaser was eaten, to let the moment land. */
    public static final float EAT_PAUSE_SECONDS = 0.35f;
    public static final float GEM_SECONDS = 9f;
    /** Highest gem value, reached in level 13. */
    public static final int GEM_MAX_POINTS = 3000;

    public static final int DOT_POINTS = 10;
    public static final int ORB_POINTS = 50;
    /** Points for the first, second, third and fourth chaser eaten on one orb. */
    static final int[] CHAIN_POINTS = {250, 500, 1000, 2000};
    public static final int EXTRA_LIFE_EVERY = 20000;

    /** Distance in tiles at which a dangerous chaser catches the player. */
    static final float CATCH_DISTANCE = 0.6f;
    /** Distance in tiles at which the player eats a scared chaser; generous on purpose. */
    static final float EAT_DISTANCE = 0.85f;
    /** Path distance a re-offered or new gem keeps from every dangerous chaser. */
    static final int GEM_SAFE_DISTANCE = 6;
    static final float LEAVING_SPEED = 3.0f;
    static final float EATEN_SPEED = 11f;
    static final float TUNNEL_FACTOR = 0.55f;
    /** A charge is never faster than this times the player's base speed. */
    static final float CHARGE_SPEED_CAP = ENEMY_SPEED_CAP;
    /** Within this walking distance the DART stops cutting off and chases directly. */
    static final int DART_DIRECT_RANGE = 3;
    /**
     * Walking distance from the player (along its way, without turning
     * back) at which a new gem appears; the way there turns off at a
     * junction at least once, so the player has to choose it.
     */
    static final int GEM_MIN_AHEAD = 6;
    static final int GEM_MAX_AHEAD = 12;
    static final float RELEASE_AFTER_DEATH_FACTOR = 0.6f;
    static final float PEN_REST_SECONDS = 0.5f;

    private static final Direction[] DIRECTIONS = Direction.values();
    private static final Direction[] DECISION_ORDER = {
        Direction.UP, Direction.LEFT, Direction.DOWN, Direction.RIGHT
    };
    private static final int UNREACHABLE = Integer.MAX_VALUE;

    private final Level level;
    private final TileMap map;
    private final Map<GridPosition, GridPosition> teleports;
    private final DifficultySettings difficulty;
    /** State of a small SplitMix64 generator, so copies continue identically. */
    private long randomState;
    private final Player player;
    private final List<Enemy> enemies = new ArrayList<>();
    private final Set<GridPosition> dots;
    private final Set<GridPosition> orbs;
    private final int totalDots;
    /**
     * Whether the endgame rules (magnet, corridor sweep, flat points) can
     * start: only in full-sized mazes, more than twice
     * {@link #HUNTING_DOTS} dots; a tiny maze would be swept at once.
     */
    private boolean endgameRules;
    private final boolean[][] tunnel;
    private final Set<GridPosition> pen = new HashSet<>();
    private final GridPosition penCenter;
    private final GridPosition penExit;
    private final int[][] distanceToPen;
    private final int[][] distanceToExit;
    /** For each tile index ({@code y * width + x}) the linked teleport's index, or -1. */
    private final int[] teleportTo;
    /** Reused queue of the breadth-first walks; per instance, as copies may run in parallel. */
    private int[] bfsQueue;

    private GameEventListener listener = new GameEventListener() { };
    private GameState state = GameState.READY;
    private GameState stateBeforePause = GameState.READY;
    private float stateTime;
    private float clock;
    private float accumulator;
    private int lives;
    private int score;
    private int nextExtraLife;
    private int flowStreak;
    private int flowLevel;
    private float sinceDot = FLOW_WINDOW;
    /** Flow levels whose speed bonus currently applies; follows the flow level, fading when it drops. */
    private float flowSpeedLevel;
    private int chain;
    private int wave;
    private float waveTime;
    private boolean scattering = true;
    private float pauseLeft;
    private GridPosition gem;
    private float gemLeft;
    private int gemsShown;
    private int gemsEaten;
    /** A gem was on the board when a life was lost; it comes back with the next round. */
    private boolean gemLost;
    private int round;
    /** Whether the BRUTE hunts because few dots are left. */
    private boolean hunting;
    /** Seconds of play left before the hunt may start again after a lost life. */
    private float huntDelay;
    /** Length of the current countdown. */
    private float readySeconds = READY_SECONDS;
    /** Seconds the player has not moved while the game ran. */
    private float stillTime;
    /** Walking distances to the player's tile, derived state, recomputed when it moves on. */
    private int[][] playerField;
    private GridPosition playerFieldTile;
    /** Cache of {@link #directionToNearestDot()}, derived state. */
    private GridPosition dotDirectionTile;
    private int dotDirectionCount = -1;
    private Direction dotDirection;

    /**
     * @param seed  seed for the scared and roaming chasers' random choices
     * @param lives lives at the start of the level
     * @param score score carried over from the previous level
     */
    public GameSimulation(Level level, long seed, DifficultySettings difficulty,
                          int lives, int score) {
        this.level = level;
        this.map = level.tileMap();
        this.teleports = level.teleportLinks();
        this.difficulty = difficulty;
        this.randomState = seed;
        this.player = new Player(level.playerStart());
        this.dots = new HashSet<>(level.collectibles());
        this.orbs = new HashSet<>(level.energyItems());
        this.totalDots = dots.size();
        this.endgameRules = totalDots > 2 * HUNTING_DOTS;
        this.lives = lives;
        this.score = score;
        this.nextExtraLife = (score / EXTRA_LIFE_EVERY + 1) * EXTRA_LIFE_EVERY;
        this.tunnel = findTunnels();
        this.teleportTo = new int[map.width() * map.height()];
        Arrays.fill(teleportTo, -1);
        for (Map.Entry<GridPosition, GridPosition> link : teleports.entrySet()) {
            teleportTo[link.getKey().y() * map.width() + link.getKey().x()] =
                    link.getValue().y() * map.width() + link.getValue().x();
        }
        GridPosition gate = findGate();
        if (gate != null) {
            penCenter = new GridPosition(gate.x(), gate.y() + 1);
            penExit = new GridPosition(gate.x(), gate.y() - 1);
            collectPen(penCenter);
            distanceToPen = distances(penCenter);
            distanceToExit = distances(penExit);
        } else {
            penCenter = null;
            penExit = null;
            distanceToPen = null;
            distanceToExit = null;
        }
        List<GridPosition> starts = new ArrayList<>(level.enemyStarts());
        EnemyType[] roster = difficulty.roster();
        addPenStarts(starts, roster.length);
        for (int i = 0; i < Math.min(roster.length, starts.size()); i++) {
            enemies.add(new Enemy(roster[i], i, starts.get(i)));
        }
        startRound(false);
    }

    /** A copy that plays on independently, e.g. for a computer player's look-ahead. */
    private GameSimulation(GameSimulation other) {
        level = other.level;
        map = other.map;
        teleports = other.teleports;
        difficulty = other.difficulty;
        randomState = other.randomState;
        player = other.player.copy();
        for (Enemy enemy : other.enemies) {
            enemies.add(enemy.copy());
        }
        dots = new HashSet<>(other.dots);
        orbs = new HashSet<>(other.orbs);
        totalDots = other.totalDots;
        endgameRules = other.endgameRules;
        tunnel = other.tunnel;
        teleportTo = other.teleportTo;
        pen.addAll(other.pen);
        penCenter = other.penCenter;
        penExit = other.penExit;
        distanceToPen = other.distanceToPen;
        distanceToExit = other.distanceToExit;
        state = other.state;
        stateBeforePause = other.stateBeforePause;
        stateTime = other.stateTime;
        clock = other.clock;
        accumulator = other.accumulator;
        lives = other.lives;
        score = other.score;
        nextExtraLife = other.nextExtraLife;
        flowStreak = other.flowStreak;
        flowLevel = other.flowLevel;
        sinceDot = other.sinceDot;
        flowSpeedLevel = other.flowSpeedLevel;
        chain = other.chain;
        wave = other.wave;
        waveTime = other.waveTime;
        scattering = other.scattering;
        pauseLeft = other.pauseLeft;
        gem = other.gem;
        gemLeft = other.gemLeft;
        gemsShown = other.gemsShown;
        gemsEaten = other.gemsEaten;
        gemLost = other.gemLost;
        round = other.round;
        hunting = other.hunting;
        huntDelay = other.huntDelay;
        readySeconds = other.readySeconds;
        stillTime = other.stillTime;
        playerField = other.playerField;
        playerFieldTile = other.playerFieldTile;
    }

    /** @return an independent copy without event listener */
    public GameSimulation copy() {
        return new GameSimulation(this);
    }

    private int nextInt(int bound) {
        randomState += 0x9E3779B97F4A7C15L;
        long z = randomState;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z = z ^ (z >>> 31);
        return (int) Math.floorMod(z, (long) bound);
    }

    public void setEventListener(GameEventListener eventListener) {
        this.listener = eventListener != null ? eventListener : new GameEventListener() { };
    }

    // ---------------------------------------------------------------- input

    /** Records a direction wish; ignored while no figure can move. */
    public void requestDirection(Direction direction) {
        if (state == GameState.READY || state == GameState.RUNNING) {
            player.request(direction);
        }
    }

    public void pause() {
        if (state.isActive()) {
            stateBeforePause = state;
            state = GameState.PAUSED;
        }
    }

    public void resume() {
        if (state == GameState.PAUSED) {
            state = stateBeforePause;
        }
    }

    public void togglePause() {
        if (state == GameState.PAUSED) {
            resume();
        } else {
            pause();
        }
    }

    // ---------------------------------------------------------------- time

    /** Advances the simulation by real time, in fixed steps. */
    public void advance(float delta) {
        if (state == GameState.PAUSED) {
            return;
        }
        accumulator += Math.min(delta, 0.25f);
        while (accumulator >= STEP) {
            accumulator -= STEP;
            step();
        }
    }

    /** Runs exactly one fixed step. */
    public void step() {
        if (state == GameState.PAUSED) {
            return;
        }
        stateTime += STEP;
        clock += STEP;
        if (state != GameState.RUNNING || pauseLeft > 0f) {
            // Nobody moves in this step: keep the render interpolation still.
            holdFigures();
        }
        switch (state) {
            case READY:
                player.applyWishOnly(map);
                if (stateTime >= readySeconds) {
                    setState(GameState.RUNNING);
                }
                break;
            case RUNNING:
                if (pauseLeft > 0f) {
                    pauseLeft -= STEP;
                    break;
                }
                play();
                break;
            case DYING:
                if (stateTime >= DYING_SECONDS) {
                    lives--;
                    if (lives <= 0) {
                        setState(GameState.GAME_OVER);
                        listener.onGameOver();
                    } else {
                        startRound(true);
                    }
                }
                break;
            default:
                break;
        }
    }

    private void holdFigures() {
        player.hold();
        for (Enemy enemy : enemies) {
            enemy.hold();
        }
    }

    private void play() {
        GridPosition at = player.tile();
        if (!map.contains(at.x(), at.y()) || !tunnel[at.y()][at.x()]) {
            // A tunnel has no dots: crossing it does not cost flow.
            sinceDot += STEP;
        }
        if (sinceDot > FLOW_WINDOW && flowStreak > 0) {
            loseFlowLevel();
        }
        if (flowSpeedLevel > flowLevel) {
            flowSpeedLevel = Math.max(flowLevel, flowSpeedLevel - STEP / FLOW_SPEED_FADE_SECONDS);
        } else {
            flowSpeedLevel = flowLevel;
        }
        player.step(map, teleports, playerSpeed(), STEP);
        stillTime = player.isMoving() ? 0f : stillTime + STEP;
        eatAtPlayer();
        if (dots.isEmpty()) {
            setState(GameState.LEVEL_CLEAR);
            listener.onLevelCleared();
            return;
        }
        if (huntDelay > 0f) {
            huntDelay = Math.max(0f, huntDelay - STEP);
        }
        if (!hunting && huntDelay <= 0f && dots.size() <= HUNTING_DOTS) {
            hunting = true;
            listener.onHuntingStarted();
        }
        updateWaves();
        for (Enemy enemy : enemies) {
            moveEnemy(enemy);
        }
        checkTouches();
        if (gem != null) {
            gemLeft -= STEP;
            if (gemLeft <= 0f) {
                gem = null;
            }
        }
    }

    private void setState(GameState newState) {
        state = newState;
        stateTime = 0f;
    }

    /**
     * A window passed without a dot: one flow level is lost, and the next
     * window starts. Below the first level the streak simply ends.
     */
    private void loseFlowLevel() {
        int previous = flowLevel;
        if (previous == 0) {
            flowStreak = 0;
            return;
        }
        flowStreak = (previous - 1) * DOTS_PER_FLOW_LEVEL;
        sinceDot = 0f;
        updateFlowLevel();
        listener.onFlowBroken(previous);
    }

    private void startRound(boolean afterDeath) {
        round++;
        player.reset(level.playerStart());
        int inPen = 0;
        float interval = difficulty.releaseInterval()
                * (afterDeath ? RELEASE_AFTER_DEATH_FACTOR : 1f);
        for (Enemy enemy : enemies) {
            if (pen.contains(enemy.start())) {
                inPen++;
                enemy.placeAtStart(Enemy.Mode.IN_PEN, interval * inPen);
            } else {
                enemy.placeAtStart(Enemy.Mode.ACTIVE, 0f);
                chooseNextTile(enemy, enemy.start());
            }
        }
        wave = 0;
        waveTime = 0f;
        scattering = difficulty.scatterSeconds(0) > 0f;
        flowStreak = 0;
        flowLevel = 0;
        flowSpeedLevel = 0f;
        sinceDot = FLOW_WINDOW;
        pauseLeft = 0f;
        stillTime = 0f;
        // Hunting starts again with few dots left, after a breather following a lost life.
        hunting = false;
        huntDelay = afterDeath ? HUNT_DELAY_AFTER_DEATH : 0f;
        readySeconds = afterDeath ? READY_AFTER_DEATH_SECONDS : READY_SECONDS;
        gemLost |= gem != null;
        gem = null;
        accumulator = 0f;
        setState(GameState.READY);
        listener.onReady();
        if (gemLost) {
            gemLost = false;
            showGem();
        }
    }

    // ---------------------------------------------------------------- eating

    private void eatAtPlayer() {
        GridPosition tile = player.tile();
        if (dots.contains(tile)) {
            eatDotAtPlayer(tile);
        } else if (orbs.remove(tile)) {
            sinceDot = 0f;
            addScore(ORB_POINTS);
            chain = 0;
            float scared = scaredSecondsNow();
            for (Enemy enemy : enemies) {
                if (enemy.mode != Enemy.Mode.EATEN) {
                    enemy.scaredLeft = scared;
                    if (enemy.mode == Enemy.Mode.ACTIVE) {
                        enemy.reverseRequested = true;
                        enemy.stopCharging();
                    }
                }
            }
            listener.onOrbEaten(tile.x(), tile.y());
        } else if (gem != null && gem.equals(tile)) {
            int points = gemPoints();
            addScore(points);
            gemsEaten++;
            listener.onGemEaten(tile.x(), tile.y(), points);
            gem = null;
        }
        if (isEndgame()) {
            eatNeighbouringDots(tile);
        }
    }

    /**
     * Eats the dot on the player's tile; in the endgame the rest of the
     * corridor stretch ahead goes with it.
     */
    private void eatDotAtPlayer(GridPosition tile) {
        boolean endgame = isEndgame();
        eatDot(tile);
        if (endgame && player.direction() != null) {
            sweepCorridor(tile, player.direction());
        }
    }

    /**
     * The endgame's corridor sweep: starting next to {@code from} in the
     * given direction, eats the dots of the corridor (around corners)
     * one after another until a tile without dot, a junction (whose dot
     * is still eaten), a tunnel or a dead end. Does nothing if
     * {@code from} itself is a junction, where the player may still turn.
     */
    private void sweepCorridor(GridPosition from, Direction direction) {
        if (exits(from.x(), from.y()) >= 3) {
            return;
        }
        int x = from.x();
        int y = from.y();
        Direction heading = direction;
        for (int guard = 0; guard < map.width() * map.height() && !dots.isEmpty(); guard++) {
            if (!map.isWalkable(x + heading.dx(), y + heading.dy())) {
                // A corner: follow the corridor to its open side.
                Direction turned = null;
                for (Direction side : DIRECTIONS) {
                    if (side != heading.opposite() && side != heading
                            && map.isWalkable(x + side.dx(), y + side.dy())) {
                        turned = side;
                    }
                }
                if (turned == null) {
                    return;
                }
                heading = turned;
            }
            int nx = x + heading.dx();
            int ny = y + heading.dy();
            if (tunnel[ny][nx]) {
                return;
            }
            GridPosition next = new GridPosition(nx, ny);
            if (!dots.contains(next)) {
                return;
            }
            eatDot(next);
            x = nx;
            y = ny;
            if (exits(x, y) != 2) {
                return;
            }
        }
    }

    /** @return whether few dots are left, so the endgame rules apply */
    private boolean isEndgame() {
        return endgameRules && !dots.isEmpty() && dots.size() <= HUNTING_DOTS;
    }

    /**
     * The endgame's dot magnet: a dot in a tile next to the player's
     * (and therefore directly connected, as walls fill whole tiles) is
     * picked up once the player is within {@link #MAGNET_DISTANCE} of
     * it, e.g. when passing the junction of a side corridor; the rest of
     * that corridor stretch goes with it ({@link #sweepCorridor}).
     */
    private void eatNeighbouringDots(GridPosition tile) {
        for (Direction direction : DIRECTIONS) {
            GridPosition next = new GridPosition(tile.x() + direction.dx(),
                    tile.y() + direction.dy());
            if (!dots.contains(next)) {
                continue;
            }
            float dx = next.x() - player.x();
            float dy = next.y() - player.y();
            if (dx * dx + dy * dy <= MAGNET_DISTANCE * MAGNET_DISTANCE) {
                eatDot(next);
                sweepCorridor(next, direction);
            }
        }
    }

    private void eatDot(GridPosition tile) {
        boolean endgame = isEndgame();
        dots.remove(tile);
        if (sinceDot <= FLOW_WINDOW) {
            flowStreak++;
        } else {
            flowStreak = 1;
        }
        sinceDot = 0f;
        updateFlowLevel();
        int points = endgame ? ENDGAME_DOT_POINTS : DOT_POINTS * (1 + flowLevel);
        addScore(points);
        listener.onDotEaten(tile.x(), tile.y(), flowLevel, points);
        maybeShowGem();
    }

    private void updateFlowLevel() {
        int newLevel = Math.min(MAX_FLOW, flowStreak / DOTS_PER_FLOW_LEVEL);
        if (newLevel != flowLevel) {
            flowLevel = newLevel;
            listener.onFlowLevelChanged(flowLevel);
        }
    }

    /** @return how long an orb eaten now scares the chasers */
    private float scaredSecondsNow() {
        return difficulty.scaredSeconds() + (flowLevel >= MAX_FLOW ? MAX_FLOW_ORB_BONUS : 0f);
    }

    private void maybeShowGem() {
        int eaten = totalDots - dots.size();
        float[] thresholds = {0.35f, 0.75f};
        if (gemsShown < thresholds.length && eaten >= totalDots * thresholds[gemsShown]) {
            gemsShown++;
            showGem();
        }
    }

    private void showGem() {
        gem = chooseGemTile();
        gemLeft = GEM_SECONDS;
        listener.onGemAppeared(gem.x(), gem.y());
    }

    /**
     * Picks a tile for the gem a little off the player's way: {@link #GEM_MIN_AHEAD}
     * to {@link #GEM_MAX_AHEAD} steps ahead (without turning back; any
     * direction while it stands) on a way that turns off at a junction at
     * least once, so reaching it is a choice; at least
     * {@link #GEM_SAFE_DISTANCE} steps from every dangerous chaser (by the
     * way and in a straight line) and
     * preferring empty tiles. Without such a tile it takes a safe tile
     * {@link #GEM_MIN_AHEAD} to {@link #GEM_MAX_AHEAD} steps ahead, then
     * any safe tile at least 4 steps away, preferring empty tiles in the
     * lower and central part of the maze, and falls back to the player's
     * start.
     */
    private GridPosition chooseGemTile() {
        int[][] fromPlayer = walkDistances(player.tile());
        int w = map.width();
        int[] ahead = new int[w * map.height()];
        boolean[] choice = new boolean[ahead.length];
        walkAheadWithChoices(player.tile(), player.direction(), ahead, choice);
        List<int[][]> chasers = new ArrayList<>();
        List<GridPosition> chaserTiles = new ArrayList<>();
        for (Enemy enemy : enemies) {
            if (enemy.isDangerous() || enemy.mode == Enemy.Mode.IN_PEN) {
                // Inside the pen the walk starts at its exit.
                boolean inPen = pen.contains(enemy.tile());
                chasers.add(walkDistances((enemy.mode == Enemy.Mode.IN_PEN || inPen)
                        && penExit != null ? penExit : enemy.tile()));
                chaserTiles.add(enemy.tile());
            }
        }
        int top = penCenter != null ? penCenter.y() : map.height() / 3;
        List<GridPosition> best = new ArrayList<>();
        int bestRank = Integer.MAX_VALUE;
        for (int y = 0; y < map.height(); y++) {
            for (int x = 0; x < map.width(); x++) {
                int d = fromPlayer[y][x];
                if (d == UNREACHABLE || d < 4 || tunnel[y][x] || !map.isWalkable(x, y)) {
                    continue;
                }
                GridPosition tile = new GridPosition(x, y);
                if (pen.contains(tile) || teleports.containsKey(tile)) {
                    continue;
                }
                boolean safe = true;
                // Also visibly apart, not just by the way around a wall.
                for (GridPosition c : chaserTiles) {
                    if (Math.abs(c.x() - x) + Math.abs(c.y() - y) < GEM_SAFE_DISTANCE) {
                        safe = false;
                        break;
                    }
                }
                for (int[][] field : chasers) {
                    if (field[y][x] < GEM_SAFE_DISTANCE) {
                        safe = false;
                        break;
                    }
                }
                if (!safe) {
                    continue;
                }
                int a = ahead[y * w + x];
                boolean inReach = a >= GEM_MIN_AHEAD && a <= GEM_MAX_AHEAD;
                // 0 = ideal: empty tiles behind a junction choice come first,
                // then other tiles ahead, then empty tiles below the pen and
                // near the middle column.
                int tier = inReach && choice[y * w + x] ? 0 : inReach ? 8 : 16;
                int rank = tier + (dots.contains(tile) || orbs.contains(tile) ? 4 : 0)
                        + (tier < 16 ? 0 : (y > top ? 0 : 2)
                                + (Math.abs(x - map.width() / 2) <= map.width() / 4 ? 0 : 1));
                if (rank < bestRank) {
                    bestRank = rank;
                    best.clear();
                }
                if (rank == bestRank) {
                    best.add(tile);
                }
            }
        }
        if (best.isEmpty()) {
            return level.playerStart();
        }
        return best.get(nextInt(best.size()));
    }

    /**
     * Breadth-first walk from the player's tile without turning back
     * first. Fills {@code distance} (by {@code y * width + x}, -1 where
     * unreached) and marks in {@code choice} the tiles whose way turns
     * off at a junction (a tile with three or more exits) at least once.
     */
    private void walkAheadWithChoices(GridPosition from, Direction direction,
                                      int[] distance, boolean[] choice) {
        int w = map.width();
        Arrays.fill(distance, -1);
        if (!map.contains(from.x(), from.y())) {
            return;
        }
        int[] heading = new int[distance.length];
        int[] queue = new int[distance.length];
        int head = 0;
        int tail = 0;
        int start = from.y() * w + from.x();
        distance[start] = 0;
        heading[start] = direction != null ? direction.ordinal() : -1;
        queue[tail++] = start;
        while (head < tail) {
            int current = queue[head++];
            int x = current % w;
            int y = current / w;
            boolean junction = exits(x, y) >= 3;
            for (int i = 0; i <= DIRECTIONS.length; i++) {
                int next;
                int nextHeading;
                if (i < DIRECTIONS.length) {
                    Direction step = DIRECTIONS[i];
                    if (current == start && direction != null && step == direction.opposite()) {
                        continue;
                    }
                    if (!map.isWalkable(x + step.dx(), y + step.dy())) {
                        continue;
                    }
                    next = (y + step.dy()) * w + x + step.dx();
                    nextHeading = i;
                } else {
                    next = teleportTo[current];
                    nextHeading = heading[current];
                    if (next < 0) {
                        continue;
                    }
                }
                if (distance[next] >= 0) {
                    continue;
                }
                distance[next] = distance[current] + 1;
                heading[next] = nextHeading;
                choice[next] = choice[current]
                        || (junction && heading[current] >= 0 && nextHeading != heading[current]);
                queue[tail++] = next;
            }
        }
    }

    /**
     * @return the points for the bonus gem in this level: 1000 up to
     *         level 3, then 200 more per level, at most {@link #GEM_MAX_POINTS}
     */
    public int gemPoints() {
        return Math.min(GEM_MAX_POINTS, 1000 + 200 * Math.max(0, difficulty.level() - 3));
    }

    private void addScore(int points) {
        score += points;
        while (score >= nextExtraLife) {
            nextExtraLife += EXTRA_LIFE_EVERY;
            if (lives < MAX_LIVES) {
                lives++;
                listener.onExtraLife();
            }
        }
    }

    private void checkTouches() {
        for (Enemy enemy : enemies) {
            float dx = enemy.x - player.x();
            float dy = enemy.y - player.y();
            float squared = dx * dx + dy * dy;
            if (enemy.isScared()) {
                if (squared > EAT_DISTANCE * EAT_DISTANCE) {
                    continue;
                }
                int points = CHAIN_POINTS[Math.min(chain, CHAIN_POINTS.length - 1)];
                chain++;
                addScore(points);
                enemy.mode = Enemy.Mode.EATEN;
                enemy.scaredLeft = 0f;
                enemy.stopCharging();
                pauseLeft = EAT_PAUSE_SECONDS;
                listener.onEnemyEaten(enemy.x, enemy.y, enemy.type(), points);
            } else if (enemy.isDangerous() && squared <= CATCH_DISTANCE * CATCH_DISTANCE) {
                setState(GameState.DYING);
                listener.onPlayerCaught(player.x(), player.y());
                return;
            }
        }
    }

    // ---------------------------------------------------------------- chasers

    private void updateWaves() {
        for (Enemy enemy : enemies) {
            if (enemy.scaredLeft > 0f) {
                enemy.scaredLeft = Math.max(0f, enemy.scaredLeft - STEP);
            }
        }
        if (anyScared()) {
            return;
        }
        waveTime += STEP;
        float scatter = difficulty.scatterSeconds(wave);
        boolean shouldScatter = scatter > 0f && waveTime < scatter;
        if (scatter > 0f && waveTime >= scatter + difficulty.chaseSeconds()) {
            wave++;
            waveTime = 0f;
            shouldScatter = difficulty.scatterSeconds(wave) > 0f;
        }
        if (shouldScatter != scattering) {
            scattering = shouldScatter;
            for (Enemy enemy : enemies) {
                if (enemy.mode == Enemy.Mode.ACTIVE && !isHuntingChaser(enemy)) {
                    enemy.reverseRequested = true;
                }
            }
        }
    }

    private boolean anyScared() {
        for (Enemy enemy : enemies) {
            if (enemy.isScared()) {
                return true;
            }
        }
        return false;
    }

    /** @return whether this chaser ignores scatter phases because few dots are left */
    private boolean isHuntingChaser(Enemy enemy) {
        return hunting && enemy.type() == EnemyType.BRUTE;
    }

    /** @return whether the chaser currently scatters to its corner */
    private boolean scatters(Enemy enemy) {
        return scattering && !isHuntingChaser(enemy);
    }

    private void moveEnemy(Enemy enemy) {
        enemy.previousX = enemy.x;
        enemy.previousY = enemy.y;
        if (enemy.windUp > 0f) {
            enemy.windUp = Math.max(0f, enemy.windUp - STEP);
        }
        if (enemy.mode == Enemy.Mode.IN_PEN) {
            enemy.releaseIn -= STEP;
            if (enemy.releaseIn <= 0f) {
                enemy.mode = Enemy.Mode.LEAVING;
                chooseNextTile(enemy, enemy.tile());
            }
            return;
        }
        if (enemy.reverseRequested) {
            enemy.reverseRequested = false;
            if (enemy.mode == Enemy.Mode.ACTIVE) {
                Direction back = enemy.direction.opposite();
                int fromX = enemy.targetTileX - enemy.direction.dx();
                int fromY = enemy.targetTileY - enemy.direction.dy();
                if (map.isWalkable(fromX, fromY)) {
                    enemy.direction = back;
                    enemy.targetTileX = fromX;
                    enemy.targetTileY = fromY;
                }
            }
        }
        float remaining = speedOf(enemy) * STEP;
        for (int guard = 0; guard < 4 && remaining > 0f; guard++) {
            float dx = enemy.targetTileX - enemy.x;
            float dy = enemy.targetTileY - enemy.y;
            float distance = Math.abs(dx) + Math.abs(dy);
            if (remaining < distance) {
                enemy.x += Math.signum(dx) * Math.min(remaining, Math.abs(dx));
                enemy.y += Math.signum(dy) * Math.min(remaining, Math.abs(dy));
                break;
            }
            enemy.x = enemy.targetTileX;
            enemy.y = enemy.targetTileY;
            remaining -= distance;
            if (!arriveAtCenter(enemy)) {
                break;
            }
        }
    }

    float speedOf(Enemy enemy) {
        switch (enemy.mode) {
            case LEAVING:
                return enemy.isScared() ? difficulty.scaredSpeed() : LEAVING_SPEED;
            case EATEN:
                return EATEN_SPEED;
            case IN_PEN:
                return 0f;
            default:
                float speed;
                if (enemy.isScared()) {
                    speed = difficulty.scaredSpeed();
                } else if (enemy.isCharging()) {
                    speed = Math.min(difficulty.enemySpeed() * difficulty.chargeFactor(),
                            DifficultySettings.PLAYER_SPEED * CHARGE_SPEED_CAP);
                } else if (isHuntingChaser(enemy)) {
                    speed = difficulty.huntingSpeed();
                } else {
                    speed = difficulty.enemySpeed();
                }
                // The player can always outrun a chaser on a straight.
                speed = Math.min(speed, DifficultySettings.PLAYER_SPEED * ENEMY_SPEED_CAP);
                GridPosition tile = enemy.tile();
                if (map.contains(tile.x(), tile.y()) && tunnel[tile.y()][tile.x()]) {
                    speed *= TUNNEL_FACTOR;
                }
                return speed;
        }
    }

    /**
     * Called when a chaser reaches a tile center: handles teleports, pen
     * entry and exit, and picks the next tile.
     *
     * @return whether the chaser keeps moving in this step
     */
    private boolean arriveAtCenter(Enemy enemy) {
        GridPosition tile = enemy.tile();
        GridPosition linked = teleports.get(tile);
        if (linked != null && map.tileAt(tile.x(), tile.y()) == TileType.TELEPORT
                && !map.isWalkable(tile.x() + enemy.direction.dx(),
                        tile.y() + enemy.direction.dy())) {
            enemy.x = linked.x();
            enemy.y = linked.y();
            enemy.previousX = enemy.x;
            enemy.previousY = enemy.y;
            tile = linked;
        }
        if (enemy.mode == Enemy.Mode.LEAVING && tile.equals(penExit)) {
            enemy.mode = Enemy.Mode.ACTIVE;
            enemy.direction = nextInt(2) == 0 ? Direction.LEFT : Direction.RIGHT;
        } else if (enemy.mode == Enemy.Mode.EATEN && tile.equals(penCenter)) {
            enemy.mode = Enemy.Mode.IN_PEN;
            enemy.releaseIn = PEN_REST_SECONDS;
            enemy.scaredLeft = 0f;
            return false;
        } else if (enemy.mode == Enemy.Mode.EATEN && penCenter == null) {
            enemy.mode = Enemy.Mode.ACTIVE;
        }
        chooseNextTile(enemy, tile);
        return true;
    }

    private void chooseNextTile(Enemy enemy, GridPosition tile) {
        List<Direction> options = new ArrayList<>(4);
        for (Direction direction : DECISION_ORDER) {
            if (enemy.direction != null && direction == enemy.direction.opposite()
                    && enemy.mode == Enemy.Mode.ACTIVE) {
                continue;
            }
            if (canEnter(enemy, tile.x() + direction.dx(), tile.y() + direction.dy())) {
                options.add(direction);
            }
        }
        if (options.isEmpty()) {
            Direction back = enemy.direction != null ? enemy.direction.opposite() : Direction.UP;
            if (canEnter(enemy, tile.x() + back.dx(), tile.y() + back.dy())) {
                options.add(back);
            } else {
                return;
            }
        }
        Direction chosen;
        enemy.cuttingOff = false;
        if (enemy.mode == Enemy.Mode.LEAVING) {
            chosen = byDistanceField(options, tile, distanceToExit);
        } else if (enemy.mode == Enemy.Mode.EATEN) {
            chosen = byDistanceField(options, tile, distanceToPen);
        } else if (enemy.isScared()) {
            chosen = options.get(nextInt(options.size()));
        } else if (!scatters(enemy) && stillTime > STALL_SECONDS) {
            // A player waiting in a pocket is found by everyone.
            enemy.stopCharging();
            chosen = byPath(options, tile);
        } else if (enemy.type() == EnemyType.DRIFTER) {
            Direction toPlayer = scatters(enemy) ? null : directionToSeenPlayer(tile);
            if (toPlayer != null && options.contains(toPlayer)) {
                // Charges only at a player ahead, never at one behind its back.
                if (!enemy.charging) {
                    enemy.charging = true;
                    enemy.windUp = difficulty.chargeWindUp();
                }
                chosen = toPlayer;
            } else {
                enemy.stopCharging();
                chosen = options.get(nextInt(options.size()));
            }
        } else if (enemy.type() == EnemyType.BRUTE && !scatters(enemy)) {
            chosen = byPath(options, tile);
        } else if (enemy.type() == EnemyType.DART && !scatters(enemy)) {
            GridPosition playerTile = player.tile();
            GridPosition ahead = junctionAhead(playerTile, player.direction());
            int[][] field = playerField();
            int near = map.contains(tile.x(), tile.y()) ? field[tile.y()][tile.x()] : UNREACHABLE;
            if (near <= DART_DIRECT_RANGE || ahead.equals(playerTile)) {
                // Close by (or nothing to cut off): straight at the player.
                chosen = byPath(options, tile);
            } else {
                enemy.cuttingOff = true;
                chosen = byTarget(options, tile, ahead.x(), ahead.y());
            }
        } else {
            float[] target = targetOf(enemy);
            chosen = byTarget(options, tile, target[0], target[1]);
        }
        enemy.direction = chosen;
        enemy.targetTileX = tile.x() + chosen.dx();
        enemy.targetTileY = tile.y() + chosen.dy();
    }

    private boolean canEnter(Enemy enemy, int x, int y) {
        if (enemy.mode == Enemy.Mode.ACTIVE) {
            return map.isWalkable(x, y);
        }
        return map.isPassableForEnemy(x, y);
    }

    private Direction byDistanceField(List<Direction> options, GridPosition tile, int[][] field) {
        Direction best = options.get(0);
        int bestDistance = UNREACHABLE;
        if (field == null) {
            return best;
        }
        for (Direction direction : options) {
            int d = field[tile.y() + direction.dy()][tile.x() + direction.dx()];
            if (d < bestDistance) {
                bestDistance = d;
                best = direction;
            }
        }
        return best;
    }

    private static Direction byTarget(List<Direction> options, GridPosition tile,
                                      float targetX, float targetY) {
        Direction best = options.get(0);
        float bestDistance = Float.MAX_VALUE;
        for (Direction direction : options) {
            float dx = tile.x() + direction.dx() - targetX;
            float dy = tile.y() + direction.dy() - targetY;
            float d = dx * dx + dy * dy;
            if (d < bestDistance - 1e-4f) {
                bestDistance = d;
                best = direction;
            }
        }
        return best;
    }

    /** @return the tile the chaser aims for in its current phase */
    private float[] targetOf(Enemy enemy) {
        if (scatters(enemy)) {
            return new float[] {enemy.type().scatterTargetX(map.width()),
                enemy.type().scatterTargetY(map.height())};
        }
        GridPosition playerTile = player.tile();
        switch (enemy.type()) {
            case PINCER: {
                Enemy partner = nearestOtherHunter(enemy, playerTile);
                if (partner == null) {
                    return new float[] {playerTile.x(), playerTile.y()};
                }
                return new float[] {2f * playerTile.x() - partner.x,
                    2f * playerTile.y() - partner.y};
            }
            default:
                return new float[] {playerTile.x(), playerTile.y()};
        }
    }

    /**
     * @return the first junction (or wall) along the given direction, at
     *         most {@link DifficultySettings#dartLookAhead()} tiles ahead
     */
    private GridPosition junctionAhead(GridPosition from, Direction direction) {
        if (direction == null) {
            return from;
        }
        int x = from.x();
        int y = from.y();
        for (int i = 0, n = difficulty.dartLookAhead(); i < n; i++) {
            if (!map.isWalkable(x + direction.dx(), y + direction.dy())) {
                break;
            }
            x += direction.dx();
            y += direction.dy();
            if (exits(x, y) >= 3) {
                break;
            }
        }
        return new GridPosition(x, y);
    }

    private int exits(int x, int y) {
        int count = 0;
        for (Direction direction : DIRECTIONS) {
            if (map.isWalkable(x + direction.dx(), y + direction.dy())) {
                count++;
            }
        }
        return count;
    }

    private Enemy nearestOtherHunter(Enemy self, GridPosition playerTile) {
        Enemy best = null;
        float bestDistance = Float.MAX_VALUE;
        for (Enemy other : enemies) {
            if (other == self || other.mode != Enemy.Mode.ACTIVE || other.isScared()) {
                continue;
            }
            float dx = other.x - playerTile.x();
            float dy = other.y - playerTile.y();
            float d = dx * dx + dy * dy;
            if (d < bestDistance) {
                bestDistance = d;
                best = other;
            }
        }
        return best;
    }

    /**
     * @return the direction in which the player is seen in a straight,
     *         open line from the tile, close enough, or null
     */
    private Direction directionToSeenPlayer(GridPosition from) {
        GridPosition target = player.tile();
        if (from.equals(target) || (from.x() != target.x() && from.y() != target.y())) {
            return null;
        }
        int dx = Integer.signum(target.x() - from.x());
        int dy = Integer.signum(target.y() - from.y());
        int length = Math.abs(target.x() - from.x()) + Math.abs(target.y() - from.y());
        if (length > difficulty.chargeSight()) {
            return null;
        }
        for (int i = 1; i < length; i++) {
            if (!map.isWalkable(from.x() + dx * i, from.y() + dy * i)) {
                return null;
            }
        }
        for (Direction direction : Direction.values()) {
            if (direction.dx() == dx && direction.dy() == dy) {
                return direction;
            }
        }
        return null;
    }

    /** @return the option with the shortest walk to the player's tile */
    private Direction byPath(List<Direction> options, GridPosition tile) {
        int[][] field = playerField();
        Direction best = options.get(0);
        int bestDistance = UNREACHABLE;
        for (Direction direction : options) {
            int x = tile.x() + direction.dx();
            int y = tile.y() + direction.dy();
            int d = map.contains(x, y) ? field[y][x] : UNREACHABLE;
            if (d < bestDistance) {
                bestDistance = d;
                best = direction;
            }
        }
        if (bestDistance == UNREACHABLE) {
            float[] target = {player.tile().x(), player.tile().y()};
            return byTarget(options, tile, target[0], target[1]);
        }
        return best;
    }

    /** @return walking distances to the player's tile, cached while the player stays on it */
    private int[][] playerField() {
        GridPosition tile = player.tile();
        if (playerField == null || !tile.equals(playerFieldTile)) {
            playerField = walkDistances(tile);
            playerFieldTile = tile;
        }
        return playerField;
    }

    /** Breadth-first walking distances (no gate, tunnels included) from the given tile. */
    private int[][] walkDistances(GridPosition from) {
        int w = map.width();
        int[][] field = new int[map.height()][w];
        for (int[] row : field) {
            Arrays.fill(row, UNREACHABLE);
        }
        if (!map.contains(from.x(), from.y())) {
            return field;
        }
        if (bfsQueue == null) {
            bfsQueue = new int[w * map.height()];
        }
        int[] queue = bfsQueue;
        int head = 0;
        int tail = 0;
        field[from.y()][from.x()] = 0;
        queue[tail++] = from.y() * w + from.x();
        while (head < tail) {
            int current = queue[head++];
            int x = current % w;
            int y = current / w;
            int next = field[y][x] + 1;
            for (Direction direction : DIRECTIONS) {
                int nx = x + direction.dx();
                int ny = y + direction.dy();
                if (map.isWalkable(nx, ny) && field[ny][nx] > next) {
                    field[ny][nx] = next;
                    queue[tail++] = ny * w + nx;
                }
            }
            int linked = teleportTo[current];
            if (linked >= 0 && field[linked / w][linked % w] > next) {
                field[linked / w][linked % w] = next;
                queue[tail++] = linked;
            }
        }
        return field;
    }

    // ---------------------------------------------------------------- level analysis

    /**
     * Adds start tiles inside the pen until there are {@code wanted}
     * starts, for a roster bigger than the maze's own starts. The
     * spots mirror those the maze generator uses for starts 3 and 4.
     * Without a pen the extra chasers share the maze's starts.
     */
    private void addPenStarts(List<GridPosition> starts, int wanted) {
        if (starts.size() >= wanted || starts.isEmpty()) {
            return;
        }
        List<GridPosition> free = new ArrayList<>();
        if (penCenter != null && !pen.isEmpty()) {
            int[][] preferred = {{2, 0}, {0, 0}, {-2, 0}, {1, 0}, {-1, 0}};
            for (int[] offset : preferred) {
                GridPosition spot = new GridPosition(penCenter.x() + offset[0],
                        penCenter.y() + offset[1]);
                if (pen.contains(spot) && !starts.contains(spot) && !free.contains(spot)) {
                    free.add(spot);
                }
            }
            List<GridPosition> rest = new ArrayList<>(pen);
            rest.sort((a, b) -> {
                int da = Math.abs(a.x() - penCenter.x()) + Math.abs(a.y() - penCenter.y());
                int db = Math.abs(b.x() - penCenter.x()) + Math.abs(b.y() - penCenter.y());
                return da != db ? Integer.compare(da, db)
                        : a.y() != b.y() ? Integer.compare(a.y(), b.y())
                        : Integer.compare(a.x(), b.x());
            });
            for (GridPosition spot : rest) {
                if (!starts.contains(spot) && !free.contains(spot)) {
                    free.add(spot);
                }
            }
        }
        int original = starts.size();
        for (int i = 0; starts.size() < wanted; i++) {
            starts.add(i < free.size() ? free.get(i) : starts.get(i % original));
        }
    }

    private GridPosition findGate() {
        for (int y = 0; y < map.height(); y++) {
            for (int x = 0; x < map.width(); x++) {
                if (map.tileAt(x, y) == TileType.GATE) {
                    return new GridPosition(x, y);
                }
            }
        }
        return null;
    }

    /** Collects the floor tiles reachable from the pen center without passing the gate. */
    private void collectPen(GridPosition center) {
        ArrayDeque<GridPosition> queue = new ArrayDeque<>();
        if (!map.isWalkable(center.x(), center.y())) {
            return;
        }
        queue.add(center);
        pen.add(center);
        while (!queue.isEmpty()) {
            GridPosition tile = queue.remove();
            for (Direction direction : Direction.values()) {
                GridPosition next = new GridPosition(tile.x() + direction.dx(),
                        tile.y() + direction.dy());
                if (map.isWalkable(next.x(), next.y()) && pen.add(next)) {
                    queue.add(next);
                }
            }
            if (pen.size() > 40) {
                // Not a closed pen: the gate leads into the open maze.
                pen.clear();
                return;
            }
        }
    }

    /** Breadth-first distances for chasers (gate included) to the given tile. */
    private int[][] distances(GridPosition target) {
        int[][] field = new int[map.height()][map.width()];
        for (int[] row : field) {
            Arrays.fill(row, UNREACHABLE);
        }
        ArrayDeque<GridPosition> queue = new ArrayDeque<>();
        field[target.y()][target.x()] = 0;
        queue.add(target);
        while (!queue.isEmpty()) {
            GridPosition tile = queue.remove();
            int next = field[tile.y()][tile.x()] + 1;
            List<GridPosition> neighbours = new ArrayList<>(5);
            for (Direction direction : Direction.values()) {
                neighbours.add(new GridPosition(tile.x() + direction.dx(),
                        tile.y() + direction.dy()));
            }
            GridPosition linked = teleports.get(tile);
            if (linked != null) {
                neighbours.add(linked);
            }
            for (GridPosition n : neighbours) {
                if (map.isPassableForEnemy(n.x(), n.y()) && field[n.y()][n.x()] > next) {
                    field[n.y()][n.x()] = next;
                    queue.add(n);
                }
            }
        }
        return field;
    }

    private boolean[][] findTunnels() {
        boolean[][] result = new boolean[map.height()][map.width()];
        for (GridPosition end : teleports.keySet()) {
            for (Direction direction : Direction.values()) {
                int x = end.x();
                int y = end.y();
                for (int i = 0; i < 4 && map.isWalkable(x, y); i++) {
                    result[y][x] = true;
                    x += direction.dx();
                    y += direction.dy();
                    if (exits(x, y) > 2) {
                        break;
                    }
                }
            }
        }
        return result;
    }

    // ---------------------------------------------------------------- read access

    public GameState state() {
        return state;
    }

    /** @return seconds spent in the current state */
    public float stateTime() {
        return stateTime;
    }

    /** @return seconds of simulated time, for animations */
    public float clock() {
        return clock;
    }

    /** @return progress into the next fixed step (0..1), for smooth rendering */
    public float alpha() {
        return accumulator / STEP;
    }

    public Level level() {
        return level;
    }

    public DifficultySettings difficulty() {
        return difficulty;
    }

    public Player player() {
        return player;
    }

    public List<Enemy> enemies() {
        return Collections.unmodifiableList(enemies);
    }

    public Set<GridPosition> dots() {
        return Collections.unmodifiableSet(dots);
    }

    public Set<GridPosition> orbs() {
        return Collections.unmodifiableSet(orbs);
    }

    public int totalDots() {
        return totalDots;
    }

    /** @return the bonus gem's tile, or null if none is shown */
    public GridPosition gem() {
        return gem;
    }

    public float gemLeft() {
        return gemLeft;
    }

    /**
     * @return how many different gems appeared in this level so far; a gem
     *         shown again after a lost life does not count again
     */
    public int gemsShown() {
        return gemsShown;
    }

    /** @return how many gems the player ate in this level */
    public int gemsEaten() {
        return gemsEaten;
    }

    public int lives() {
        return lives;
    }

    public int score() {
        return score;
    }

    public int flowLevel() {
        return flowLevel;
    }

    /** @return progress towards the next flow level (0..1), 1 at the top level */
    public float flowProgress() {
        if (flowLevel >= MAX_FLOW) {
            return 1f;
        }
        return (flowStreak % DOTS_PER_FLOW_LEVEL) / (float) DOTS_PER_FLOW_LEVEL;
    }

    /** @return whether the chasers are scattering to their corners */
    public boolean isScattering() {
        return scattering;
    }

    /** @return the number of dots still to eat */
    public int dotsLeft() {
        return dots.size();
    }

    /**
     * @return whether few dots are left ({@link #HUNTING_DOTS} or less) and
     *         the {@link EnemyType#BRUTE} hunts without scattering, faster;
     *         after a lost life only once {@link #HUNT_DELAY_AFTER_DEATH}
     *         seconds of play have passed
     */
    public boolean isHunting() {
        return hunting;
    }

    /**
     * @return the dot with the shortest walk from the player (tunnels
     *         included), or null if no dot is left or none is reachable;
     *         meant for a pointer to the last dots
     */
    public GridPosition nearestDot() {
        if (dots.isEmpty()) {
            return null;
        }
        int[][] field = playerField();
        GridPosition best = null;
        int bestDistance = UNREACHABLE;
        for (GridPosition dot : dots) {
            int d = field[dot.y()][dot.x()];
            if (d < bestDistance || (d == bestDistance && best != null
                    && (dot.y() < best.y() || (dot.y() == best.y() && dot.x() < best.x())))) {
                bestDistance = d;
                best = dot;
            }
        }
        return bestDistance == UNREACHABLE ? null : best;
    }

    /**
     * @return the first step of the shortest walk (tunnels included) from
     *         the player's tile to the nearest dot, or null if no dot is
     *         left, none is reachable or the player stands on it; lets a
     *         pointer follow the corridors
     */
    public Direction directionToNearestDot() {
        GridPosition tile = player.tile();
        if (dotDirectionCount == dots.size() && tile.equals(dotDirectionTile)) {
            return dotDirection;
        }
        dotDirectionTile = tile;
        dotDirectionCount = dots.size();
        dotDirection = null;
        GridPosition dot = nearestDot();
        if (dot == null || dot.equals(tile) || !map.contains(tile.x(), tile.y())) {
            return null;
        }
        int[][] toDot = walkDistances(dot);
        int best = toDot[tile.y()][tile.x()];
        GridPosition linked = teleports.get(tile);
        for (Direction direction : DECISION_ORDER) {
            int x = tile.x() + direction.dx();
            int y = tile.y() + direction.dy();
            int d;
            if (map.isWalkable(x, y)) {
                d = toDot[y][x];
            } else if (linked != null && !map.contains(x, y)) {
                // Off the border of a tunnel end: through the tunnel.
                d = toDot[linked.y()][linked.x()];
            } else {
                continue;
            }
            if (d < best) {
                best = d;
                dotDirection = direction;
            }
        }
        return dotDirection;
    }

    /**
     * @return the fraction (0..1) of the flow window still left before the
     *         next flow level is lost, 0 while there is no flow streak;
     *         meant for a draining ring
     */
    public float flowWindowLeft() {
        if (flowStreak == 0) {
            return 0f;
        }
        return Math.max(0f, 1f - sinceDot / FLOW_WINDOW);
    }

    /**
     * @return the length of the current countdown: {@link #READY_SECONDS}
     *         at the start of a level, {@link #READY_AFTER_DEATH_SECONDS}
     *         after a lost life
     */
    public float readySeconds() {
        return readySeconds;
    }

    /**
     * @return the player's speed factor right now (1 = base speed): the
     *         flow bonus, fading out after a lost level, and at least the
     *         bonus of {@link #ENDGAME_FLOW_SPEED} in the endgame
     */
    public float flowSpeedFactor() {
        float levels = isEndgame() ? Math.max(ENDGAME_FLOW_SPEED, flowSpeedLevel) : flowSpeedLevel;
        return 1f + FLOW_SPEED_BONUS * levels;
    }

    private float playerSpeed() {
        return DifficultySettings.PLAYER_SPEED * flowSpeedFactor();
    }

    /** @return how long an orb eaten right now would scare the chasers, flow bonus included */
    public float scaredSecondsForOrb() {
        return scaredSecondsNow();
    }

    /** @return whether the game halts briefly after a chaser was eaten */
    public boolean isEatPause() {
        return pauseLeft > 0f;
    }

    /** @return 1 for the first try at this level, 2 after the first lost life, ... */
    public int round() {
        return round;
    }

    /**
     * @return the tile on which short messages ("LOS!") are centered: just
     *         below the pen, or the player's start without a pen
     */
    public GridPosition messageTile() {
        if (penCenter == null) {
            return level.playerStart();
        }
        return new GridPosition(penCenter.x(), penCenter.y() + 2);
    }

    /** @return the pen's tiles (empty if the level has no pen) */
    public Set<GridPosition> pen() {
        return Collections.unmodifiableSet(pen);
    }
}
