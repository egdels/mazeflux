package de.mazeflux.core.level;

/**
 * Rectangular grid of static tiles. The map is immutable after
 * construction; dynamic level content lives in {@link Level}.
 */
public final class TileMap {

    private final int width;
    private final int height;
    private final TileType[][] tiles;

    /**
     * @param tiles tile grid indexed as {@code tiles[y][x]}; must be
     *              rectangular and non-empty
     */
    public TileMap(TileType[][] tiles) {
        if (tiles == null || tiles.length == 0 || tiles[0].length == 0) {
            throw new IllegalArgumentException("tile grid must not be empty");
        }
        this.height = tiles.length;
        this.width = tiles[0].length;
        this.tiles = new TileType[height][width];
        for (int y = 0; y < height; y++) {
            if (tiles[y].length != width) {
                throw new IllegalArgumentException("tile grid must be rectangular");
            }
            System.arraycopy(tiles[y], 0, this.tiles[y], 0, width);
        }
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public boolean contains(int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }

    public TileType tileAt(int x, int y) {
        if (!contains(x, y)) {
            throw new IndexOutOfBoundsException("tile (" + x + "," + y + ") outside map");
        }
        return tiles[y][x];
    }

    public boolean isWalkable(int x, int y) {
        return contains(x, y) && tiles[y][x].isWalkable();
    }

    /** @return whether a chaser may enter the tile; chasers also use the pen gate */
    public boolean isPassableForEnemy(int x, int y) {
        return contains(x, y) && (tiles[y][x].isWalkable() || tiles[y][x] == TileType.GATE);
    }
}
