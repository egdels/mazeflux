package de.mazeflux.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.Test;

import de.mazeflux.core.level.GridPosition;
import de.mazeflux.core.level.Level;
import de.mazeflux.core.level.LevelParser;

/**
 * Session 5: teleport travel and score progression. The player enters
 * a teleport tile, appears on the linked tile and keeps moving in the
 * travel direction; the destination portal must not bounce the player
 * straight back. Extra lives are granted at fixed score thresholds
 * and score and lives can be carried into the next level.
 */
class TeleportAndScoringTest {

    private static final String TELEPORT_LEVEL =
            "#########\n"
                    + "T...P...T\n"
                    + "#.......#\n"
                    + "#...1...#\n"
                    + "#########\n";

    private static Level parse(String text) {
        return new LevelParser().parse(text);
    }

    @Test
    void playerTravelsThroughTeleportAndContinues() {
        GameSimulation simulation = new GameSimulation(parse(TELEPORT_LEVEL));
        ReadyPhase.skip(simulation);
        simulation.requestDirection(Direction.RIGHT);
        boolean teleported = false;
        for (int i = 0; i < 120 && !teleported; i++) {
            simulation.step();
            // Travelling right from (4,1), a jump to the far left side
            // can only be caused by the teleport pair.
            teleported = simulation.player().x() < 3f;
        }
        assertTrue(teleported, "player never travelled through the teleport");
        assertEquals(new GridPosition(0, 1), simulation.player().tile());

        for (int i = 0; i < 20; i++) {
            simulation.step();
            if (simulation.player().x() > 4f) {
                fail("player bounced back through the destination portal");
            }
        }
        assertTrue(simulation.player().x() > 0.5f,
                "player must continue moving after the teleport");
    }

    @Test
    void extraLifeIsGrantedAtScoreThreshold() {
        GameSimulation simulation = new GameSimulation(parse(TELEPORT_LEVEL),
                0L, DifficultySettings.defaults(), GameSimulation.STARTING_LIVES,
                GameSimulation.EXTRA_LIFE_POINTS - GameSimulation.COLLECTIBLE_POINTS);
        ReadyPhase.skip(simulation);
        assertEquals(GameSimulation.STARTING_LIVES, simulation.lives());
        simulation.requestDirection(Direction.RIGHT);
        // The first collectible to the right crosses the threshold.
        for (int i = 0; i < 30 && simulation.lives() == GameSimulation.STARTING_LIVES; i++) {
            simulation.step();
        }
        assertEquals(GameSimulation.STARTING_LIVES + 1, simulation.lives());
        assertTrue(simulation.score() >= GameSimulation.EXTRA_LIFE_POINTS);
    }

    @Test
    void livesAreCappedAtMaximum() {
        GameSimulation simulation = new GameSimulation(parse(TELEPORT_LEVEL),
                0L, DifficultySettings.defaults(), GameSimulation.MAX_LIVES,
                GameSimulation.EXTRA_LIFE_POINTS - GameSimulation.COLLECTIBLE_POINTS);
        ReadyPhase.skip(simulation);
        simulation.requestDirection(Direction.RIGHT);
        for (int i = 0; i < 30; i++) {
            simulation.step();
        }
        assertEquals(GameSimulation.MAX_LIVES, simulation.lives());
    }

    @Test
    void scoreAndLivesCarryOverIntoTheNextLevel() {
        GameSimulation simulation = new GameSimulation(parse(TELEPORT_LEVEL),
                0L, DifficultySettings.forLevel(2), 2, 570);
        ReadyPhase.skip(simulation);
        assertEquals(2, simulation.lives());
        assertEquals(570, simulation.score());
    }
}
