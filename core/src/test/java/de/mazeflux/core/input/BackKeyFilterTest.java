package de.mazeflux.core.input;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

/**
 * The back key filter must drop the duplicate report of a single back
 * press, but still accept deliberate presses that follow later.
 */
class BackKeyFilterTest {

    private static final long MILLIS = 1_000_000L;

    @Test
    void duplicateReportOfOnePressIsDropped() {
        AtomicLong now = new AtomicLong(5_000 * MILLIS);
        BackKeyFilter filter = new BackKeyFilter(now::get);

        assertTrue(filter.accept());
        now.addAndGet(20 * MILLIS);
        assertFalse(filter.accept());
    }

    @Test
    void laterPressIsAcceptedAgain() {
        AtomicLong now = new AtomicLong(0L);
        BackKeyFilter filter = new BackKeyFilter(now::get);

        assertTrue(filter.accept());
        now.addAndGet(BackKeyFilter.DUPLICATE_WINDOW_NANOS);
        assertTrue(filter.accept());
    }

    @Test
    void firstPressIsAcceptedRegardlessOfClockValue() {
        BackKeyFilter filter = new BackKeyFilter(() -> 0L);

        assertTrue(filter.accept());
    }
}
