package de.mazeflux.core.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import de.mazeflux.core.sim.GameState;

/**
 * The back key must not end a run by accident: it pauses first and
 * only leaves to the menu when pressed again. The game-over message
 * ignores taps for a short moment so a swipe meant for the game does
 * not skip it. After the last maze the mazes repeat.
 */
class GameScreenRulesTest {

    @Test
    void backPausesARunningGame() {
        assertEquals(GameScreen.BackAction.PAUSE, GameScreen.backAction(GameState.READY));
        assertEquals(GameScreen.BackAction.PAUSE, GameScreen.backAction(GameState.RUNNING));
        assertEquals(GameScreen.BackAction.PAUSE, GameScreen.backAction(GameState.DYING));
    }

    @Test
    void backLeavesWhenPausedOrFinished() {
        assertEquals(GameScreen.BackAction.LEAVE, GameScreen.backAction(GameState.PAUSED));
        assertEquals(GameScreen.BackAction.LEAVE, GameScreen.backAction(GameState.GAME_OVER));
    }

    @Test
    void backDoesNothingWhileTheLevelClearCardIsShown() {
        assertEquals(GameScreen.BackAction.IGNORE, GameScreen.backAction(GameState.LEVEL_CLEAR));
    }

    @Test
    void gameOverIgnoresTapsForAShortMoment() {
        assertFalse(GameScreen.acceptsContinue(GameState.GAME_OVER, 0.1f));
        assertTrue(GameScreen.acceptsContinue(GameState.GAME_OVER,
                GameScreen.CONTINUE_DELAY_SECONDS));
        assertTrue(GameScreen.acceptsContinue(GameState.PAUSED, 0f));
    }

    @Test
    void mazesRepeatAfterTheLastOne() {
        assertEquals(1, GameScreen.mazeOf(1));
        assertEquals(10, GameScreen.mazeOf(10));
        assertEquals(1, GameScreen.mazeOf(11));
        assertEquals(9, GameScreen.mazeOf(20));
        assertEquals(3, GameScreen.mazeOf(23));
    }

    @Test
    void theLevelClearCardWaitsWhileTheShadeCoversTheGame() {
        float late = GameScreen.CLEAR_SECONDS + 1f;
        assertTrue(GameScreen.movesOnFromClear(true, GameState.LEVEL_CLEAR, late));
        assertFalse(GameScreen.movesOnFromClear(false, GameState.LEVEL_CLEAR, late));
        assertFalse(GameScreen.movesOnFromClear(true, GameState.LEVEL_CLEAR, 0.5f));
        assertFalse(GameScreen.movesOnFromClear(true, GameState.RUNNING, late));
    }

    @Test
    void theFirstKeyOnACardChoosesThePrimaryButton() {
        assertEquals(2, GameScreen.moveKeyFocus(-1, 3, 2, 1));
        assertEquals(0, GameScreen.moveKeyFocus(-1, 3, -1, 1));
    }

    @Test
    void theKeyboardFocusWrapsAroundTheButtons() {
        assertEquals(1, GameScreen.moveKeyFocus(0, 4, 0, 1));
        assertEquals(0, GameScreen.moveKeyFocus(3, 4, 0, 1));
        assertEquals(3, GameScreen.moveKeyFocus(0, 4, 0, -1));
        assertEquals(-1, GameScreen.moveKeyFocus(0, 0, 0, 1));
    }
}
