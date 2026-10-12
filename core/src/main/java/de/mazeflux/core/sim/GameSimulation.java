package de.mazeflux.core.sim;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import de.mazeflux.core.level.GridPosition;
import de.mazeflux.core.level.Level;
import de.mazeflux.core.level.TileMap;

/**
 * Deterministic game simulation running on a fixed timestep. Render
 * frame times are fed into {@link #advance(float)}, which internally
 * executes whole fixed steps so that movement, collisions and (later)
 * enemy decisions behave identically at any render framerate.
 *
 * Session 3 adds the central game state machine (see {@link GameState}),
 * collectibles, the score, lives and level completion. While the game
 * is not {@link GameState#RUNNING} the simulation is fully halted: no
 * steps are executed and no frame time is accumulated.
 *
 * Session 4 adds enemies (see {@link EnemyActor}): a global
 * SCATTER/CHASE schedule, vulnerability after energy items, defeat
 * points and the collision rules between player and enemies. All
 * enemy randomness comes from a single injectable seed, keeping the
 * whole simulation deterministic.
 *
 * Session 5 adds per-level balancing via {@link DifficultySettings},
 * teleport travel for the player, an extra life at fixed score
 * thresholds and carrying score and lives over into the next level.
 *
 * Every level and every life after a lost one begins with a short
 * {@link GameState#READY} countdown, so enemies spawning close to the
 * player can no longer cost several lives in a row before the player
 * is able to react.
 */
public final class GameSimulation {

    /** Length of one fixed simulation step in seconds. */
    public static final float STEP_SECONDS = 1f / 60f;

    /** Points awarded for a normal collectible. */
    public static final int COLLECTIBLE_POINTS = 10;

    /** Points awarded for an energy item. */
    public static final int ENERGY_POINTS = 50;

    /** Number of lives at the start of a game. */
    public static final int STARTING_LIVES = 3;

    /** Points awarded for defeating a vulnerable enemy. */
    public static final int ENEMY_POINTS = 200;

    /** An extra life is awarded whenever the score crosses a multiple of this. */
    public static final int EXTRA_LIFE_POINTS = 2000;

    /** Upper bound for the number of lives. */
    public static final int MAX_LIVES = 5;

    /** Duration of a SCATTER phase in seconds. */
    public static final float SCATTER_SECONDS = 7f;

    /** Duration of a CHASE phase in seconds. */
    public static final float CHASE_SECONDS = 20f;

    /** Player and enemy collide when their centers are closer than this. */
    public static final float COLLISION_DISTANCE = 0.5f;

    /** Length of the READY countdown at level start and after a lost life. */
    public static final float READY_SECONDS = 2f;

    /** Upper bound for a single frame delta to avoid huge catch-up bursts. */
    private static final float MAX_FRAME_SECONDS = 0.25f;

    private final TileMap tileMap;
    private final GridPosition playerStart;
    private final Set<GridPosition> remainingCollectibles;
    private final Set<GridPosition> remainingEnergyItems;
    private final Map<GridPosition, GridPosition> teleportLinks;
    private final DifficultySettings settings;
    private final List<EnemyActor> enemies = new ArrayList<>();

    private PlayerActor player;
    private EnemyState globalMode = EnemyState.SCATTER;
    private float modeTimer;
    private GameState state = GameState.READY;
    private GameState stateBeforePause;
    private float readyTimer = READY_SECONDS;
    private int score;
    private int lives;
    private int nextExtraLifeScore;
    private GridPosition lastPlayerPortal;
    private float accumulator;
    private GameEventListener eventListener = new GameEventListener() {
    };

    public GameSimulation(Level level) {
        this(level, 0L);
    }

    /**
     * Creates a simulation for the given level. The seed drives all
     * enemy randomness (currently only the wanderer's target choice);
     * equal seeds yield identical runs for identical inputs.
     */
    public GameSimulation(Level level, long seed) {
        this(level, seed, DifficultySettings.defaults(),
                STARTING_LIVES, 0);
    }

    /**
     * Creates a simulation for the given level with explicit balancing
     * parameters and initial lives and score, so that both carry over
     * from one level into the next.
     */
    public GameSimulation(Level level, long seed, DifficultySettings settings,
                          int lives, int score) {
        this(level.tileMap(), level.playerStart(), level.collectibles(),
                level.energyItems(), level.teleportLinks(), settings);
        this.lives = Math.max(1, Math.min(MAX_LIVES, lives));
        this.score = Math.max(0, score);
        this.nextExtraLifeScore =
                (this.score / EXTRA_LIFE_POINTS + 1) * EXTRA_LIFE_POINTS;
        Random random = new Random(seed);
        EnemyType[] types = EnemyType.values();
        List<GridPosition> starts = level.enemyStarts();
        for (int i = 0; i < starts.size(); i++) {
            enemies.add(new EnemyActor(types[i % types.length], starts.get(i),
                    scatterCorner(i), random, globalMode, settings));
        }
    }

    /**
     * Creates a sandbox simulation without any collectibles, mainly
     * for movement tests. Such a simulation never reaches
     * {@link GameState#LEVEL_COMPLETE}.
     */
    public GameSimulation(TileMap tileMap, GridPosition playerStart) {
        this(tileMap, playerStart, Collections.emptySet(), Collections.emptySet());
    }

    public GameSimulation(TileMap tileMap, GridPosition playerStart,
                          Set<GridPosition> collectibles, Set<GridPosition> energyItems) {
        this(tileMap, playerStart, collectibles, energyItems,
                Collections.emptyMap(), DifficultySettings.defaults());
    }

    private GameSimulation(TileMap tileMap, GridPosition playerStart,
                           Set<GridPosition> collectibles, Set<GridPosition> energyItems,
                           Map<GridPosition, GridPosition> teleportLinks,
                           DifficultySettings settings) {
        this.tileMap = tileMap;
        this.playerStart = playerStart;
        this.remainingCollectibles = new HashSet<>(collectibles);
        this.remainingEnergyItems = new HashSet<>(energyItems);
        this.teleportLinks = teleportLinks;
        this.settings = settings;
        this.modeTimer = settings.scatterSeconds();
        this.lives = STARTING_LIVES;
        this.nextExtraLifeScore = EXTRA_LIFE_POINTS;
        this.player = new PlayerActor(playerStart);
    }

    public PlayerActor player() {
        return player;
    }

    /** @return all enemies of this simulation, ordered by their level digit */
    public List<EnemyActor> enemies() {
        return Collections.unmodifiableList(enemies);
    }

    /** @return the current global enemy mode (SCATTER or CHASE) */
    public EnemyState globalMode() {
        return globalMode;
    }

    public GameState state() {
        return state;
    }

    /** Registers the listener that receives gameplay events (never null). */
    public void setEventListener(GameEventListener listener) {
        this.eventListener = listener != null ? listener : new GameEventListener() {
        };
    }

    public int score() {
        return score;
    }

    public int lives() {
        return lives;
    }

    /** @return the normal collectibles that have not been collected yet */
    public Set<GridPosition> remainingCollectibles() {
        return Collections.unmodifiableSet(remainingCollectibles);
    }

    /** @return the energy items that have not been collected yet */
    public Set<GridPosition> remainingEnergyItems() {
        return Collections.unmodifiableSet(remainingEnergyItems);
    }

    /** @return remaining seconds of the READY countdown, or 0 outside of it */
    public float readySecondsLeft() {
        return state == GameState.READY ? Math.max(readyTimer, 0f) : 0f;
    }

    /**
     * @return how far the render time has progressed into the next
     *         fixed step (0..1), used to interpolate actor positions
     *         between the last two simulation steps
     */
    public float interpolationAlpha() {
        return accumulator / STEP_SECONDS;
    }

    /**
     * Forwards a direction wish from the platform input to the player.
     * Accepted while running and during the READY countdown.
     */
    public void requestDirection(Direction direction) {
        if (state.isActive()) {
            player.requestDirection(direction);
        }
    }

    /** Halts the simulation. Only possible while running or ready. */
    public void pause() {
        if (state.isActive()) {
            stateBeforePause = state;
            state = GameState.PAUSED;
        }
    }

    /**
     * Continues a paused simulation in the state it was paused in.
     * The accumulator is kept frozen during the pause (it always holds
     * less than one step), so there is neither a catch-up burst nor a
     * jump of the interpolated positions.
     */
    public void resume() {
        if (state == GameState.PAUSED) {
            state = stateBeforePause;
        }
    }

    /** Switches between {@code RUNNING} and {@code PAUSED}. */
    public void togglePause() {
        if (state == GameState.PAUSED) {
            resume();
        } else {
            pause();
        }
    }

    /**
     * Removes one life, e.g. after an enemy contact. The player and
     * all enemies are reset to their start tiles; when the last life
     * is lost the game ends.
     */
    public void loseLife() {
        if (state.isTerminal()) {
            return;
        }
        lives--;
        eventListener.onPlayerHit();
        if (lives <= 0) {
            lives = 0;
            state = GameState.GAME_OVER;
            eventListener.onGameOver();
        } else {
            player = new PlayerActor(playerStart);
            // Like a fresh start, the next life begins with a SCATTER
            // phase; continuing an interrupted CHASE phase would let
            // the enemies hunt the respawned player right away.
            globalMode = EnemyState.SCATTER;
            modeTimer = settings.scatterSeconds();
            for (EnemyActor enemy : enemies) {
                enemy.resetToStart(globalMode);
            }
            state = GameState.READY;
            readyTimer = READY_SECONDS;
        }
    }

    /**
     * Consumes the given render frame time and executes as many whole
     * fixed simulation steps as fit into it. Leftover time is carried
     * over to the next call. While the game is paused or finished, no
     * time is accumulated at all.
     */
    public void advance(float deltaSeconds) {
        if (!state.isActive()) {
            return;
        }
        accumulator += Math.min(deltaSeconds, MAX_FRAME_SECONDS);
        while (accumulator >= STEP_SECONDS && state.isActive()) {
            step();
            accumulator -= STEP_SECONDS;
        }
    }

    /**
     * Executes exactly one fixed simulation step. During the READY
     * countdown the step only advances the countdown; it is a no-op
     * while paused or finished.
     */
    public void step() {
        if (state == GameState.READY) {
            readyTimer -= STEP_SECONDS;
            if (readyTimer <= 1e-4f) {
                readyTimer = 0f;
                state = GameState.RUNNING;
            }
            return;
        }
        if (state != GameState.RUNNING) {
            return;
        }
        Direction travelDirection = player.currentDirection();
        player.step(tileMap, STEP_SECONDS);
        collectAt(player.tile());
        if (state != GameState.RUNNING) {
            return;
        }
        applyPlayerTeleport(travelDirection);
        advanceGlobalMode();
        stepEnemies();
        handleCollisions();
    }

    /**
     * Moves the player through a teleport once it rests on a teleport
     * tile center. The direction the player travelled in before the
     * jump is re-requested so movement continues on the other side.
     * The destination portal stays inactive until the player leaves it,
     * preventing an immediate jump back.
     */
    private void applyPlayerTeleport(Direction travelDirection) {
        GridPosition tile = player.tile();
        GridPosition destination = teleportLinks.get(tile);
        if (destination == null) {
            lastPlayerPortal = null;
            return;
        }
        if (tile.equals(lastPlayerPortal) || !player.atTileCenter()) {
            return;
        }
        player.teleportTo(destination);
        lastPlayerPortal = destination;
        if (travelDirection != null) {
            player.requestDirection(travelDirection);
        }
    }

    private void advanceGlobalMode() {
        modeTimer -= STEP_SECONDS;
        if (modeTimer <= 0f) {
            globalMode = globalMode == EnemyState.SCATTER
                    ? EnemyState.CHASE : EnemyState.SCATTER;
            modeTimer = globalMode == EnemyState.SCATTER
                    ? settings.scatterSeconds() : settings.chaseSeconds();
            for (EnemyActor enemy : enemies) {
                enemy.applyMode(globalMode);
            }
        }
    }

    private void stepEnemies() {
        GridPosition playerTile = player.tile();
        GridPosition referenceTile = enemies.isEmpty()
                ? playerTile : enemies.get(0).tile();
        for (EnemyActor enemy : enemies) {
            enemy.step(tileMap, STEP_SECONDS, globalMode,
                    playerTile, player.currentDirection(), referenceTile);
        }
    }

    private void handleCollisions() {
        for (EnemyActor enemy : enemies) {
            float dx = enemy.x() - player.x();
            float dy = enemy.y() - player.y();
            if (dx * dx + dy * dy >= COLLISION_DISTANCE * COLLISION_DISTANCE) {
                continue;
            }
            if (enemy.state() == EnemyState.VULNERABLE) {
                enemy.defeat();
                awardPoints(ENEMY_POINTS);
                eventListener.onEnemyDefeated();
            } else if (enemy.state().isDangerous()) {
                loseLife();
                return;
            }
        }
    }

    private void collectAt(GridPosition tile) {
        if (remainingCollectibles.remove(tile)) {
            awardPoints(COLLECTIBLE_POINTS);
            eventListener.onCollectiblePicked();
            if (remainingCollectibles.isEmpty()) {
                state = GameState.LEVEL_COMPLETE;
                eventListener.onLevelComplete();
            }
        }
        if (remainingEnergyItems.remove(tile)) {
            awardPoints(ENERGY_POINTS);
            eventListener.onEnergyPicked();
            for (EnemyActor enemy : enemies) {
                enemy.makeVulnerable();
            }
        }
    }

    /**
     * Adds points to the score and grants one extra life (up to
     * {@link #MAX_LIVES}) whenever the score crosses a multiple of
     * {@link #EXTRA_LIFE_POINTS}.
     */
    private void awardPoints(int points) {
        score += points;
        while (score >= nextExtraLifeScore) {
            nextExtraLifeScore += EXTRA_LIFE_POINTS;
            if (lives < MAX_LIVES) {
                lives++;
            }
        }
    }

    /**
     * Home corner for the enemy with the given index during SCATTER:
     * the walkable tile closest to one of the four map corners
     * (top-right, top-left, bottom-right, bottom-left).
     */
    private GridPosition scatterCorner(int index) {
        int[][] corners = {
                {tileMap.width() - 1, 0},
                {0, 0},
                {tileMap.width() - 1, tileMap.height() - 1},
                {0, tileMap.height() - 1}};
        int[] corner = corners[index % corners.length];
        GridPosition best = playerStart;
        int bestDistance = Integer.MAX_VALUE;
        for (int y = 0; y < tileMap.height(); y++) {
            for (int x = 0; x < tileMap.width(); x++) {
                if (!tileMap.isWalkable(x, y)) {
                    continue;
                }
                int distance = Math.abs(x - corner[0]) + Math.abs(y - corner[1]);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = new GridPosition(x, y);
                }
            }
        }
        return best;
    }
}
