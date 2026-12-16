package de.mazeflux.core.level;

/**
 * Static content of a single maze tile.
 *
 * Dynamic objects (collectibles, energy items, spawn points) are stored
 * separately in {@link Level}; the tile map itself only distinguishes
 * between walls and walkable floor variants.
 */
public enum TileType {

    /** Solid wall, never walkable. */
    WALL,

    /** Plain walkable floor. */
    FLOOR,

    /** Walkable floor that is one end of a teleport connection. */
    TELEPORT,

    /** Door of the chasers' pen: chasers pass it, the player does not. */
    GATE;

    /** @return whether actors may occupy this tile */
    public boolean isWalkable() {
        return this == FLOOR || this == TELEPORT;
    }
}
