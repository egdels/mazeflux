package de.mazeflux.core.save;

import java.util.ArrayList;
import java.util.List;

/**
 * Local highscore list. Keeps the best
 * {@link #MAX_ENTRIES} scores in descending order, persisted as a
 * comma-separated string. Purely local, no accounts, no network.
 */
public final class HighscoreRepository {

    /** Maximum number of stored highscore entries. */
    public static final int MAX_ENTRIES = 10;

    static final String KEY_HIGHSCORES = "highscores";
    static final String KEY_PENDING = "pendingRun";

    private final KeyValueStore store;

    public HighscoreRepository(KeyValueStore store) {
        this.store = store;
    }

    /** One finished run: its score and the level it reached (0 if unknown). */
    public static final class Entry {
        public final int score;
        public final int level;

        public Entry(int score, int level) {
            this.score = score;
            this.level = level;
        }
    }

    /** @return the stored highscores, best first (possibly empty) */
    public List<Integer> highscores() {
        List<Integer> scores = new ArrayList<>();
        for (Entry entry : entries()) {
            scores.add(entry.score);
        }
        return scores;
    }

    /** @return the stored runs, best first; entries are stored as "score:level" */
    public List<Entry> entries() {
        String raw = store.getString(KEY_HIGHSCORES, "");
        List<Entry> entries = new ArrayList<>();
        if (raw.isEmpty()) {
            return entries;
        }
        for (String part : raw.split(",")) {
            try {
                String[] fields = part.trim().split(":");
                int level = fields.length > 1 ? Integer.parseInt(fields[1]) : 0;
                entries.add(new Entry(Integer.parseInt(fields[0]), level));
            } catch (NumberFormatException e) {
                // Skip corrupted entries instead of failing.
            }
        }
        entries.sort((x, y) -> Integer.compare(y.score, x.score));
        return entries;
    }

    /**
     * Remembers the score of a run that is still going, for the case that
     * the app is closed in the background. {@link #restorePending()} adds
     * it to the list on the next start.
     */
    public void savePending(int score, int level) {
        store.putString(KEY_PENDING, score + ":" + level);
        store.flush();
    }

    /** Forgets the remembered run (it was submitted normally). */
    public void clearPending() {
        if (!store.getString(KEY_PENDING, "").isEmpty()) {
            store.putString(KEY_PENDING, "");
            store.flush();
        }
    }

    /** Adds a run remembered by {@link #savePending} to the list and forgets it. */
    public void restorePending() {
        String raw = store.getString(KEY_PENDING, "");
        if (raw.isEmpty()) {
            return;
        }
        clearPending();
        try {
            String[] fields = raw.split(":");
            submit(Integer.parseInt(fields[0]), fields.length > 1 ? Integer.parseInt(fields[1]) : 0);
        } catch (NumberFormatException e) {
            // A corrupted value is dropped.
        }
    }

    /** Records a finished run without a known level. */
    public boolean submit(int score) {
        return submit(score, 0);
    }

    /**
     * Records a finished run. Scores of zero or less are ignored.
     *
     * @param level the level the run reached
     * @return true if the score made it into the stored list
     */
    public boolean submit(int score, int level) {
        if (score <= 0) {
            return false;
        }
        List<Entry> entries = entries();
        Entry added = new Entry(score, level);
        entries.add(added);
        entries.sort((x, y) -> Integer.compare(y.score, x.score));
        while (entries.size() > MAX_ENTRIES) {
            entries.remove(entries.size() - 1);
        }
        StringBuilder raw = new StringBuilder();
        for (Entry entry : entries) {
            if (raw.length() > 0) {
                raw.append(',');
            }
            raw.append(entry.score);
            if (entry.level > 0) {
                raw.append(':').append(entry.level);
            }
        }
        store.putString(KEY_HIGHSCORES, raw.toString());
        store.flush();
        return entries.contains(added);
    }
}
