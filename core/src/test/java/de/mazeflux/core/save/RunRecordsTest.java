package de.mazeflux.core.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Best list entries with levels, the pending run, and per-level progress. */
class RunRecordsTest {

    @Test
    void entriesKeepTheirLevelAndOldEntriesWithoutOneStillLoad() {
        KeyValueStore store = new InMemoryKeyValueStore();
        store.putString(HighscoreRepository.KEY_HIGHSCORES, "500,900:3,x:2,700:oops");
        HighscoreRepository repository = new HighscoreRepository(store);
        List<HighscoreRepository.Entry> entries = repository.entries();
        assertEquals(2, entries.size());
        assertEquals(900, entries.get(0).score);
        assertEquals(3, entries.get(0).level);
        assertEquals(500, entries.get(1).score);
        assertEquals(0, entries.get(1).level);
    }

    @Test
    void aPendingRunIsMergedOnceOnTheNextStart() {
        KeyValueStore store = new InMemoryKeyValueStore();
        HighscoreRepository repository = new HighscoreRepository(store);
        repository.savePending(1200, 4);
        HighscoreRepository restarted = new HighscoreRepository(store);
        restarted.restorePending();
        restarted.restorePending();
        assertEquals(1, restarted.entries().size());
        assertEquals(1200, restarted.entries().get(0).score);
        assertEquals(4, restarted.entries().get(0).level);
    }

    @Test
    void aSubmittedRunClearsThePendingOne() {
        KeyValueStore store = new InMemoryKeyValueStore();
        HighscoreRepository repository = new HighscoreRepository(store);
        repository.savePending(300, 1);
        repository.submit(800, 2);
        repository.clearPending();
        repository.restorePending();
        assertEquals(1, repository.entries().size());
        assertEquals(800, repository.entries().get(0).score);
    }

    @Test
    void aCorruptedPendingRunIsDropped() {
        KeyValueStore store = new InMemoryKeyValueStore();
        store.putString(HighscoreRepository.KEY_PENDING, "abc");
        HighscoreRepository repository = new HighscoreRepository(store);
        repository.restorePending();
        assertTrue(repository.entries().isEmpty());
        assertEquals("", store.getString(HighscoreRepository.KEY_PENDING, "x"));
    }

    @Test
    void clearingALevelMarksItKeepsTheBestPointsAndUnlocksTheNext() {
        KeyValueStore store = new InMemoryKeyValueStore();
        ProgressRepository progress = new ProgressRepository(store, 10);
        progress.levelCleared(10, 0);
        assertTrue(progress.isCleared(10), "the last level can be marked cleared too");
        progress.levelCleared(2, 4000);
        progress.levelCleared(2, 3000);
        assertTrue(progress.isCleared(2));
        assertFalse(progress.isCleared(3));
        assertEquals(4000, progress.bestPoints(2));
        assertEquals(10, progress.unlockedLevel());
    }

    @Test
    void clearingTheFirstLevelUnlocksTheSecond() {
        ProgressRepository progress = new ProgressRepository(new InMemoryKeyValueStore(), 10);
        progress.levelCleared(1, 100);
        assertEquals(2, progress.unlockedLevel());
    }
}
