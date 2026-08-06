package de.mazeflux.core.audio;

/**
 * Plays sound effects. Screens and the game loop only depend on this
 * interface so that headless tests can run without an audio backend.
 */
public interface SoundPlayer {

    /** Player that ignores all effects, used by headless tests. */
    SoundPlayer NO_OP = effect -> {
    };

    /** Plays the given effect if sound is currently enabled. */
    void play(SoundEffect effect);
}
