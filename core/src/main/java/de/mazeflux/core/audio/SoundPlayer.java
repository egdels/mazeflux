package de.mazeflux.core.audio;

/** Plays the game's sound effects. */
public interface SoundPlayer {

    SoundPlayer NO_OP = (effect, pitch, volume) -> {
    };

    /**
     * @param pitch  playback speed factor (1 = as recorded, 2 = an octave higher)
     * @param volume 0..1
     */
    void play(SoundEffect effect, float pitch, float volume);

    default void play(SoundEffect effect) {
        play(effect, 1f, 1f);
    }
}
