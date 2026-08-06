package de.mazeflux.core.input;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Input;

import de.mazeflux.core.sim.Direction;

/**
 * Tests for the platform input mappings: keyboard keys and swipe
 * gestures must translate to the correct direction wishes, and
 * short or diagonal swipes must be ignored.
 */
class InputMappingTest {

    @Test
    void arrowKeysMapToDirections() {
        assertEquals(Direction.UP, KeyboardController.directionForKey(Input.Keys.UP));
        assertEquals(Direction.DOWN, KeyboardController.directionForKey(Input.Keys.DOWN));
        assertEquals(Direction.LEFT, KeyboardController.directionForKey(Input.Keys.LEFT));
        assertEquals(Direction.RIGHT, KeyboardController.directionForKey(Input.Keys.RIGHT));
    }

    @Test
    void wasdKeysMapToDirections() {
        assertEquals(Direction.UP, KeyboardController.directionForKey(Input.Keys.W));
        assertEquals(Direction.DOWN, KeyboardController.directionForKey(Input.Keys.S));
        assertEquals(Direction.LEFT, KeyboardController.directionForKey(Input.Keys.A));
        assertEquals(Direction.RIGHT, KeyboardController.directionForKey(Input.Keys.D));
    }

    @Test
    void unmappedKeysProduceNoDirection() {
        assertNull(KeyboardController.directionForKey(Input.Keys.SPACE));
        assertNull(KeyboardController.directionForKey(Input.Keys.ENTER));
    }

    @Test
    void clearSwipesMapToDirections() {
        assertEquals(Direction.RIGHT, SwipeDirectionListener.directionForSwipe(800f, 50f));
        assertEquals(Direction.LEFT, SwipeDirectionListener.directionForSwipe(-800f, 50f));
        // Touch y grows downward, so a negative y velocity is a swipe up.
        assertEquals(Direction.UP, SwipeDirectionListener.directionForSwipe(30f, -600f));
        assertEquals(Direction.DOWN, SwipeDirectionListener.directionForSwipe(30f, 600f));
    }

    @Test
    void tooSlowSwipesAreIgnored() {
        assertNull(SwipeDirectionListener.directionForSwipe(100f, 10f));
        assertNull(SwipeDirectionListener.directionForSwipe(0f, -150f));
    }

    @Test
    void diagonalSwipesWithoutDominantAxisAreIgnored() {
        assertNull(SwipeDirectionListener.directionForSwipe(600f, 550f));
        assertNull(SwipeDirectionListener.directionForSwipe(-500f, 480f));
    }

    @Test
    void menuKeysTriggerMenuActionInsteadOfDirections() {
        assertTrue(KeyboardController.isMenuKey(Input.Keys.P));
        assertTrue(KeyboardController.isMenuKey(Input.Keys.ESCAPE));
        assertTrue(KeyboardController.isMenuKey(Input.Keys.SPACE));
        assertFalse(KeyboardController.isMenuKey(Input.Keys.UP));

        AtomicInteger menuCalls = new AtomicInteger();
        KeyboardController controller = new KeyboardController(
                direction -> fail("no direction expected"), menuCalls::incrementAndGet);
        assertTrue(controller.keyDown(Input.Keys.P));
        assertEquals(1, menuCalls.get());
    }

    @Test
    void tapIsForwardedWithItsPosition() {
        AtomicInteger tapCalls = new AtomicInteger();
        SwipeDirectionListener listener = new SwipeDirectionListener(
                direction -> fail("no direction expected"),
                (x, y) -> {
                    assertEquals(10f, x);
                    assertEquals(20f, y);
                    tapCalls.incrementAndGet();
                    return true;
                });
        assertTrue(listener.tap(10f, 20f, 1, 0));
        assertEquals(1, tapCalls.get());
    }

    @Test
    void unhandledTapIsNotConsumed() {
        SwipeDirectionListener listener = new SwipeDirectionListener(
                direction -> fail("no direction expected"), (x, y) -> false);
        assertFalse(listener.tap(10f, 10f, 1, 0));
    }

    @Test
    void tapWithoutTapListenerIsIgnored() {
        SwipeDirectionListener listener = new SwipeDirectionListener(
                direction -> fail("no direction expected"));
        assertFalse(listener.tap(10f, 10f, 1, 0));
    }

    @Test
    void slowLongPansMapToDirections() {
        assertEquals(Direction.RIGHT, SwipeDirectionListener.directionForPan(80f, 5f));
        assertEquals(Direction.LEFT, SwipeDirectionListener.directionForPan(-80f, 5f));
        assertEquals(Direction.UP, SwipeDirectionListener.directionForPan(3f, -70f));
        assertEquals(Direction.DOWN, SwipeDirectionListener.directionForPan(3f, 70f));
    }

    @Test
    void shortOrDiagonalPansAreIgnored() {
        assertNull(SwipeDirectionListener.directionForPan(30f, 5f));
        assertNull(SwipeDirectionListener.directionForPan(70f, 65f));
    }

    @Test
    void panEmitsDirectionOnceAndSuppressesTap() {
        AtomicInteger directions = new AtomicInteger();
        SwipeDirectionListener listener = new SwipeDirectionListener(
                direction -> {
                    assertEquals(Direction.RIGHT, direction);
                    directions.incrementAndGet();
                },
                (x, y) -> {
                    fail("no tap expected after a swipe");
                    return false;
                });
        listener.touchDown(10f, 10f, 0, 0);
        assertFalse(listener.pan(40f, 12f, 30f, 2f));
        assertTrue(listener.pan(110f, 14f, 70f, 2f));
        // Further movement and the following fling must not emit again.
        assertTrue(listener.pan(150f, 15f, 40f, 1f));
        assertTrue(listener.fling(900f, 20f, 0));
        assertEquals(1, directions.get());
        // A tap event after the swipe gesture is ignored.
        assertFalse(listener.tap(150f, 15f, 1, 0));
    }

    @Test
    void tapAfterSmallMovementStillCountsAsTap() {
        AtomicInteger tapCalls = new AtomicInteger();
        SwipeDirectionListener listener = new SwipeDirectionListener(
                direction -> fail("no direction expected"),
                (x, y) -> {
                    tapCalls.incrementAndGet();
                    return true;
                });
        listener.touchDown(10f, 10f, 0, 0);
        assertFalse(listener.pan(15f, 12f, 5f, 2f));
        assertTrue(listener.tap(15f, 12f, 1, 0));
        assertEquals(1, tapCalls.get());
    }

    @Test
    void densityScalesSwipeThresholds() {
        AtomicInteger directions = new AtomicInteger();
        SwipeDirectionListener listener = new SwipeDirectionListener(
                direction -> directions.incrementAndGet(), null, 3f);
        listener.touchDown(0f, 0f, 0, 0);
        // 80 physical pixels are less than 60dp at density 3, so no swipe yet.
        assertFalse(listener.pan(80f, 0f, 80f, 0f));
        assertEquals(0, directions.get());
        // A fling of 300 px/s is only 100dp/s at density 3 and is ignored.
        assertFalse(listener.fling(300f, 0f, 0));
        listener.touchDown(0f, 0f, 0, 0);
        assertTrue(listener.pan(200f, 0f, 200f, 0f));
        assertEquals(1, directions.get());
    }
}
