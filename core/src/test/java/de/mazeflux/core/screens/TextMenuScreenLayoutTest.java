package de.mazeflux.core.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Session 6: headless tests for the menu layout math (item positions
 * and touch-to-item mapping) used by all text menu screens.
 */
class TextMenuScreenLayoutTest {

    private static final float HEIGHT = 800f;

    @Test
    void touchOnItemCenterHitsTheItem() {
        for (int index = 0; index < 4; index++) {
            float centerYUp = TextMenuScreen.itemCenterY(HEIGHT, index, 4);
            float touchY = HEIGHT - centerYUp;
            assertEquals(index, TextMenuScreen.itemIndexAt(touchY, HEIGHT, 4));
        }
    }

    @Test
    void touchOutsideAllItemsHitsNothing() {
        // Touch at the very top of the screen (title area).
        assertEquals(-1, TextMenuScreen.itemIndexAt(10f, HEIGHT, 4));
        // Touch at the very bottom of the screen.
        assertEquals(-1, TextMenuScreen.itemIndexAt(HEIGHT - 1f, HEIGHT, 4));
    }

    @Test
    void longListsShrinkSoAllItemsStayOnScreen() {
        int itemCount = 11; // level selection: ten levels plus back
        float lastCenter = TextMenuScreen.itemCenterY(HEIGHT, itemCount - 1, itemCount);
        assertTrue(lastCenter >= HEIGHT * TextMenuScreen.LAST_ITEM_Y - 0.5f,
                "last item must not fall below the screen: " + lastCenter);
        // Every item of the long list is still touchable.
        for (int index = 0; index < itemCount; index++) {
            float centerYUp = TextMenuScreen.itemCenterY(HEIGHT, index, itemCount);
            float touchY = HEIGHT - centerYUp;
            assertEquals(index,
                    TextMenuScreen.itemIndexAt(touchY, HEIGHT, itemCount));
        }
    }

    @Test
    void shortListsUsePreferredRowHeight() {
        assertEquals(TextMenuScreen.ROW_HEIGHT, TextMenuScreen.rowHeight(4));
        assertTrue(TextMenuScreen.rowHeight(11) < TextMenuScreen.ROW_HEIGHT);
    }
}
