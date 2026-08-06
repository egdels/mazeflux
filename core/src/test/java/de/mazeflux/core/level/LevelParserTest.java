package de.mazeflux.core.level;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Session 1: verifies the strict level parser including all
 * validation rules from docs/LEVEL_FORMAT.md.
 */
class LevelParserTest {

    private final LevelParser parser = new LevelParser();

    private static final String VALID_LEVEL = ""
            + "#######\n"
            + "#P...o#\n"
            + "#.###.#\n"
            + "#..1..#\n"
            + "#######\n";

    @Test
    void parsesValidLevel() {
        Level level = parser.parse(VALID_LEVEL);
        assertEquals(7, level.tileMap().width());
        assertEquals(5, level.tileMap().height());
        assertEquals(new GridPosition(1, 1), level.playerStart());
        assertEquals(1, level.enemyStarts().size());
        assertEquals(new GridPosition(3, 3), level.enemyStarts().get(0));
        assertEquals(1, level.energyItems().size());
        assertTrue(level.energyItems().contains(new GridPosition(5, 1)));
        assertEquals(9, level.collectibles().size());
        assertTrue(level.teleportLinks().isEmpty());
    }

    @Test
    void mapsTileTypesCorrectly() {
        Level level = parser.parse(VALID_LEVEL);
        assertEquals(TileType.WALL, level.tileMap().tileAt(0, 0));
        assertEquals(TileType.FLOOR, level.tileMap().tileAt(1, 1));
        assertTrue(level.tileMap().isWalkable(1, 1));
        assertTrue(!level.tileMap().isWalkable(0, 0));
    }

    @Test
    void parsesTeleportPair() {
        Level level = parser.parse(""
                + "#######\n"
                + "T.P.1.T\n"
                + "#.....#\n"
                + "#..o..#\n"
                + "#######\n");
        GridPosition left = new GridPosition(0, 1);
        GridPosition right = new GridPosition(6, 1);
        assertEquals(right, level.teleportLinks().get(left));
        assertEquals(left, level.teleportLinks().get(right));
    }

    @Test
    void ordersEnemyStartsByDigit() {
        Level level = parser.parse(""
                + "#######\n"
                + "#P.2.1#\n"
                + "#.....#\n"
                + "#..o..#\n"
                + "#######\n");
        assertEquals(new GridPosition(5, 1), level.enemyStarts().get(0));
        assertEquals(new GridPosition(3, 1), level.enemyStarts().get(1));
    }

    @Test
    void acceptsWindowsLineEndingsAndTrailingNewlines() {
        Level level = parser.parse(VALID_LEVEL.replace("\n", "\r\n") + "\r\n");
        assertEquals(5, level.tileMap().height());
    }

    @Test
    void rejectsEmptyText() {
        assertThrows(LevelParseException.class, () -> parser.parse(""));
        assertThrows(LevelParseException.class, () -> parser.parse("   \n  "));
        assertThrows(LevelParseException.class, () -> parser.parse(null));
    }

    @Test
    void rejectsNonRectangularLevel() {
        LevelParseException e = assertThrows(LevelParseException.class, () -> parser.parse(""
                + "#######\n"
                + "#P..1#\n"
                + "#######\n"));
        assertTrue(e.getMessage().contains("rectangular"));
    }

    @Test
    void rejectsInvalidCharacter() {
        LevelParseException e = assertThrows(LevelParseException.class, () -> parser.parse(""
                + "#######\n"
                + "#P.X1.#\n"
                + "#..o..#\n"
                + "#######\n"));
        assertTrue(e.getMessage().contains("'X'"));
    }

    @Test
    void rejectsMissingPlayerStart() {
        LevelParseException e = assertThrows(LevelParseException.class, () -> parser.parse(""
                + "#######\n"
                + "#..1..#\n"
                + "#..o..#\n"
                + "#######\n"));
        assertTrue(e.getMessage().contains("player start"));
    }

    @Test
    void rejectsDuplicatePlayerStart() {
        LevelParseException e = assertThrows(LevelParseException.class, () -> parser.parse(""
                + "#######\n"
                + "#P.1.P#\n"
                + "#..o..#\n"
                + "#######\n"));
        assertTrue(e.getMessage().contains("duplicate player start"));
    }

    @Test
    void rejectsMissingEnemyStart() {
        LevelParseException e = assertThrows(LevelParseException.class, () -> parser.parse(""
                + "#######\n"
                + "#P....#\n"
                + "#..o..#\n"
                + "#######\n"));
        assertTrue(e.getMessage().contains("enemy start"));
    }

    @Test
    void rejectsNonConsecutiveEnemyDigits() {
        LevelParseException e = assertThrows(LevelParseException.class, () -> parser.parse(""
                + "#######\n"
                + "#P.3.1#\n"
                + "#..o..#\n"
                + "#######\n"));
        assertTrue(e.getMessage().contains("consecutively"));
    }

    @Test
    void rejectsDuplicateEnemyDigit() {
        LevelParseException e = assertThrows(LevelParseException.class, () -> parser.parse(""
                + "#######\n"
                + "#P.1.1#\n"
                + "#..o..#\n"
                + "#######\n"));
        assertTrue(e.getMessage().contains("duplicate enemy start"));
    }

    @Test
    void rejectsMissingCollectibles() {
        LevelParseException e = assertThrows(LevelParseException.class, () -> parser.parse(""
                + "#######\n"
                + "#P_1_o#\n"
                + "#_____#\n"
                + "#######\n"));
        assertTrue(e.getMessage().contains("collectibles"));
    }

    @Test
    void rejectsSingleTeleport() {
        LevelParseException e = assertThrows(LevelParseException.class, () -> parser.parse(""
                + "#######\n"
                + "#P.1.T#\n"
                + "#..o..#\n"
                + "#######\n"));
        assertTrue(e.getMessage().contains("teleport"));
    }

    @Test
    void rejectsThreeTeleports() {
        LevelParseException e = assertThrows(LevelParseException.class, () -> parser.parse(""
                + "#######\n"
                + "TP.1.TT\n"
                + "#..o..#\n"
                + "#######\n"));
        assertTrue(e.getMessage().contains("teleport"));
    }

    @Test
    void rejectsOpenBorder() {
        LevelParseException e = assertThrows(LevelParseException.class, () -> parser.parse(""
                + "#######\n"
                + "#P.1.o.\n"
                + "#..o..#\n"
                + "#######\n"));
        assertTrue(e.getMessage().contains("border"));
    }

    @Test
    void rejectsUnreachableArea() {
        LevelParseException e = assertThrows(LevelParseException.class, () -> parser.parse(""
                + "#######\n"
                + "#P.1#o#\n"
                + "#..o###\n"
                + "#######\n"));
        assertTrue(e.getMessage().contains("unreachable"));
    }

    @Test
    void acceptsAreaOnlyReachableThroughTeleport() {
        Level level = parser.parse(""
                + "#######\n"
                + "#P.1#oT\n"
                + "T..o###\n"
                + "#######\n");
        assertEquals(2, level.teleportLinks().size());
    }

    @Test
    void rejectsTooSmallLevel() {
        LevelParseException e = assertThrows(LevelParseException.class, () -> parser.parse(""
                + "##\n"
                + "##\n"));
        assertTrue(e.getMessage().contains("at least"));
    }

    @Test
    void rejectsEmptyLineInsideLevel() {
        LevelParseException e = assertThrows(LevelParseException.class, () -> parser.parse(""
                + "#######\n"
                + "#P.1.o#\n"
                + "\n"
                + "#######\n"));
        assertTrue(e.getMessage().contains("empty line"));
    }
}
