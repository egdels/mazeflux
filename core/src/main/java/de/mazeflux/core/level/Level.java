package de.mazeflux.core.level;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Immutable, fully validated level description produced by
 * {@link LevelParser}. Holds the static tile map plus the initial
 * positions of all dynamic objects.
 */
public final class Level {

    private final TileMap tileMap;
    private final GridPosition playerStart;
    private final List<GridPosition> enemyStarts;
    private final Set<GridPosition> collectibles;
    private final Set<GridPosition> energyItems;
    private final Map<GridPosition, GridPosition> teleportLinks;

    Level(TileMap tileMap,
          GridPosition playerStart,
          List<GridPosition> enemyStarts,
          Set<GridPosition> collectibles,
          Set<GridPosition> energyItems,
          Map<GridPosition, GridPosition> teleportLinks) {
        this.tileMap = tileMap;
        this.playerStart = playerStart;
        this.enemyStarts = Collections.unmodifiableList(enemyStarts);
        this.collectibles = Collections.unmodifiableSet(collectibles);
        this.energyItems = Collections.unmodifiableSet(energyItems);
        this.teleportLinks = Collections.unmodifiableMap(teleportLinks);
    }

    public TileMap tileMap() {
        return tileMap;
    }

    public GridPosition playerStart() {
        return playerStart;
    }

    /** @return enemy start positions ordered by their digit in the level file */
    public List<GridPosition> enemyStarts() {
        return enemyStarts;
    }

    /** @return positions of the normal collectibles that must be collected to win */
    public Set<GridPosition> collectibles() {
        return collectibles;
    }

    /** @return positions of the special energy items */
    public Set<GridPosition> energyItems() {
        return energyItems;
    }

    /** @return mapping from each teleport tile to its counterpart */
    public Map<GridPosition, GridPosition> teleportLinks() {
        return teleportLinks;
    }
}
