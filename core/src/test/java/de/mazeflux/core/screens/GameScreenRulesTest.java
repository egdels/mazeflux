package de.mazeflux.core.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import de.mazeflux.core.sim.GameState;

/**
 * The back key must not end a run by accident: it pauses first and
 * only leaves to the menu when pressed again. Result overlays ignore
 * taps for a short moment so a tap meant for the game does not skip
 * them.
 */
class GameScreenRulesTest {

    @Test
    void backPausesARunningGame() {
        assertEquals(GameScreen.BackAction.PAUSE, GameScreen.backAction(GameState.READY));
        assertEquals(GameScreen.BackAction.PAUSE, GameScreen.backAction(GameState.RUNNING));
    }

    @Test
    void backLeavesWhenPausedOrFinished() {
        assertEquals(GameScreen.BackAction.LEAVE, GameScreen.backAction(GameState.PAUSED));
        assertEquals(GameScreen.BackAction.LEAVE, GameScreen.backAction(GameState.GAME_OVER));
        assertEquals(GameScreen.BackAction.LEAVE,
                GameScreen.backAction(GameState.LEVEL_COMPLETE));
    }

    @Test
    void resultOverlaysIgnoreContinueForAShortMoment() {
        assertFalse(GameScreen.acceptsContinue(GameState.GAME_OVER, 0.1f));
        assertFalse(GameScreen.acceptsContinue(GameState.LEVEL_COMPLETE,
                GameScreen.CONTINUE_DELAY_SECONDS - 0.01f));
        assertTrue(GameScreen.acceptsContinue(GameState.GAME_OVER,
                GameScreen.CONTINUE_DELAY_SECONDS));
    }

    @Test
    void pauseCanBeLeftImmediately() {
        assertTrue(GameScreen.acceptsContinue(GameState.PAUSED, 0f));
        assertTrue(GameScreen.acceptsContinue(GameState.RUNNING, 0f));
    }
}
