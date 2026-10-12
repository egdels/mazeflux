package de.mazeflux.core.input;

import java.util.function.LongSupplier;

/**
 * Drops duplicate back key presses. On Android 13+ the libGDX backend
 * reports a single back press twice when the back key is caught: once
 * as a regular key event on the render thread and once through the
 * predictive back callback on the UI thread. Without filtering, the
 * second report could reach the main menu after the game screen had
 * already switched to it and close the app.
 *
 * Both reports may arrive on different threads, so the filter is
 * synchronized. One instance must be shared by all screens, because
 * the duplicate usually arrives after a screen change.
 */
public final class BackKeyFilter {

    /** Presses closer together than this are treated as one, in nanoseconds. */
    static final long DUPLICATE_WINDOW_NANOS = 300_000_000L;

    private final LongSupplier clock;
    private boolean accepted;
    private long lastAcceptedNanos;

    public BackKeyFilter() {
        this(System::nanoTime);
    }

    /** @param clock monotonic time source in nanoseconds */
    BackKeyFilter(LongSupplier clock) {
        this.clock = clock;
    }

    /**
     * @return true if this back press should be handled, false if it
     *         is a duplicate report of the previously handled press
     */
    public synchronized boolean accept() {
        long now = clock.getAsLong();
        if (accepted && now - lastAcceptedNanos < DUPLICATE_WINDOW_NANOS) {
            return false;
        }
        accepted = true;
        lastAcceptedNanos = now;
        return true;
    }
}
