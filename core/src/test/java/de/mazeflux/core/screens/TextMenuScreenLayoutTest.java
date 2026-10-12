package de.mazeflux.core.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Headless tests for the menu layout math (item positions, text
 * scaling and touch-to-item mapping) used by all text menu screens.
 */
class TextMenuScreenLayoutTest {

    private static final float HEIGHT = 800f;

    /** Line height of the UI font at scale 1 (roughly the former 15 px font). */
    private static final float LINE = 18f;

    private static TextMenuScreen.MenuLayout layout(float height, int bodyLines,
            int itemCount, float uiScale) {
        return TextMenuScreen.MenuLayout.compute(height, bodyLines, itemCount, uiScale, LINE);
    }

    @Test
    void touchOnItemCenterHitsTheItem() {
        TextMenuScreen.MenuLayout menu = layout(HEIGHT, 0, 4, 1f);
        for (int index = 0; index < 4; index++) {
            float touchY = HEIGHT - menu.itemCenterY(HEIGHT, index);
            assertEquals(index, menu.itemIndexAt(touchY, HEIGHT, 4));
        }
    }

    @Test
    void touchOutsideAllItemsHitsNothing() {
        TextMenuScreen.MenuLayout menu = layout(HEIGHT, 0, 4, 1f);
        // Touch at the very top of the screen (title area).
        assertEquals(-1, menu.itemIndexAt(10f, HEIGHT, 4));
        // Touch at the very bottom of the screen.
        assertEquals(-1, menu.itemIndexAt(HEIGHT - 1f, HEIGHT, 4));
    }

    @Test
    void longListsShrinkSoAllItemsStayOnScreen() {
        int itemCount = 11; // level selection: ten levels plus back
        TextMenuScreen.MenuLayout menu = layout(HEIGHT, 1, itemCount, 1f);
        float lastCenter = menu.itemCenterY(HEIGHT, itemCount - 1);
        assertTrue(lastCenter >= HEIGHT * TextMenuScreen.LAST_ITEM_Y - 0.5f,
                "last item must not fall below the screen: " + lastCenter);
        // Every item of the long list is still touchable.
        for (int index = 0; index < itemCount; index++) {
            float touchY = HEIGHT - menu.itemCenterY(HEIGHT, index);
            assertEquals(index, menu.itemIndexAt(touchY, HEIGHT, itemCount));
        }
    }

    @Test
    void shortListsWithoutBodyUsePreferredPositions() {
        TextMenuScreen.MenuLayout menu = layout(HEIGHT, 0, 4, 1f);
        assertEquals(TextMenuScreen.FIRST_ITEM_Y, menu.firstItemY, 1e-6f);
        assertEquals(TextMenuScreen.ROW_HEIGHT, menu.rowHeight, 1e-6f);
        assertEquals(1.8f, menu.itemScale, 1e-6f);
    }

    @Test
    void itemsStartBelowTheBodyText() {
        // About screen on a high-density phone in portrait: 6 body lines.
        float height = 2340f;
        float uiScale = 2.8125f;
        TextMenuScreen.MenuLayout menu = layout(height, 6, 3, uiScale);
        float bodyBottom = menu.bodyTop - 6 * menu.bodyLineStep;
        float firstItemTop = menu.itemCenterY(height, 0) + LINE * menu.itemScale / 2f;
        assertTrue(firstItemTop < bodyBottom,
                "first item overlaps the body text: " + firstItemTop + " >= " + bodyBottom);
    }

    @Test
    void longBodyInLandscapeShrinksTextToFit() {
        // License screen in landscape: 15 body lines, one item.
        float height = 1080f;
        float uiScale = 2.8125f;
        TextMenuScreen.MenuLayout menu = layout(height, 15, 1, uiScale);
        assertTrue(menu.bodyScale < 1.2f * uiScale);
        float bodyBottom = menu.bodyTop - 15 * menu.bodyLineStep;
        assertTrue(menu.itemCenterY(height, 0) < bodyBottom);
        assertTrue(menu.itemCenterY(height, 0) >= height * TextMenuScreen.LAST_ITEM_Y - 0.5f);
    }

    @Test
    void bodyTextStartsBelowTheTitleInLandscape() {
        float height = 1080f;
        float uiScale = 2.8125f;
        TextMenuScreen.MenuLayout menu = layout(height, 15, 1, uiScale);
        float titleBottom = height * TextMenuScreen.TITLE_TOP - LINE * 2.5f * uiScale;
        assertTrue(menu.bodyTop < titleBottom);
    }
}
