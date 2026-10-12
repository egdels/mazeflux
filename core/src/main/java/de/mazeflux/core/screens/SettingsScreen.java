package de.mazeflux.core.screens;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import de.mazeflux.core.MazeFluxGame;

/**
 * Session 6: settings: sound effects and vibration on or off. The
 * choices are persisted locally and take effect immediately.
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
        return Arrays.asList(soundLabel(game.settings().soundEnabled()),
                hapticsLabel(game.settings().hapticsEnabled()), "Zurück");
    }

    /** @return the label of the sound toggle for the given state */
    static String soundLabel(boolean enabled) {
        return "Soundeffekte: " + (enabled ? "an" : "aus");
    }

    /** @return the label of the vibration toggle for the given state */
    static String hapticsLabel(boolean enabled) {
        return "Vibration: " + (enabled ? "an" : "aus");
    }

    @Override
    protected void onItem(int index) {
        if (index == 0) {
            game.settings().toggleSound();
        } else if (index == 1) {
            game.settings().toggleHaptics();
        } else {
            onBack();
        }
    }

    @Override
    protected void onBack() {
        game.showMenu();
    }
}
