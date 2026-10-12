package de.mazeflux.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Session 0 smoke test: verifies that the core module compiles,
 * the test infrastructure works and the game class can be created
 * without a running graphics backend.
 */
class MazeFluxGameTest {

    @Test
    void gameCanBeInstantiatedHeadless() {
        assertNotNull(new MazeFluxGame());
    }

    @Test
    void applicationNameIsStable() {
        assertEquals("MazeFlux", MazeFluxGame.NAME);
    }

    @Test
    void hapticsAreOnlySupportedWithAPlatformImplementation() {
        assertFalse(new MazeFluxGame().supportsHaptics());
        assertTrue(new MazeFluxGame(effect -> { }).supportsHaptics());
    }
}
