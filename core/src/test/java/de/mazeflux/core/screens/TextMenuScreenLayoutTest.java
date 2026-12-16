package de.mazeflux.core.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.math.Rectangle;

import org.junit.jupiter.api.Test;

/**
 * Headless tests for the menu layout math (button and tile rectangles,
 * the back arrow and touch-to-item mapping) used by all menu screens.
 */
class TextMenuScreenLayoutTest {

    private static final float WIDTH = 1080f;
    private static final float HEIGHT = 2340f;
    private static final float UNIT = 2.6f;

    private static TextMenuScreen.MenuLayout buttons(float height, int count) {
        return TextMenuScreen.MenuLayout.compute(WIDTH, height, UNIT, 0f, 0f, true, 1, 0f,
                count, 1);
    }

    /** Converts a point (y up) to a libGDX touch position (y down). */
    private static float touchY(float height, float yUp) {
        return height - yUp;
    }

    @Test
    void touchOnEachButtonHitsThatButton() {
        TextMenuScreen.MenuLayout menu = buttons(HEIGHT, 5);
        for (int i = 0; i < 5; i++) {
            Rectangle r = menu.item(i);
            assertEquals(i, menu.hit(r.x + r.width / 2f,
                    touchY(HEIGHT, r.y + r.height / 2f), HEIGHT, true));
        }
    }

    @Test
    void touchBesideAButtonHitsNothing() {
        TextMenuScreen.MenuLayout menu = buttons(HEIGHT, 5);
        Rectangle r = menu.item(2);
        // Same height as the button, but left of it.
        assertEquals(-1, menu.hit(r.x - 10f, touchY(HEIGHT, r.y + r.height / 2f), HEIGHT,
                true));
        // Bottom of the screen.
        assertEquals(-1, menu.hit(WIDTH / 2f, HEIGHT - 1f, HEIGHT, true));
    }

    @Test
    void theBackArrowIsHitOnlyWhenTheScreenHasOne() {
        TextMenuScreen.MenuLayout menu = buttons(HEIGHT, 3);
        Rectangle b = menu.back;
        float x = b.x + b.width / 2f;
        float y = touchY(HEIGHT, b.y + b.height / 2f);
        assertEquals(TextMenuScreen.BACK, menu.hit(x, y, HEIGHT, true));
        assertEquals(-1, menu.hit(x, y, HEIGHT, false));
    }

    @Test
    void buttonsShrinkOnShortScreensButStayOnScreenAndApart() {
        float height = 900f;
        TextMenuScreen.MenuLayout menu = buttons(height, 5);
        for (int i = 0; i < 5; i++) {
            Rectangle r = menu.item(i);
            assertTrue(r.y >= 0f, "button " + i + " falls below the screen: " + r.y);
            if (i > 0) {
                assertTrue(menu.item(i - 1).y >= r.y + r.height, "buttons overlap");
            }
        }
    }

    @Test
    void gridTilesFormRowsAndColumnsWithoutOverlap() {
        TextMenuScreen.MenuLayout menu = TextMenuScreen.MenuLayout.compute(WIDTH, HEIGHT, UNIT,
                0f, 0f, true, 1, 0f, 10, 3);
        assertEquals(10, menu.itemCount());
        assertEquals(menu.item(0).y, menu.item(2).y, 0.01f);
        assertTrue(menu.item(3).y + menu.item(3).height <= menu.item(0).y);
        assertTrue(menu.item(0).x + menu.item(0).width <= menu.item(1).x);
        for (int i = 0; i < 10; i++) {
            Rectangle r = menu.item(i);
            assertTrue(r.x >= 0f && r.x + r.width <= WIDTH, "tile " + i + " leaves the screen");
            assertTrue(r.y >= 0f, "tile " + i + " falls below the screen");
        }
    }

    @Test
    void contentPushesTheButtonsDown() {
        TextMenuScreen.MenuLayout plain = buttons(HEIGHT, 2);
        TextMenuScreen.MenuLayout withContent = TextMenuScreen.MenuLayout.compute(WIDTH, HEIGHT,
                UNIT, 0f, 0f, true, 1, 600f, 2, 1);
        assertTrue(withContent.item(0).y < plain.item(0).y);
        assertTrue(withContent.item(0).y + withContent.item(0).height
                <= withContent.contentTop - 600f);
    }

    @Test
    void aScreenWithoutItemsShrinksItsContentToFit() {
        float height = 1080f;
        float content = 460f * UNIT;
        TextMenuScreen.MenuLayout menu = TextMenuScreen.MenuLayout.compute(WIDTH, height, UNIT,
                0f, 0f, true, 0, content, 0, 1);
        assertTrue(menu.unit < UNIT);
        assertTrue(menu.contentTop - content * menu.unit / UNIT >= 0f);
    }
}
