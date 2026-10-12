package de.mazeflux.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Small mazes are fitted and centered; large mazes on long portrait
 * screens keep a minimum tile size and scroll along their wide axis,
 * centered on the player and clamped to the maze edges.
 */
class MazeViewportTest {

    /** Portrait play area of the test phone (1080 x 2340, HUD removed). */
    private static final float AREA_W = 1080f;
    private static final float AREA_H = 2000f;
    private static final float MIN_TILE = 73f;

    @Test
    void smallMazeIsFittedAndCentered() {
        MazeViewport view = MazeViewport.compute(0f, 100f, AREA_W, AREA_H, 13, 11,
                MIN_TILE, 6f, 7f);
        assertEquals(AREA_W / 13f, view.tileSize, 1e-3f);
        assertEquals(0f, view.offsetX, 1e-3f);
        assertEquals(100f + (AREA_H - 11 * view.tileSize) / 2f, view.offsetY, 1e-3f);
        assertFalse(view.scrolls(AREA_W, AREA_H, 13, 11));
    }

    @Test
    void largeMazeKeepsMinimumTileSizeAndScrollsHorizontally() {
        MazeViewport view = MazeViewport.compute(0f, 0f, AREA_W, AREA_H, 21, 18,
                MIN_TILE, 10f, 9f);
        assertEquals(MIN_TILE, view.tileSize, 1e-3f);
        assertTrue(view.scrolls(AREA_W, AREA_H, 21, 18));
        // Player in the middle column is centered horizontally.
        assertEquals(AREA_W / 2f, view.offsetX + 10.5f * MIN_TILE, 1e-3f);
        // The height still fits, so the maze is centered vertically.
        assertEquals((AREA_H - 18 * MIN_TILE) / 2f, view.offsetY, 1e-3f);
    }

    @Test
    void scrollingIsClampedAtTheMazeEdges() {
        MazeViewport atLeft = MazeViewport.compute(0f, 0f, AREA_W, AREA_H, 21, 18,
                MIN_TILE, 0f, 9f);
        assertEquals(0f, atLeft.offsetX, 1e-3f);
        MazeViewport atRight = MazeViewport.compute(0f, 0f, AREA_W, AREA_H, 21, 18,
                MIN_TILE, 20f, 9f);
        assertEquals(AREA_W - 21 * MIN_TILE, atRight.offsetX, 1e-3f);
    }

    @Test
    void tilesNeverGrowBeyondTheLessConstrainedAxis() {
        // Landscape-like area where both axes are nearly equally tight:
        // growing to the minimum would overflow both, so the fit wins.
        MazeViewport view = MazeViewport.compute(0f, 0f, 1284f, 1080f, 21, 18,
                MIN_TILE, 10f, 9f);
        assertEquals(1284f / 21f, view.tileSize, 1e-3f);
        assertTrue(18 * view.tileSize > 1080f);
        assertTrue(21 * view.tileSize <= 1284f + 1e-3f);
    }
}
