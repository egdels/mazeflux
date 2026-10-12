package de.mazeflux.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Rectangle;

import de.mazeflux.core.sim.GameState;

/**
 * Tests for the dedicated pause button and the HUD layout: in portrait
 * the button sits at the bottom center of the screen, in landscape it
 * moves into the right side column. The maze play area never overlaps
 * the HUD elements in either orientation. Everything scales with the
 * UI scale and the button is only shown while the game can actually
 * be paused or resumed.
 */
class PauseButtonTest {

    @Test
    void portraitBoundsAreCenteredAtTheBottom() {
        Rectangle bounds = HudRenderer.pauseButtonBounds(600f, 800f, 1f);
        assertEquals(HudRenderer.PAUSE_BUTTON_SIZE, bounds.width);
        assertEquals(HudRenderer.PAUSE_BUTTON_SIZE, bounds.height);
        assertEquals(300f, bounds.x + bounds.width / 2f);
        assertEquals(0f, bounds.y);
    }

    @Test
    void landscapeBoundsSitInTheRightSideColumn() {
        Rectangle bounds = HudRenderer.pauseButtonBounds(800f, 600f, 1f);
        assertEquals(HudRenderer.PAUSE_BUTTON_SIZE, bounds.width);
        assertEquals(HudRenderer.PAUSE_BUTTON_SIZE, bounds.height);
        // Horizontally centered in the right side column.
        assertEquals(800f - HudRenderer.SIDE_COLUMN / 2f,
                bounds.x + bounds.width / 2f);
        // Slightly above the bottom edge, fully inside the column.
        assertTrue(bounds.y > 0f);
        assertTrue(bounds.x >= 800f - HudRenderer.SIDE_COLUMN);
        assertTrue(bounds.x + bounds.width <= 800f);
    }

    @Test
    void boundsScaleWithUiScale() {
        Rectangle portrait = HudRenderer.pauseButtonBounds(600f, 800f, 2f);
        assertEquals(HudRenderer.PAUSE_BUTTON_SIZE * 2f, portrait.width);
        assertEquals(HudRenderer.PAUSE_BUTTON_SIZE * 2f, portrait.height);
        Rectangle landscape = HudRenderer.pauseButtonBounds(800f, 600f, 2f);
        assertEquals(HudRenderer.PAUSE_BUTTON_SIZE * 2f, landscape.width);
        assertEquals(HudRenderer.PAUSE_BUTTON_SIZE * 2f, landscape.height);
    }

    @Test
    void hitTestMatchesButtonArea() {
        Rectangle bounds = HudRenderer.pauseButtonBounds(600f, 800f, 1f);
        assertTrue(bounds.contains(300f, 1f));
        assertFalse(bounds.contains(300f, 400f));
        assertFalse(bounds.contains(50f, 1f));
    }

    @Test
    void portraitPlayAreaReservesTopAndBottomStrips() {
        Rectangle area = HudRenderer.playArea(600f, 800f, 1f);
        assertEquals(0f, area.x);
        assertEquals(600f, area.width);
        // Bottom strip clears the pause button.
        Rectangle button = HudRenderer.pauseButtonBounds(600f, 800f, 1f);
        assertTrue(area.y >= button.y + button.height);
        // Top strip reserves room for the score and lives labels.
        assertTrue(area.y + area.height <= 800f - HudRenderer.TOP_BAR);
    }

    @Test
    void landscapePlayAreaReservesSideColumns() {
        Rectangle area = HudRenderer.playArea(800f, 600f, 1f);
        assertEquals(HudRenderer.SIDE_COLUMN, area.x);
        assertEquals(800f - 2f * HudRenderer.SIDE_COLUMN, area.width);
        assertEquals(0f, area.y);
        assertEquals(600f, area.height);
        // The pause button lies completely outside the play area.
        Rectangle button = HudRenderer.pauseButtonBounds(800f, 600f, 1f);
        assertFalse(area.overlaps(button));
    }

    @Test
    void playAreaScalesWithUiScale() {
        Rectangle area = HudRenderer.playArea(800f, 600f, 2f);
        assertEquals(HudRenderer.SIDE_COLUMN * 2f, area.x);
        assertEquals(800f - 4f * HudRenderer.SIDE_COLUMN, area.width);
    }

    @Test
    void buttonIsOnlyShownWhilePausable() {
        assertEquals("| |", HudRenderer.pauseButtonLabel(GameState.RUNNING));
        assertEquals(">", HudRenderer.pauseButtonLabel(GameState.PAUSED));
        assertNull(HudRenderer.pauseButtonLabel(GameState.LEVEL_COMPLETE));
        assertNull(HudRenderer.pauseButtonLabel(GameState.GAME_OVER));
    }

    @Test
    void portraitLayoutKeepsClearOfSafeInsets() {
        SafeInsets insets = new SafeInsets(0f, 100f, 0f, 30f);
        Rectangle area = HudRenderer.playArea(600f, 1200f, 1f, insets);
        Rectangle plain = HudRenderer.playArea(600f, 1200f, 1f);
        assertEquals(plain.y + 30f, area.y);
        assertEquals(plain.y + plain.height - 100f, area.y + area.height);
        assertEquals(30f, HudRenderer.pauseButtonBounds(600f, 1200f, 1f, insets).y);
    }

    @Test
    void landscapeLayoutKeepsClearOfSafeInsets() {
        SafeInsets insets = new SafeInsets(100f, 0f, 0f, 0f);
        Rectangle area = HudRenderer.playArea(1200f, 600f, 1f, insets);
        assertEquals(100f + HudRenderer.SIDE_COLUMN, area.x);
        assertEquals(1200f - HudRenderer.SIDE_COLUMN, area.x + area.width);
    }
}
