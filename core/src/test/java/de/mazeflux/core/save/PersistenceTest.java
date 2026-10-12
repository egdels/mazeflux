package de.mazeflux.core.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Session 6: local persistence of settings, highscores and level
 * progress, exercised against the in-memory store.
 */
class PersistenceTest {

    @Test
    void soundSettingDefaultsToOnAndPersists() {
        KeyValueStore store = new InMemoryKeyValueStore();
        GameSettings settings = new GameSettings(store);
        assertTrue(settings.soundEnabled());
        settings.toggleSound();
        assertFalse(settings.soundEnabled());
        // A new instance on the same store sees the persisted value.
        assertFalse(new GameSettings(store).soundEnabled());
        settings.setSoundEnabled(true);
        assertTrue(new GameSettings(store).soundEnabled());
    }

    @Test
    void hapticsSettingDefaultsToOnAndPersists() {
        KeyValueStore store = new InMemoryKeyValueStore();
        GameSettings settings = new GameSettings(store);
        assertTrue(settings.hapticsEnabled());
        settings.toggleHaptics();
        assertFalse(settings.hapticsEnabled());
        assertFalse(new GameSettings(store).hapticsEnabled());
        // Independent of the sound setting.
        assertTrue(settings.soundEnabled());
    }

    @Test
    void highscoresAreSortedAndCapped() {
        HighscoreRepository repository =
                new HighscoreRepository(new InMemoryKeyValueStore());
        assertTrue(repository.highscores().isEmpty());
        for (int score : new int[] {300, 100, 1200, 500}) {
            assertTrue(repository.submit(score));
        }
        assertEquals(Arrays.asList(1200, 500, 300, 100), repository.highscores());

        for (int i = 1; i <= HighscoreRepository.MAX_ENTRIES; i++) {
            repository.submit(10000 + i);
        }
        List<Integer> scores = repository.highscores();
        assertEquals(HighscoreRepository.MAX_ENTRIES, scores.size());
        assertEquals(10010, scores.get(0));
        assertFalse(scores.contains(100));
    }

    @Test
    void zeroScoreIsNotRecorded() {
        HighscoreRepository repository =
                new HighscoreRepository(new InMemoryKeyValueStore());
        assertFalse(repository.submit(0));
        assertTrue(repository.highscores().isEmpty());
    }

    @Test
    void highscoresSurviveReload() {
        KeyValueStore store = new InMemoryKeyValueStore();
        new HighscoreRepository(store).submit(700);
        assertEquals(Arrays.asList(700),
                new HighscoreRepository(store).highscores());
    }

    @Test
    void progressUnlocksOnlyForwardAndClamps() {
        KeyValueStore store = new InMemoryKeyValueStore();
        ProgressRepository progress = new ProgressRepository(store, 10);
        assertEquals(1, progress.unlockedLevel());
        progress.unlockLevel(4);
        assertEquals(4, progress.unlockedLevel());
        // Lower values never reduce the progress.
        progress.unlockLevel(2);
        assertEquals(4, progress.unlockedLevel());
        // Values above the shipped level count are clamped.
        progress.unlockLevel(99);
        assertEquals(10, progress.unlockedLevel());
        // A new instance on the same store sees the persisted value.
        assertEquals(10, new ProgressRepository(store, 10).unlockedLevel());
    }

    @Test
    void unlockAllForTestingReportsAllLevelsWithoutPersisting() {
        KeyValueStore store = new InMemoryKeyValueStore();
        ProgressRepository progress = new ProgressRepository(store, 10, true);
        assertEquals(10, progress.unlockedLevel());
        // The persisted progress stays untouched.
        assertEquals(1, new ProgressRepository(store, 10).unlockedLevel());
    }
}
