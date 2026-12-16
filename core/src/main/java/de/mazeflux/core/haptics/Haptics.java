package de.mazeflux.core.haptics;

/**
 * Platform haptic feedback. The core only depends on this interface;
 * the Android launcher provides an implementation that needs no
 * permission (it uses the view's haptic feedback, which also respects
 * the system's touch feedback setting). Desktop and tests use
 * {@link #NO_OP}.
 */
public interface Haptics {

    /** Haptics that do nothing, e.g. on desktop and in headless tests. */
    Haptics NO_OP = effect -> {
    };

    /** Plays the given effect if the platform supports it. */
    void perform(HapticEffect effect);

    /** @return whether the device can give haptic feedback at all */
    default boolean available() {
        return true;
    }
}
