package de.mazeflux.core.screens;

import java.util.Arrays;
import java.util.List;

import com.badlogic.gdx.Gdx;

import de.mazeflux.core.MazeFluxGame;

/**
 * Session 6: the start screen. As required by the concept it offers
 * at most the four entries play, level selection, settings and about;
 * highscores and licenses are reachable from the about page.
 */
public final class MenuScreen extends TextMenuScreen {

    static final List<String> ITEMS = Arrays.asList(
            "Spielen", "Level auswählen", "Einstellungen", "Über das Spiel");

    public MenuScreen(MazeFluxGame game) {
        super(game);
    }

    @Override
    protected String title() {
        return "MAZEFLUX";
    }

    @Override
    protected boolean showParade() {
        return true;
    }

    @Override
    protected List<String> items() {
        return ITEMS;
    }

    @Override
    protected void onItem(int index) {
        switch (index) {
            case 0:
                game.startGame(1);
                break;
            case 1:
                game.setScreen(new LevelSelectScreen(game));
                break;
            case 2:
                game.setScreen(new SettingsScreen(game));
                break;
            default:
                game.setScreen(new AboutScreen(game));
                break;
        }
    }

    @Override
    protected void onBack() {
        // Back on the start screen leaves the application (Android
        // back button behaviour); desktop windows close via the OS.
        Gdx.app.exit();
    }
}
