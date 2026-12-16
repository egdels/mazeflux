package de.mazeflux.core.screens;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import de.mazeflux.core.MazeFluxGame;

/** Short instructions: steering, orbs, the points multiplier and the gem. */
public final class HelpScreen extends TextMenuScreen {

    private static final List<String> LINES = Arrays.asList(
            "Wische in eine Richtung, um zu lenken.",
            "Wischst du etwas zu früh, biegt Flux",
            "an der nächsten Kreuzung ab.",
            "",
            "Friss alle Punkte, ohne gefangen zu werden.",
            "",
            "Leuchtende Kugeln machen die Jäger kurz",
            "fressbar: Sie färben sich wie die Kugel.",
            "",
            "Iss ohne Pause, dann steigt der",
            "Multiplikator: Jeder Punkt zählt mehr.",
            "",
            "Ein Edelstein bringt viele Bonuspunkte,",
            "aber nur für kurze Zeit.");

    public HelpScreen(MazeFluxGame game) {
        super(game);
    }

    @Override
    protected String title() {
        return "Spielanleitung";
    }

    @Override
    protected List<String> bodyLines() {
        return LINES;
    }

    @Override
    protected List<String> items() {
        return Collections.emptyList();
    }

    @Override
    protected void onItem(int index) {
    }

    @Override
    protected void onBack() {
        game.setScreen(new SettingsScreen(game));
    }
}
