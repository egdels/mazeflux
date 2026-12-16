package de.mazeflux.core.sim;

/**
 * The four chasers. Each one hunts in its own way, so the player can
 * learn to read them:
 * <ul>
 * <li>{@link #BRUTE} heads straight for the player.</li>
 * <li>{@link #DART} cuts the player off at the next junction ahead.</li>
 * <li>{@link #PINCER} closes in from the side opposite to the nearest
 * other chaser, so two of them form a pincer.</li>
 * <li>{@link #DRIFTER} roams at random, but when it sees the player
 * down a straight corridor it charges at higher speed.</li>
 * </ul>
 */
public enum EnemyType {

    BRUTE(1, 0),
    DART(0, 0),
    PINCER(1, 1),
    DRIFTER(0, 1);

    /** 0 = left, 1 = right: the corner this chaser retreats to while scattering. */
    private final int cornerX;
    /** 0 = top, 1 = bottom. */
    private final int cornerY;

    EnemyType(int cornerX, int cornerY) {
        this.cornerX = cornerX;
        this.cornerY = cornerY;
    }

    /** @return the scatter target just outside the maze corner of this chaser */
    float scatterTargetX(int width) {
        return cornerX == 0 ? -1f : width;
    }

    /** @return the scatter target just outside the maze corner of this chaser */
    float scatterTargetY(int height) {
        return cornerY == 0 ? -1f : height;
    }

    /** @return the type of the chaser with the given start index (0..3) */
    public static EnemyType forIndex(int index) {
        return values()[index % values().length];
    }
}
