package de.mazeflux.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

import org.junit.jupiter.api.Test;

import de.mazeflux.core.level.Level;
import de.mazeflux.core.level.LevelParser;

/**
 * The lookahead test player relies on copies that continue exactly
 * like the original and never influence it.
 */
class SimulationCopierTest {

    private static final String LEVEL = String.join("\n",
            "#########",
            "#o..1..o#",
            "#.#.#.#.#",
            "#...P...#",
            "#.#.#.#.#",
            "#o..2..o#",
            "#########");

    @Test
    void copyContinuesExactlyLikeTheOriginal() {
        Level level = new LevelParser().parse(LEVEL);
        GameSimulation original = new GameSimulation(level, 7L);
        original.requestDirection(Direction.LEFT);
        for (int i = 0; i < 200; i++) {
            original.step();
        }
        GameSimulation copy = SimulationCopier.copy(original);
        assertNotSame(original.player(), copy.player());

        for (int i = 0; i < 600; i++) {
            Direction wish = Direction.values()[(i / 45) % 4];
            original.requestDirection(wish);
            copy.requestDirection(wish);
            original.step();
            copy.step();
        }
        assertEquals(original.state(), copy.state());
        assertEquals(original.score(), copy.score());
        assertEquals(original.lives(), copy.lives());
        assertEquals(original.player().x(), copy.player().x());
        assertEquals(original.player().y(), copy.player().y());
        for (int i = 0; i < original.enemies().size(); i++) {
            assertEquals(original.enemies().get(i).x(), copy.enemies().get(i).x());
            assertEquals(original.enemies().get(i).y(), copy.enemies().get(i).y());
            assertEquals(original.enemies().get(i).state(), copy.enemies().get(i).state());
        }
    }

    @Test
    void steppingTheCopyLeavesTheOriginalUntouched() {
        Level level = new LevelParser().parse(LEVEL);
        GameSimulation original = new GameSimulation(level, 3L);
        original.requestDirection(Direction.RIGHT);
        for (int i = 0; i < 150; i++) {
            original.step();
        }
        float x = original.player().x();
        int remaining = original.remainingCollectibles().size();
        GameSimulation copy = SimulationCopier.copy(original);
        for (int i = 0; i < 300; i++) {
            copy.step();
        }
        assertEquals(x, original.player().x());
        assertEquals(remaining, original.remainingCollectibles().size());
    }
}
