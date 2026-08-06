package de.mazeflux.core.sim;

/**
 * State of a single enemy. {@code SCATTER} and {@code CHASE} alternate
 * on a global schedule driven by {@link GameSimulation}; the remaining
 * states are entered through energy items and collisions:
 *
 * <pre>
 * SCATTER    &lt;-&gt; CHASE        (global mode schedule)
 * SCATTER/CHASE -&gt; VULNERABLE (player collects an energy item)
 * VULNERABLE -&gt; SCATTER/CHASE (vulnerability timer expires)
 * VULNERABLE -&gt; RETURNING     (defeated by the player)
 * RETURNING  -&gt; RESPAWNING    (start tile reached)
 * RESPAWNING -&gt; SCATTER/CHASE (respawn delay expired)
 * </pre>
 */
public enum EnemyState {

    /** Heads for its home corner instead of the player. */
    SCATTER,

    /** Pursues a target derived from the player position. */
    CHASE,

    /** Can be defeated by the player; flees and moves slower. */
    VULNERABLE,

    /** Was defeated and races back to its start tile. Harmless. */
    RETURNING,

    /** Waits on its start tile before rejoining the hunt. Harmless. */
    RESPAWNING;

    /** @return whether contact with the player costs a life */
    public boolean isDangerous() {
        return this == SCATTER || this == CHASE;
    }
}
