package de.mazeflux.core.screens;

import java.util.Arrays;
import java.util.List;

import de.mazeflux.core.MazeFluxGame;
import de.mazeflux.core.render.Figures;
import de.mazeflux.core.render.Palette;

/**
 * About page. Describes the game neutrally as an open-source maze chase
 * game, shows the version and links to the license page.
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
    protected boolean itemsAtTop() {
        return true;
    }

    @Override
    protected float contentHeight(float width, float unit) {
        return 110f * unit;
    }

    @Override
    protected void drawContent(float centerX, float top, float width, float height, float unit) {
        // The player's figure and the version under the text.
        float size = 52f * unit;
        float y = top - size * 0.75f;
        figures.shadow(centerX, y, size, 1f);
        figures.player(centerX, y, size, 0f, 0f,
                (time % 3.1f) < 0.12f ? Figures.Mood.BLINK : Figures.Mood.HAPPY, 0f, 0f, 1f, 0f,
                time);
        brush.text(font, "Version " + MazeFluxGame.VERSION, centerX, y - size * 0.9f, 8.5f * unit,
                Palette.TEXT_DIM, 1f, 0);
    }

    @Override
    protected List<String> items() {
        return Arrays.asList("Lizenzen");
    }

    @Override
    protected void onItem(int index) {
        game.setScreen(new LicenseScreen(game));
    }

    @Override
    protected void onBack() {
        game.showMenu();
    }
}
