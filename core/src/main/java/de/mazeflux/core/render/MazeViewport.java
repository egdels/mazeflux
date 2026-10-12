package de.mazeflux.core.render;

/**
 * Places the maze inside the play area. Normally the whole maze is
 * scaled to fit and centered. Phone screens are much longer than the
 * mazes, though, so in portrait large mazes would end up with tiny
 * tiles. Tiles therefore never shrink below a minimum size as long as
 * the maze still fits along its other axis; the overflowing axis
 * then scrolls so that it stays centered on a focus point (the
 * player), clamped to the maze edges. Only one axis ever scrolls.
 */
public final class MazeViewport {

    /** Minimum tile size in density-independent pixels. */
    public static final float MIN_TILE_DP = 26f;

    /** Side length of one tile in pixels. */
    public final float tileSize;
    /** Screen x of the maze's left edge in pixels. */
    public final float offsetX;
    /** Screen y of the maze's bottom edge in pixels. */
    public final float offsetY;

    private MazeViewport(float tileSize, float offsetX, float offsetY) {
        this.tileSize = tileSize;
        this.offsetX = offsetX;
        this.offsetY = offsetY;
    }

    /**
     * @param areaX       left edge of the play area in pixels
     * @param areaY       bottom edge of the play area in pixels
     * @param areaWidth   play area width in pixels
     * @param areaHeight  play area height in pixels
     * @param mapWidth    maze width in tiles
     * @param mapHeight   maze height in tiles
     * @param minTileSize minimum tile size in pixels
     * @param focusX      focus x in tile units (top-left origin, tile centers at integers)
     * @param focusY      focus y in tile units
     */
    public static MazeViewport compute(float areaX, float areaY, float areaWidth,
            float areaHeight, int mapWidth, int mapHeight, float minTileSize,
            float focusX, float focusY) {
        float fitWidth = areaWidth / mapWidth;
        float fitHeight = areaHeight / mapHeight;
        float fit = Math.min(fitWidth, fitHeight);
        // Grow up to the minimum size, but only as far as the maze
        // still fits along the less constrained axis.
        float tileSize = Math.max(fit, Math.min(minTileSize, Math.max(fitWidth, fitHeight)));
        float offsetX = axisOffset(areaX, areaWidth, mapWidth * tileSize,
                (focusX + 0.5f) * tileSize);
        // Screen y grows upward while level y grows downward.
        float offsetY = axisOffset(areaY, areaHeight, mapHeight * tileSize,
                (mapHeight - 1 - focusY + 0.5f) * tileSize);
        return new MazeViewport(tileSize, offsetX, offsetY);
    }

    /**
     * @return the offset of the maze along one axis: centered when it
     *         fits, otherwise centered on the focus and clamped so that
     *         no empty space appears at the maze edges
     */
    private static float axisOffset(float areaStart, float areaLength, float mazeLength,
            float focusInMaze) {
        if (mazeLength <= areaLength) {
            return areaStart + (areaLength - mazeLength) / 2f;
        }
        float offset = areaStart + areaLength / 2f - focusInMaze;
        float min = areaStart + areaLength - mazeLength;
        return Math.max(min, Math.min(areaStart, offset));
    }

    /** @return whether the maze is larger than the play area along any axis */
    public boolean scrolls(float areaWidth, float areaHeight, int mapWidth, int mapHeight) {
        return mapWidth * tileSize > areaWidth + 0.5f || mapHeight * tileSize > areaHeight + 0.5f;
    }
}
