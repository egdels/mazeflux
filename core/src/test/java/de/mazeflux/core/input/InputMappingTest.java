package de.mazeflux.core.input;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.List;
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
        assertEquals(Direction.UP, tracker.touchDragged(0f, -20f, 0.05f));
        // An L-shaped stroke: the second leg turns once it is clear.
        assertNull(tracker.touchDragged(-15f, -21f, 0.10f));
        assertEquals(Direction.LEFT, tracker.touchDragged(-30f, -22f, 0.15f));
        assertEquals(Direction.DOWN, tracker.touchDragged(-31f, 4f, 0.25f));
        assertFalse(tracker.touchUp(-31f, 4f));
    }

    @Test
    void aCurvedThumbStrokeKeepsItsDirection() {
        SwipeTracker tracker = new SwipeTracker(1f);
        tracker.touchDown(0f, 0f);
        List<Direction> reported = new ArrayList<>();
        // 60 dp up, drifting 36 dp to the left along a widening arc.
        for (int i = 1; i <= 20; i++) {
            float s = i / 20f;
            Direction direction = tracker.touchDragged(-36f * s * s, -60f * s, 0.01f * i);
            if (direction != null) {
                reported.add(direction);
            }
        }
        assertFalse(reported.isEmpty());
        for (Direction direction : reported) {
            assertEquals(Direction.UP, direction);
        }
    }

    @Test
    void aFingerBouncingBackAfterAFlickDoesNotReverse() {
        SwipeTracker tracker = new SwipeTracker(1f);
        tracker.touchDown(0f, 0f);
        assertEquals(Direction.RIGHT, tracker.touchDragged(30f, 0f, 0.05f));
        assertNull(tracker.touchDragged(0f, 0f, 0.10f));
        assertNull(tracker.touchDragged(-10f, 0f, 0.12f));
    }

    @Test
    void aDeliberateReverseInTheSameStrokeIsReported() {
        SwipeTracker tracker = new SwipeTracker(1f);
        tracker.touchDown(0f, 0f);
        assertEquals(Direction.RIGHT, tracker.touchDragged(30f, 0f, 0.05f));
        assertEquals(Direction.LEFT,
                tracker.touchDragged(0f, 0f, 0.05f + SwipeTracker.REVERSE_LOCK_SECONDS + 0.05f));
    }

    @Test
    void theFingerThatTouchedLastSteers() {
        List<Direction> reported = new ArrayList<>();
        SwipeInput input = new SwipeInput(reported::add, null);
        input.touchDown(100, 100, 0, 0);
        input.touchDown(400, 400, 1, 0);
        input.touchDragged(400, 440, 1);
        // The first finger is still down but no longer steers.
        input.touchDragged(160, 100, 0);
        assertEquals(List.of(Direction.DOWN), reported);
        input.touchUp(400, 440, 1, 0);
        input.touchDown(100, 100, 0, 0);
        input.touchDragged(100, 40, 0);
        assertEquals(List.of(Direction.DOWN, Direction.UP), reported);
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
