package de.mazeflux.core.save;

/**
 * User settings, persisted locally via a
 * {@link KeyValueStore}. No personal data is stored.
 */
public final class GameSettings {

    static final String KEY_SOUND = "soundEnabled";
    static final String KEY_HAPTICS = "hapticsEnabled";
    static final String KEY_SHAKE = "shakeEnabled";

    private final KeyValueStore store;

    public GameSettings(KeyValueStore store) {
        this.store = store;
    }

    /** @return whether sound effects are enabled (default: on) */
    public boolean soundEnabled() {
        return store.getBoolean(KEY_SOUND, true);
    }

    /** Enables or disables all sound effects and persists the choice. */
    public void setSoundEnabled(boolean enabled) {
        store.putBoolean(KEY_SOUND, enabled);
        store.flush();
    }

    /** Toggles the sound setting and persists the new value. */
    public void toggleSound() {
        setSoundEnabled(!soundEnabled());
    }

    /** @return whether haptic feedback (vibration) is enabled (default: on) */
    public boolean hapticsEnabled() {
        return store.getBoolean(KEY_HAPTICS, true);
    }

    /** Toggles haptic feedback and persists the new value. */
    public void toggleHaptics() {
        store.putBoolean(KEY_HAPTICS, !hapticsEnabled());
        store.flush();
    }

    /** @return whether the screen shakes on hits and eaten chasers (default: on) */
    public boolean shakeEnabled() {
        return store.getBoolean(KEY_SHAKE, true);
    }

    /** Toggles screen shake and persists the new value. */
    public void toggleShake() {
        store.putBoolean(KEY_SHAKE, !shakeEnabled());
        store.flush();
    }
}
