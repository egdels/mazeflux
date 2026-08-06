package de.mazeflux.core.save;

/**
 * Session 6: minimal key-value persistence abstraction. Production
 * code uses a libGDX-Preferences-backed implementation; tests use an
 * in-memory implementation. Only local storage is allowed, no network
 * and no personal data.
 */
public interface KeyValueStore {

    /** @return the stored string or {@code fallback} if absent */
    String getString(String key, String fallback);

    void putString(String key, String value);

    /** @return the stored int or {@code fallback} if absent */
    int getInt(String key, int fallback);

    void putInt(String key, int value);

    /** @return the stored boolean or {@code fallback} if absent */
    boolean getBoolean(String key, boolean fallback);

    void putBoolean(String key, boolean value);

    /** Persists all pending changes. */
    void flush();
}
