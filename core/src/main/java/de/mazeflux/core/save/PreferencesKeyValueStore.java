package de.mazeflux.core.save;

import com.badlogic.gdx.Preferences;

/**
 * {@link KeyValueStore} backed by libGDX {@link Preferences}. On
 * Android this maps to app-private SharedPreferences and requires no
 * permissions; on desktop it maps to a file in the user directory.
 */
public final class PreferencesKeyValueStore implements KeyValueStore {

    private final Preferences preferences;

    public PreferencesKeyValueStore(Preferences preferences) {
        this.preferences = preferences;
    }

    @Override
    public String getString(String key, String fallback) {
        return preferences.getString(key, fallback);
    }

    @Override
    public void putString(String key, String value) {
        preferences.putString(key, value);
    }

    @Override
    public int getInt(String key, int fallback) {
        return preferences.getInteger(key, fallback);
    }

    @Override
    public void putInt(String key, int value) {
        preferences.putInteger(key, value);
    }

    @Override
    public boolean getBoolean(String key, boolean fallback) {
        return preferences.getBoolean(key, fallback);
    }

    @Override
    public void putBoolean(String key, boolean value) {
        preferences.putBoolean(key, value);
    }

    @Override
    public void flush() {
        preferences.flush();
    }
}
