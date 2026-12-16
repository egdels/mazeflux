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
 * Keyboard keys and finger movement must turn into the right direction
 * wishes; finger movement reacts while the finger is still moving and
 * ignores diagonal or tiny movement.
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
    void aShortFlickSteersAsSoonAsItIsClear() {
        SwipeTracker tracker = new SwipeTracker(2f);
        tracker.touchDown(100f, 100f);
        assertNull(tracker.touchDragged(110f, 101f));
        assertEquals(Direction.RIGHT, tracker.touchDragged(130f, 102f));
    }

    @Test
    void oneStrokeCanSteerThroughSeveralTurns() {
        SwipeTracker tracker = new SwipeTracker(1f);
        tracker.touchDown(0f, 0f);
        assertEquals(Direction.UP, tracker.touchDragged(0f, -20f));
        assertEquals(Direction.LEFT, tracker.touchDragged(-20f, -21f));
        assertEquals(Direction.DOWN, tracker.touchDragged(-21f, 0f));
        assertFalse(tracker.touchUp(-21f, 0f));
    }

    @Test
    void diagonalMovementIsIgnored() {
        SwipeTracker tracker = new SwipeTracker(1f);
        tracker.touchDown(0f, 0f);
        assertNull(tracker.touchDragged(20f, 19f));
        assertNull(tracker.touchDragged(-30f, 28f));
    }

    @Test
    void thresholdsScaleWithDensity() {
        SwipeTracker tracker = new SwipeTracker(3f);
        tracker.touchDown(0f, 0f);
        assertNull(tracker.touchDragged(30f, 0f));
        assertEquals(Direction.RIGHT, tracker.touchDragged(45f, 0f));
    }

    @Test
    void aTouchWithoutMovementIsATap() {
        SwipeTracker tracker = new SwipeTracker(1f);
        tracker.touchDown(50f, 50f);
        assertNull(tracker.touchDragged(53f, 52f));
        assertTrue(tracker.touchUp(54f, 52f));
    }

    @Test
    void aSteeringStrokeIsNoTap() {
        SwipeTracker tracker = new SwipeTracker(1f);
        tracker.touchDown(50f, 50f);
        tracker.touchDragged(80f, 50f);
        assertFalse(tracker.touchUp(50f, 50f));
    }
}
