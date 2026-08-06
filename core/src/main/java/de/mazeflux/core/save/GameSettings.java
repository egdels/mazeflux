package de.mazeflux.core.save;

/**
 * Session 6: user settings, persisted locally via a
 * {@link KeyValueStore}. No personal data is stored.
 */
public final class GameSettings {

    static final String KEY_SOUND = "soundEnabled";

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
}
