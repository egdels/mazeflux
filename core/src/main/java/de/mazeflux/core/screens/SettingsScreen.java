package de.mazeflux.core.screens;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import de.mazeflux.core.MazeFluxGame;

/**
 * Session 6: settings. Currently a single option: sound effects on or
 * off. The choice is persisted locally and takes effect immediately.
 */
public final class SettingsScreen extends TextMenuScreen {

    public SettingsScreen(MazeFluxGame game) {
        super(game);
    }

    @Override
    protected String title() {
        return "Einstellungen";
    }

    @Override
    protected List<String> bodyLines() {
        return Collections.singletonList(
                "Einstellungen werden lokal gespeichert.");
    }

    @Override
    protected List<String> items() {
        return Arrays.asList(soundLabel(game.settings().soundEnabled()), "Zurück");
    }

    /** @return the label of the sound toggle for the given state */
    static String soundLabel(boolean enabled) {
        return "Soundeffekte: " + (enabled ? "an" : "aus");
    }

    @Override
    protected void onItem(int index) {
        if (index == 0) {
            game.settings().toggleSound();
        } else {
            onBack();
        }
    }

    @Override
    protected void onBack() {
        game.showMenu();
    }
}
