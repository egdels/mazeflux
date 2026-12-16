package de.mazeflux.core.sim;

import de.mazeflux.core.level.GridPosition;
import de.mazeflux.core.level.TileMap;

import java.util.Arrays;

/**
 * A strong test player: every tenth of a second it tries each direction on
 * a copy of the game, plays on for 1.25 s by greedily eating the nearest
 * dot, and picks the direction that survives and scores best.
 */
final class LookaheadPlayer {

    private static final int HORIZON = 150;
    private static final int HOLD = 24;
    private static final Direction[] DIRS = {
            Direction.RIGHT, Direction.LEFT, Direction.DOWN, Direction.UP};
    private static final int[][] STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    Direction choose(GameSimulation sim) {
        Direction best = null;
        double bestScore = -Double.MAX_VALUE;
        for (Direction d : DIRS) {
            GameSimulation c = sim.copy();
            int startScore = c.score();
            int lives = c.lives();
            c.requestDirection(d);
            double total = 0;
            boolean dead = false;
            int s = 0;
            for (; s < HORIZON; s++) {
                if (s > HOLD && s % 6 == 0) {
                    Direction next = towardNearestDot(c);
                    if (next != null) {
                        c.requestDirection(next);
                    }
                }
                c.step();
                if (c.state() == GameState.DYING || c.lives() < lives) {
                    dead = true;
                    break;
                }
                if (c.state() == GameState.LEVEL_CLEAR) {
                    total += 5000;
                    break;
                }
            }
            if (dead) {
                total += s < 100 ? -100000 + s * 100 : -400;
            }
            total += c.score() - startScore - 3 * search(c)[0];
            if (total > bestScore) {
                bestScore = total;
                best = d;
            }
        }
        return best;
    }

    private static Direction towardNearestDot(GameSimulation c) {
        int first = search(c)[1];
        return first < 0 ? null : DIRS[first];
    }

    /** @return {distance to the nearest dot or orb, index of the first step or -1} */
    private static int[] search(GameSimulation c) {
        TileMap m = c.level().tileMap();
        GridPosition start = c.player().tile();
        int w = m.width();
        int h = m.height();
        int[] dist = new int[w * h];
        int[] first = new int[w * h];
        Arrays.fill(dist, -1);
        int[] queue = new int[w * h];
        int head = 0;
        int tail = 0;
        int s0 = start.y() * w + start.x();
        dist[s0] = 0;
        first[s0] = -1;
        queue[tail++] = s0;
        while (head < tail) {
            int cur = queue[head++];
            int x = cur % w;
            int y = cur / w;
            GridPosition p = new GridPosition(x, y);
            if (cur != s0 && (c.dots().contains(p) || c.orbs().contains(p))) {
                return new int[] {dist[cur], first[cur]};
            }
            for (int i = 0; i < 4; i++) {
                int nx = Math.floorMod(x + STEPS[i][0], w);
                int ny = y + STEPS[i][1];
                if (ny < 0 || ny >= h || !m.isWalkable(nx, ny)) {
                    continue;
                }
                int k = ny * w + nx;
                if (dist[k] >= 0) {
                    continue;
                }
                dist[k] = dist[cur] + 1;
                first[k] = cur == s0 ? i : first[cur];
                queue[tail++] = k;
            }
        }
        return new int[] {0, -1};
    }
}
