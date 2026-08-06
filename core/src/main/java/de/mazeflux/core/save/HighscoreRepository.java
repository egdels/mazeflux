package de.mazeflux.core.save;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Session 6: local highscore list. Keeps the best
 * {@link #MAX_ENTRIES} scores in descending order, persisted as a
 * comma-separated string. Purely local, no accounts, no network.
 */
public final class HighscoreRepository {

    /** Maximum number of stored highscore entries. */
    public static final int MAX_ENTRIES = 10;

    static final String KEY_HIGHSCORES = "highscores";

    private final KeyValueStore store;

    public HighscoreRepository(KeyValueStore store) {
        this.store = store;
    }

    /** @return the stored highscores, best first (possibly empty) */
    public List<Integer> highscores() {
        String raw = store.getString(KEY_HIGHSCORES, "");
        List<Integer> scores = new ArrayList<>();
        if (raw.isEmpty()) {
            return scores;
        }
        for (String part : raw.split(",")) {
            try {
                scores.add(Integer.parseInt(part.trim()));
            } catch (NumberFormatException e) {
                // Skip corrupted entries instead of failing.
            }
        }
        scores.sort(Collections.reverseOrder());
        return scores;
    }

    /**
     * Records a finished run. Scores of zero or less are ignored.
     *
     * @return true if the score made it into the stored list
     */
    public boolean submit(int score) {
        if (score <= 0) {
            return false;
        }
        List<Integer> scores = highscores();
        scores.add(score);
        scores.sort(Collections.reverseOrder());
        while (scores.size() > MAX_ENTRIES) {
            scores.remove(scores.size() - 1);
        }
        StringBuilder raw = new StringBuilder();
        for (Integer entry : scores) {
            if (raw.length() > 0) {
                raw.append(',');
            }
            raw.append(entry);
        }
        store.putString(KEY_HIGHSCORES, raw.toString());
        store.flush();
        return scores.contains(score);
    }
}
