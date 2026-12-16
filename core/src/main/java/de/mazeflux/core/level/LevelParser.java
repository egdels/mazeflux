package de.mazeflux.core.level;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Strict parser for the plain-text level format documented in
 * {@code docs/LEVEL_FORMAT.md}.
 *
 * Supported characters:
 * <pre>
 * #  wall
 * .  collectible
 * o  energy item
 * P  player start (exactly one)
 * 1-4 enemy start (numbered consecutively from 1)
 * T  teleport (exactly two or none)
 * _  walkable empty floor
 * =  gate of the chasers' pen (chasers only)
 * </pre>
 *
 * Any violation of the format or validation rules results in a
 * {@link LevelParseException} with a precise error message.
 */
public final class LevelParser {

    private static final int MIN_SIZE = 3;
    private static final int MAX_ENEMIES = 4;

    /**
     * Parses and validates a complete level file.
     *
     * @param text raw file content, lines separated by {@code \n} or {@code \r\n}
     * @return the validated level
     * @throws LevelParseException if the level is invalid
     */
    public Level parse(String text) {
        if (text == null || text.trim().isEmpty()) {
            throw new LevelParseException("level text is empty");
        }
        List<String> lines = splitLines(text);
        int height = lines.size();
        int width = lines.get(0).length();
        if (height < MIN_SIZE || width < MIN_SIZE) {
            throw new LevelParseException(
                    "level must be at least " + MIN_SIZE + "x" + MIN_SIZE
                            + " tiles, got " + width + "x" + height);
        }
        for (int y = 0; y < height; y++) {
            if (lines.get(y).length() != width) {
                throw new LevelParseException(
                        "level is not rectangular: line " + (y + 1) + " has length "
                                + lines.get(y).length() + ", expected " + width);
            }
        }

        TileType[][] tiles = new TileType[height][width];
        GridPosition playerStart = null;
        Map<Integer, GridPosition> enemyStartsByDigit = new HashMap<>();
        Set<GridPosition> collectibles = new HashSet<>();
        Set<GridPosition> energyItems = new HashSet<>();
        List<GridPosition> teleports = new ArrayList<>();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                char c = lines.get(y).charAt(x);
                GridPosition pos = new GridPosition(x, y);
                switch (c) {
                    case '#':
                        tiles[y][x] = TileType.WALL;
                        break;
                    case '_':
                        tiles[y][x] = TileType.FLOOR;
                        break;
                    case '.':
                        tiles[y][x] = TileType.FLOOR;
                        collectibles.add(pos);
                        break;
                    case 'o':
                        tiles[y][x] = TileType.FLOOR;
                        energyItems.add(pos);
                        break;
                    case 'P':
                        tiles[y][x] = TileType.FLOOR;
                        if (playerStart != null) {
                            throw new LevelParseException(
                                    "duplicate player start at " + pos
                                            + ", first one at " + playerStart);
                        }
                        playerStart = pos;
                        break;
                    case '1':
                    case '2':
                    case '3':
                    case '4':
                        tiles[y][x] = TileType.FLOOR;
                        int digit = c - '0';
                        GridPosition previous = enemyStartsByDigit.put(digit, pos);
                        if (previous != null) {
                            throw new LevelParseException(
                                    "duplicate enemy start '" + c + "' at " + pos
                                            + ", first one at " + previous);
                        }
                        break;
                    case '=':
                        tiles[y][x] = TileType.GATE;
                        break;
                    case 'T':
                        tiles[y][x] = TileType.TELEPORT;
                        teleports.add(pos);
                        break;
                    default:
                        throw new LevelParseException(
                                "invalid character '" + c + "' at " + pos);
                }
            }
        }

        if (playerStart == null) {
            throw new LevelParseException("level has no player start 'P'");
        }
        List<GridPosition> enemyStarts = orderedEnemyStarts(enemyStartsByDigit);
        if (collectibles.isEmpty()) {
            throw new LevelParseException("level has no collectibles '.'");
        }
        if (teleports.size() != 0 && teleports.size() != 2) {
            throw new LevelParseException(
                    "teleports must come as exactly one pair, found "
                            + teleports.size() + " teleport tiles");
        }
        checkClosedBorder(tiles);

        Map<GridPosition, GridPosition> teleportLinks = new HashMap<>();
        if (teleports.size() == 2) {
            teleportLinks.put(teleports.get(0), teleports.get(1));
            teleportLinks.put(teleports.get(1), teleports.get(0));
        }

        checkReachability(tiles, playerStart, teleportLinks);

        TileMap tileMap = new TileMap(tiles);
        return new Level(tileMap, playerStart, enemyStarts,
                collectibles, energyItems, teleportLinks);
    }

    private static List<String> splitLines(String text) {
        String[] raw = text.replace("\r\n", "\n").split("\n", -1);
        List<String> lines = new ArrayList<>();
        for (String line : raw) {
            lines.add(line);
        }
        // Allow trailing empty lines at the end of the file only.
        while (!lines.isEmpty() && lines.get(lines.size() - 1).isEmpty()) {
            lines.remove(lines.size() - 1);
        }
        for (int y = 0; y < lines.size(); y++) {
            if (lines.get(y).isEmpty()) {
                throw new LevelParseException("empty line " + (y + 1) + " inside level");
            }
        }
        if (lines.isEmpty()) {
            throw new LevelParseException("level text is empty");
        }
        return lines;
    }

    private static List<GridPosition> orderedEnemyStarts(Map<Integer, GridPosition> byDigit) {
        if (byDigit.isEmpty()) {
            throw new LevelParseException("level has no enemy start (digits 1-4)");
        }
        List<GridPosition> ordered = new ArrayList<>();
        for (int digit = 1; digit <= MAX_ENEMIES; digit++) {
            GridPosition pos = byDigit.get(digit);
            if (pos == null) {
                if (byDigit.size() > ordered.size()) {
                    throw new LevelParseException(
                            "enemy starts must be numbered consecutively from 1, missing '"
                                    + digit + "'");
                }
                break;
            }
            ordered.add(pos);
        }
        return ordered;
    }

    private static void checkClosedBorder(TileType[][] tiles) {
        int height = tiles.length;
        int width = tiles[0].length;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                boolean border = x == 0 || y == 0 || x == width - 1 || y == height - 1;
                if (border && tiles[y][x].isWalkable() && tiles[y][x] != TileType.TELEPORT) {
                    throw new LevelParseException(
                            "open map border at " + new GridPosition(x, y)
                                    + ": border tiles must be walls or teleports");
                }
            }
        }
    }

    private static void checkReachability(TileType[][] tiles,
                                          GridPosition start,
                                          Map<GridPosition, GridPosition> teleportLinks) {
        int height = tiles.length;
        int width = tiles[0].length;
        boolean[][] visited = new boolean[height][width];
        Deque<GridPosition> queue = new ArrayDeque<>();
        queue.add(start);
        visited[start.y()][start.x()] = true;
        int[][] steps = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            GridPosition current = queue.remove();
            GridPosition linked = teleportLinks.get(current);
            if (linked != null && !visited[linked.y()][linked.x()]) {
                visited[linked.y()][linked.x()] = true;
                queue.add(linked);
            }
            for (int[] step : steps) {
                int nx = current.x() + step[0];
                int ny = current.y() + step[1];
                if (nx >= 0 && nx < width && ny >= 0 && ny < height
                        && (tiles[ny][nx].isWalkable() || tiles[ny][nx] == TileType.GATE)
                        && !visited[ny][nx]) {
                    visited[ny][nx] = true;
                    queue.add(new GridPosition(nx, ny));
                }
            }
        }
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (tiles[y][x].isWalkable() && !visited[y][x]) {
                    throw new LevelParseException(
                            "unreachable walkable tile at " + new GridPosition(x, y));
                }
            }
        }
    }
}
