package de.mazeflux.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.Test;

import de.mazeflux.core.sim.GameState;

/**
 * The state overlays explain what happened and what tap and back do;
 * pause and result overlays darken the maze, the READY countdown does
 * not.
 */
class HudOverlayTest {

    @Test
    void readyShowsOnlyTheTitle() {
        assertEquals("BEREIT", HudRenderer.overlayText(GameState.READY));
        assertEquals(Collections.emptyList(),
                HudRenderer.overlayDetails(GameState.READY, 120, true, false));
        assertFalse(HudRenderer.dimsMaze(GameState.READY));
        assertFalse(HudRenderer.dimsMaze(GameState.RUNNING));
    }

    @Test
    void pauseExplainsTapAndBack() {
        assertEquals(Arrays.asList("Tippen: weiterspielen", "Zurück: Hauptmenü"),
                HudRenderer.overlayDetails(GameState.PAUSED, 120, true, false));
        assertTrue(HudRenderer.dimsMaze(GameState.PAUSED));
    }

    @Test
    void gameOverShowsScoreBestAndRetryHint() {
        assertEquals(Arrays.asList("Punkte: 1230", HudRenderer.NEW_BEST_LINE,
                        "Tippen: neuer Versuch", "Zurück: Hauptmenü"),
                HudRenderer.overlayDetails(GameState.GAME_OVER, 1230, true, true));
        assertTrue(HudRenderer.dimsMaze(GameState.GAME_OVER));
    }

    @Test
    void continueHintIsHiddenWhileTapsAreIgnored() {
        assertEquals(Arrays.asList("Punkte: 500", "Zurück: Hauptmenü"),
                HudRenderer.overlayDetails(GameState.LEVEL_COMPLETE, 500, false, false));
    }

    @Test
    void levelCompleteOffersToContinue() {
        assertEquals(Arrays.asList("Punkte: 500", "Tippen: weiter", "Zurück: Hauptmenü"),
                HudRenderer.overlayDetails(GameState.LEVEL_COMPLETE, 500, true, false));
    }

    @Test
    void desktopHintsNameTheKeyboardControls() {
        assertEquals(Arrays.asList("Leertaste: weiterspielen", "Esc: Hauptmenü"),
                HudRenderer.overlayDetails(GameState.PAUSED, 0, true, false, false));
        assertEquals(Arrays.asList("Punkte: 40", "Leertaste: neuer Versuch", "Esc: Hauptmenü"),
                HudRenderer.overlayDetails(GameState.GAME_OVER, 40, true, false, false));
    }
}
