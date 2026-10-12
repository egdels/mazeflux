package de.mazeflux.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Session 5: verifies the documented difficulty curve. Level 1 must
 * match the pre-existing defaults, later levels get monotonically
 * harder, and enemies must never become faster than the player.
 */
class DifficultySettingsTest {

    @Test
    void levelOneMatchesLegacyDefaults() {
        DifficultySettings settings = DifficultySettings.forLevel(1);
        assertEquals(EnemyActor.NORMAL_SPEED, settings.enemySpeed());
        assertEquals(EnemyActor.VULNERABLE_SPEED, settings.vulnerableEnemySpeed());
        assertEquals(EnemyActor.VULNERABLE_SECONDS, settings.vulnerableSeconds());
        assertEquals(GameSimulation.SCATTER_SECONDS, settings.scatterSeconds());
        assertEquals(GameSimulation.CHASE_SECONDS, settings.chaseSeconds());
        assertEquals(EnemyActor.RESPAWN_SECONDS, settings.respawnSeconds());
    }

    @Test
    void difficultyRisesMonotonically() {
        for (int level = 2; level <= DifficultySettings.MAX_LEVEL; level++) {
            DifficultySettings easier = DifficultySettings.forLevel(level - 1);
            DifficultySettings harder = DifficultySettings.forLevel(level);
            assertTrue(harder.enemySpeed() > easier.enemySpeed(),
                    "enemy speed must rise, level " + level);
            assertTrue(harder.vulnerableSeconds() < easier.vulnerableSeconds(),
                    "vulnerability must shrink, level " + level);
            assertTrue(harder.scatterSeconds() < easier.scatterSeconds(),
                    "scatter breaks must shrink, level " + level);
            assertTrue(harder.chaseSeconds() > easier.chaseSeconds(),
                    "chase phases must grow, level " + level);
            assertTrue(harder.respawnSeconds() < easier.respawnSeconds(),
                    "respawn waits must shrink, level " + level);
        }
    }

    @Test
    void enemiesStaySlowerThanThePlayer() {
        for (int level = 1; level <= DifficultySettings.MAX_LEVEL; level++) {
            DifficultySettings settings = DifficultySettings.forLevel(level);
            assertTrue(settings.enemySpeed() < PlayerActor.SPEED_TILES_PER_SECOND,
                    "enemies must stay catchable, level " + level);
            assertTrue(settings.vulnerableEnemySpeed() < settings.enemySpeed(),
                    "vulnerable enemies must be slower, level " + level);
            assertTrue(settings.vulnerableSeconds() >= 1.5f - 1e-4f,
                    "vulnerability must remain usable, level " + level);
            assertTrue(settings.respawnSeconds() > 0f,
                    "respawn wait must stay positive, level " + level);
        }
    }

    @Test
    void vulnerabilityShrinksFromSixToOneAndAHalfSeconds() {
        assertEquals(6.0f, DifficultySettings.forLevel(1).vulnerableSeconds(), 1e-4f);
        assertEquals(1.5f, DifficultySettings.forLevel(DifficultySettings.MAX_LEVEL)
                .vulnerableSeconds(), 1e-4f);
    }

    @Test
    void levelNumbersOutsideTheCurveAreClamped() {
        assertEquals(DifficultySettings.forLevel(1).enemySpeed(),
                DifficultySettings.forLevel(0).enemySpeed());
        assertEquals(DifficultySettings.forLevel(DifficultySettings.MAX_LEVEL).enemySpeed(),
                DifficultySettings.forLevel(99).enemySpeed());
    }
}
