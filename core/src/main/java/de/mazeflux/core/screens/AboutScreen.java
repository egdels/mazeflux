package de.mazeflux.core.screens;

import java.util.Arrays;
import java.util.List;

import de.mazeflux.core.MazeFluxGame;

/**
 * Session 6: about page. Describes the game neutrally as an
 * open-source maze chase game and links to the highscore and license
 * pages, keeping the start screen down to its four required entries.
 */
public final class AboutScreen extends TextMenuScreen {

    public AboutScreen(MazeFluxGame game) {
        super(game);
    }

    @Override
    protected String title() {
        return "Über das Spiel";
    }

    @Override
    protected List<String> bodyLines() {
        return Arrays.asList(
                MazeFluxGame.NAME + " ist ein freies Open-Source-",
                "Maze-Chase-Spiel.",
                "",
                "Es funktioniert vollständig offline, ohne",
                "Werbung, Telemetrie oder In-App-Käufe und",
                "verarbeitet keine personenbezogenen Daten.");
    }

    @Override
    protected List<String> items() {
        return Arrays.asList("Highscores", "Lizenzen", "Zurück");
    }

    @Override
    protected void onItem(int index) {
        switch (index) {
            case 0:
                game.setScreen(new HighscoreScreen(game));
                break;
            case 1:
                game.setScreen(new LicenseScreen(game));
                break;
            default:
                onBack();
                break;
        }
    }

    @Override
    protected void onBack() {
        game.showMenu();
    }
}
