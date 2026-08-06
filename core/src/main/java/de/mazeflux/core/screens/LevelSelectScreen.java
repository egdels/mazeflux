package de.mazeflux.core.screens;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import de.mazeflux.core.MazeFluxGame;

/**
 * Session 6: level selection. Only levels up to the locally stored
 * unlocked level can be started; level 1 is always available.
 */
public final class LevelSelectScreen extends TextMenuScreen {

    public LevelSelectScreen(MazeFluxGame game) {
        super(game);
    }

    @Override
    protected String title() {
        return "Level auswählen";
    }

    @Override
    protected List<String> bodyLines() {
        return Collections.singletonList(
                "Freigeschaltet: Level 1 bis " + game.progress().unlockedLevel());
    }

    @Override
    protected List<String> items() {
        List<String> items = new ArrayList<>();
        for (int level = 1; level <= game.progress().unlockedLevel(); level++) {
            items.add("Level " + level);
        }
        items.add("Zurück");
        return items;
    }

    @Override
    protected void onItem(int index) {
        if (index < game.progress().unlockedLevel()) {
            game.startGame(index + 1);
        } else {
            onBack();
        }
    }

    @Override
    protected void onBack() {
        game.showMenu();
    }
}
