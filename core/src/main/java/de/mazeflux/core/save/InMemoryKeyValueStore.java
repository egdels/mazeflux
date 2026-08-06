package de.mazeflux.core.save;

import java.util.HashMap;
import java.util.Map;

/**
 * Non-persistent {@link KeyValueStore} used by headless tests and as
 * a safe fallback while no platform storage is available.
 */
public final class InMemoryKeyValueStore implements KeyValueStore {

    private final Map<String, String> values = new HashMap<>();

    @Override
    public String getString(String key, String fallback) {
        return values.getOrDefault(key, fallback);
    }

    @Override
    public void putString(String key, String value) {
        values.put(key, value);
    }

    @Override
    public int getInt(String key, int fallback) {
        String value = values.get(key);
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    @Override
    public void putInt(String key, int value) {
        values.put(key, Integer.toString(value));
    }

    @Override
    public boolean getBoolean(String key, boolean fallback) {
        String value = values.get(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }

    @Override
    public void putBoolean(String key, boolean value) {
        values.put(key, Boolean.toString(value));
    }

    @Override
    public void flush() {
        // Nothing to do, values live in memory only.
    }
}
