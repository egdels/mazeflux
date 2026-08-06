package de.mazeflux.core.screens;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import de.mazeflux.core.MazeFluxGame;

/**
 * Session 6: the local highscore list (best ten finished runs). No
 * accounts, no online ranking.
 */
public final class HighscoreScreen extends TextMenuScreen {

    public HighscoreScreen(MazeFluxGame game) {
        super(game);
    }

    @Override
    protected String title() {
        return "Highscores";
    }

    @Override
    protected List<String> bodyLines() {
        List<Integer> scores = game.highscores().highscores();
        if (scores.isEmpty()) {
            return Collections.singletonList("Noch keine Einträge.");
        }
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < scores.size(); i++) {
            lines.add((i + 1) + ".  " + scores.get(i) + " Punkte");
        }
        return lines;
    }

    @Override
    protected List<String> items() {
        return Collections.singletonList("Zurück");
    }

    @Override
    protected void onItem(int index) {
        onBack();
    }

    @Override
    protected void onBack() {
        game.setScreen(new AboutScreen(game));
    }
}
