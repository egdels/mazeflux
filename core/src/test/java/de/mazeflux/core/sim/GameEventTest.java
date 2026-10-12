package de.mazeflux.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import de.mazeflux.core.level.GridPosition;
import de.mazeflux.core.level.Level;
import de.mazeflux.core.level.LevelParser;

/**
 * Session 6: verifies that {@link GameSimulation} notifies its
 * {@link GameEventListener} about gameplay events. The platform layer
 * uses these events for sound effects, highscores and level progress.
 */
class GameEventTest {

    private static final String ITEM_LEVEL =
            "#####\n"
                    + "#P.o#\n"
                    + "#..1#\n"
                    + "#####\n";

    /** Records every received event name in order. */
    private static final class RecordingListener implements GameEventListener {
        final List<String> events = new ArrayList<>();

        @Override
        public void onCollectiblePicked() {
            events.add("collect");
        }

        @Override
        public void onEnergyPicked() {
            events.add("energy");
        }

        @Override
        public void onEnemyDefeated() {
            events.add("enemyDown");
        }

        @Override
        public void onPlayerHit() {
            events.add("hit");
        }

        @Override
        public void onLevelComplete() {
            events.add("levelComplete");
        }

        @Override
        public void onGameOver() {
            events.add("gameOver");
        }
    }

    private static Level parse(String text) {
        return new LevelParser().parse(text);
    }

    @Test
    void collectAndEnergyEventsAreEmitted() {
        Level level = parse(ITEM_LEVEL);
        // Sandbox simulation without enemies keeps the run deterministic.
        GameSimulation simulation = new GameSimulation(level.tileMap(),
                level.playerStart(), level.collectibles(), level.energyItems());
        ReadyPhase.skip(simulation);
        RecordingListener listener = new RecordingListener();
        simulation.setEventListener(listener);
        simulation.requestDirection(Direction.RIGHT);
        for (int i = 0; i < 300; i++) {
            simulation.step();
        }
        assertTrue(listener.events.contains("collect"),
                "collect event missing: " + listener.events);
        assertTrue(listener.events.contains("energy"),
                "energy event missing: " + listener.events);
        assertFalse(listener.events.contains("levelComplete"),
                "level is not complete yet: " + listener.events);
    }

    @Test
    void levelCompleteEventIsEmittedWithLastCollectible() {
        Level level = parse(ITEM_LEVEL);
        // Only one collectible directly right of the player start.
        GameSimulation simulation = new GameSimulation(level.tileMap(),
                level.playerStart(),
                Collections.singleton(new GridPosition(2, 1)),
                Collections.emptySet());
        ReadyPhase.skip(simulation);
        RecordingListener listener = new RecordingListener();
        simulation.setEventListener(listener);
        simulation.requestDirection(Direction.RIGHT);
        for (int i = 0; i < 300 && simulation.state() == GameState.RUNNING; i++) {
            simulation.step();
        }
        assertEquals(GameState.LEVEL_COMPLETE, simulation.state());
        assertTrue(listener.events.contains("levelComplete"),
                "levelComplete event missing: " + listener.events);
    }

    @Test
    void hitAndGameOverEventsAreEmitted() {
        Level level = parse(ITEM_LEVEL);
        GameSimulation simulation = new GameSimulation(level.tileMap(),
                level.playerStart(), level.collectibles(), level.energyItems());
        ReadyPhase.skip(simulation);
        RecordingListener listener = new RecordingListener();
        simulation.setEventListener(listener);
        simulation.loseLife();
        simulation.loseLife();
        assertEquals(List.of("hit", "hit"), listener.events);
        simulation.loseLife();
        assertEquals(List.of("hit", "hit", "hit", "gameOver"), listener.events);
        assertEquals(GameState.GAME_OVER, simulation.state());
        // No further events once the game is over.
        simulation.loseLife();
        assertEquals(4, listener.events.size());
    }
}
