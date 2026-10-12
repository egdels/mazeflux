package de.mazeflux.core.sim;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import de.mazeflux.core.level.GridPosition;
import de.mazeflux.core.level.Level;
import de.mazeflux.core.level.TileMap;

/**
 * Test player used to judge level difficulty. At every tile center it
 * plays each possible direction ahead on copies of the simulation
 * (several randomized rollouts per direction) and takes the direction
 * with the best outcome: survival first, then collected points,
 * nearness of remaining items and distance to enemies.
 *
 * The lookahead horizon models the player's skill: how far ahead the
 * enemies' movement is read. Two human-like imperfections make runs
 * independent of each other (most enemies move without randomness, so
 * a perfectly repeatable player would replay the same run): a random
 * delay before the player starts moving, and occasional decisions for
 * the second-best direction as long as that is not certainly fatal. Unlike the {@link AutoPilot}, whose
 * results hardly react to enemy speed, this player's win rate drops
 * with harder settings, which makes it suitable for measuring the
 * difficulty curve.
 */
final class LookaheadPlayer {

    private final TileMap map;
    private final int horizonSteps;
    private final int rollouts;
    private final Random random;
    private int startDelay;

    /** Probability of taking the second-best (non-fatal) direction at a decision. */
    static final double MISTAKE_RATE = 0.1;

    /** Longest random delay before the player starts moving, in steps. */
    static final int MAX_START_DELAY = 90;

    /** Rollout scores below this mean the rollout ended with a lost life. */
    private static final double FATAL = -50_000;

    /**
     * @param horizonSteps lookahead in fixed simulation steps (60 per second)
     * @param rollouts     randomized rollouts per candidate direction
     * @param seed         seed of the rollout randomness
     */
    LookaheadPlayer(Level level, int horizonSteps, int rollouts, long seed) {
        this.map = level.tileMap();
        this.horizonSteps = horizonSteps;
        this.rollouts = rollouts;
        this.random = new Random(seed);
        this.startDelay = random.nextInt(MAX_START_DELAY + 1);
    }

    /** Feeds the next direction wish; call once before every simulation step. */
    void steer(GameSimulation simulation) {
        if (!simulation.state().isActive()) {
            return;
        }
        if (simulation.state() == GameState.RUNNING && startDelay > 0) {
            startDelay--;
            return;
        }
        PlayerActor player = simulation.player();
        if (simulation.state() == GameState.RUNNING && player.currentDirection() != null
                && !player.atTileCenter()) {
            return;
        }
        GridPosition tile = player.tile();
        Direction best = null;
        Direction second = null;
        double bestScore = -Double.MAX_VALUE;
        double secondScore = -Double.MAX_VALUE;
        for (Direction direction : Direction.values()) {
            if (!map.isWalkable(tile.x() + direction.dx(), tile.y() + direction.dy())) {
                continue;
            }
            double score = -Double.MAX_VALUE;
            for (int i = 0; i < rollouts; i++) {
                score = Math.max(score, rollout(simulation, direction));
            }
            if (direction == player.currentDirection()) {
                score += 0.5; // keep the course on ties
            }
            if (score > bestScore) {
                second = best;
                secondScore = bestScore;
                bestScore = score;
                best = direction;
            } else if (score > secondScore) {
                second = direction;
                secondScore = score;
            }
        }
        if (second != null && secondScore > FATAL && random.nextDouble() < MISTAKE_RATE) {
            best = second;
        }
        if (best != null) {
            simulation.requestDirection(best);
        }
    }

    private double rollout(GameSimulation origin, Direction first) {
        GameSimulation simulation = SimulationCopier.copy(origin);
        int lives = simulation.lives();
        int score = simulation.score();
        simulation.requestDirection(first);
        while (simulation.state() == GameState.READY) {
            simulation.step();
        }
        boolean firstApplied = false;
        for (int step = 0; step < horizonSteps
                && simulation.state() == GameState.RUNNING; step++) {
            if (firstApplied && simulation.player().atTileCenter()) {
                randomWalk(simulation);
            }
            simulation.step();
            firstApplied |= simulation.player().currentDirection() == first;
            if (simulation.lives() < lives || simulation.state() == GameState.GAME_OVER) {
                return -100_000 + step;
            }
        }
        if (simulation.state() == GameState.LEVEL_COMPLETE) {
            return 1_000_000;
        }
        GridPosition tile = simulation.player().tile();
        int[][] distances = DistanceField.fromTarget(map, tile);
        int nearestItem = 999;
        for (GridPosition item : simulation.remainingCollectibles()) {
            nearestItem = Math.min(nearestItem, distances[item.y()][item.x()]);
        }
        int nearestEnemy = 99;
        for (EnemyActor enemy : simulation.enemies()) {
            if (enemy.state().isDangerous()) {
                GridPosition enemyTile = enemy.tile();
                nearestEnemy = Math.min(nearestEnemy, distances[enemyTile.y()][enemyTile.x()]);
            }
        }
        return simulation.score() - score - 2.0 * nearestItem + 3.0 * Math.min(nearestEnemy, 6);
    }

    /** Rollout policy: random walk without reversing, preferring tiles with items. */
    private void randomWalk(GameSimulation simulation) {
        PlayerActor player = simulation.player();
        GridPosition tile = player.tile();
        Direction current = player.currentDirection();
        List<Direction> options = new ArrayList<>();
        List<Direction> withItem = new ArrayList<>();
        for (Direction direction : Direction.values()) {
            if (current != null && direction == current.opposite()) {
                continue;
            }
            int x = tile.x() + direction.dx();
            int y = tile.y() + direction.dy();
            if (map.isWalkable(x, y)) {
                options.add(direction);
                if (simulation.remainingCollectibles().contains(new GridPosition(x, y))) {
                    withItem.add(direction);
                }
            }
        }
        if (options.isEmpty()) {
            if (current != null) {
                simulation.requestDirection(current.opposite());
            }
            return;
        }
        List<Direction> pool = !withItem.isEmpty() && random.nextInt(4) != 0 ? withItem : options;
        simulation.requestDirection(pool.get(random.nextInt(pool.size())));
    }
}
